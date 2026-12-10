package com.example.bookingmovietickets;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TicketHistoryActivity extends AppCompatActivity {

    private ImageView btnBack;
    private TextView tabUpcoming, tabWatched, tabCancelled;
    private RecyclerView rvTicketHistory;
    private TicketHistoryAdapter adapter;

    private List<TicketHistory> allTickets;
    private List<TicketHistory> filteredTickets;

    private static final int TAB_UPCOMING = 0;
    private static final int TAB_WATCHED = 1;
    private static final int TAB_CANCELLED = 2;
    private int selectedTab = TAB_UPCOMING;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_ticket_history);

        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        bindViews();
        setupRecyclerView();
        setupTabs();
        setupEvents();

        // Gọi API `GET /api/bookings/my-tickets` nạp toàn bộ vé thật từ Database MySQL
        fetchMyTicketsFromApi();
    }

    private void bindViews() {
        btnBack = findViewById(R.id.btn_back);
        tabUpcoming = findViewById(R.id.tab_upcoming);
        tabWatched = findViewById(R.id.tab_watched);
        tabCancelled = findViewById(R.id.tab_cancelled);
        rvTicketHistory = findViewById(R.id.rv_ticket_history);
    }

    /** Gọi API `GET /api/bookings/my-tickets` nạp danh sách vé thật từ MySQL Database */
    private void fetchMyTicketsFromApi() {
        String token = SharedPrefManager.getInstance(this).getJwtToken();
        if (token == null || token.isEmpty()) {
            Toast.makeText(this, "Vui lòng đăng nhập để xem lịch sử vé!", Toast.LENGTH_SHORT).show();
            return;
        }

        ApiClient.getApiService().getMyTickets("Bearer " + token).enqueue(new Callback<MyTicketsResponse>() {
            @Override
            public void onResponse(Call<MyTicketsResponse> call, Response<MyTicketsResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().getDuLieu() != null) {
                    List<BookingDetailResponse.BookingDetailData> list = response.body().getDuLieu();
                    processApiTicketsData(list);
                } else {
                    Toast.makeText(TicketHistoryActivity.this, "Chưa có dữ liệu vé", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<MyTicketsResponse> call, Throwable t) {
                Toast.makeText(TicketHistoryActivity.this, "Lỗi kết nối vé: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void processApiTicketsData(List<BookingDetailResponse.BookingDetailData> list) {
        if (allTickets == null) allTickets = new ArrayList<>();
        allTickets.clear();
        DecimalFormat formatter = new DecimalFormat("#,###");
        Date now = new Date();
        SimpleDateFormat parser = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault());

        for (BookingDetailResponse.BookingDetailData b : list) {
            String rawStatus = b.getStatus();
            String statusStr = "SẮP XEM";

            if ("cancelled".equalsIgnoreCase(rawStatus) || "expired".equalsIgnoreCase(rawStatus)) {
                statusStr = "ĐÃ HỦY";
            } else if ("paid".equalsIgnoreCase(rawStatus)) {
                // Kiểm tra thời gian suất chiếu so với thời gian hiện tại
                if (b.getStartTime() != null) {
                    try {
                        Date showtimeDate = parser.parse(b.getStartTime().substring(0, Math.min(b.getStartTime().length(), 19)));
                        if (showtimeDate != null && now.after(showtimeDate)) {
                            statusStr = "ĐÃ XEM"; // Đã qua giờ chiếu -> Chuyển sang ĐÃ XEM
                        } else {
                            statusStr = "SẮP XEM";
                        }
                    } catch (Exception e) {
                        statusStr = "SẮP XEM";
                    }
                }
            }

            // Ghế ngồi
            StringBuilder seatsSb = new StringBuilder();
            if (b.getSeats() != null) {
                for (int i = 0; i < b.getSeats().size(); i++) {
                    if (i > 0) seatsSb.append(", ");
                    seatsSb.append(b.getSeats().get(i).getSeatName());
                }
            }

            // Định dạng thời gian chiếu
            String formattedTime = "--:-- • --/--/----";
            if (b.getStartTime() != null) {
                try {
                    SimpleDateFormat parserDate = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault());
                    Date date = parserDate.parse(b.getStartTime().substring(0, Math.min(b.getStartTime().length(), 19)));
                    if (date != null) {
                        SimpleDateFormat formatterDate = new SimpleDateFormat("HH:mm • dd/MM/yyyy", Locale.getDefault());
                        formattedTime = formatterDate.format(date);
                    }
                } catch (Exception e) {
                    formattedTime = b.getStartTime();
                }
            }

            TicketHistory ticket = new TicketHistory(
                    b.getBookingId(),
                    "#" + b.getBookingId(),
                    b.getMovieTitle() != null ? b.getMovieTitle() : "Vé xem phim",
                    b.getCinemaName() != null ? b.getCinemaName() : "CQS Cinema",
                    formattedTime,
                    b.getRoomName() != null ? b.getRoomName() : "Phòng chiếu",
                    seatsSb.toString(),
                    formatter.format(b.getTotalPrice()) + " đ",
                    statusStr,
                    b.getPosterUrl()
            );
            allTickets.add(ticket);
        }

        switchTab(selectedTab);
    }

    private void setupRecyclerView() {
        if (allTickets == null) allTickets = new ArrayList<>();
        filteredTickets = new ArrayList<>();
        adapter = new TicketHistoryAdapter(this, filteredTickets);
        if (rvTicketHistory != null) {
            rvTicketHistory.setLayoutManager(new LinearLayoutManager(this));
            rvTicketHistory.setAdapter(adapter);
        }
    }

    private void setupTabs() {
        if (tabUpcoming != null) {
            tabUpcoming.setOnClickListener(v -> switchTab(TAB_UPCOMING));
        }
        if (tabWatched != null) {
            tabWatched.setOnClickListener(v -> switchTab(TAB_WATCHED));
        }
        if (tabCancelled != null) {
            tabCancelled.setOnClickListener(v -> switchTab(TAB_CANCELLED));
        }
    }

    private void switchTab(int tabIndex) {
        selectedTab = tabIndex;
        setTabStyle(tabUpcoming, tabIndex == TAB_UPCOMING);
        setTabStyle(tabWatched, tabIndex == TAB_WATCHED);
        setTabStyle(tabCancelled, tabIndex == TAB_CANCELLED);

        filteredTickets.clear();
        String targetStatus = (tabIndex == TAB_UPCOMING) ? "SẮP XEM" : (tabIndex == TAB_WATCHED) ? "ĐÃ XEM" : "ĐÃ HỦY";

        for (TicketHistory ticket : allTickets) {
            if (targetStatus.equalsIgnoreCase(ticket.getStatus())) {
                filteredTickets.add(ticket);
            }
        }
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private void setTabStyle(TextView tab, boolean active) {
        if (tab == null) return;
        if (active) {
            tab.setBackgroundResource(R.drawable.bg_button_primary);
            tab.setTextColor(Color.WHITE);
        } else {
            tab.setBackgroundResource(R.drawable.bg_button_outline);
            tab.setTextColor(Color.parseColor("#424242"));
        }
    }

    private void setupEvents() {
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> {
                finish();
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
            });
        }
    }
}
