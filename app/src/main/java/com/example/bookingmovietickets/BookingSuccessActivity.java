package com.example.bookingmovietickets;

import android.content.Intent;
import android.graphics.Bitmap;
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

import com.google.zxing.BarcodeFormat;
import com.journeyapps.barcodescanner.BarcodeEncoder;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class BookingSuccessActivity extends AppCompatActivity {

    private TextView tvMovieTitle, tvCinemaName, tvRoomName, tvShowtime, tvSeats;
    private TextView tvTicketPrice, tvComboPrice, tvDiscountPrice, tvTotalPrice;
    private ImageView ivSuccessQr;
    private TextView btnViewHistory, btnGoHome;

    private int bookingId = -1;
    private final DecimalFormat formatter = new DecimalFormat("#,###");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_booking_success);

        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        readIntentData();
        bindViews();
        setupEvents();

        // Gọi API `GET /api/bookings/{id}` lấy chi tiết hóa đơn thật 100% từ MySQL Database
        if (bookingId != -1) {
            fetchBookingDetailFromApi(bookingId);
        } else {
            Toast.makeText(this, "Không tìm thấy mã đơn đặt vé!", Toast.LENGTH_SHORT).show();
        }
    }

    private void readIntentData() {
        Intent intent = getIntent();
        if (intent != null) {
            bookingId = intent.getIntExtra("EXTRA_BOOKING_ID", -1);
        }
    }

    private void bindViews() {
        tvMovieTitle = findViewById(R.id.tv_success_movie_title);
        tvCinemaName = findViewById(R.id.tv_success_cinema_name);
        tvRoomName = findViewById(R.id.tv_success_room_name);
        tvShowtime = findViewById(R.id.tv_success_showtime);
        tvSeats = findViewById(R.id.tv_success_seats);

        tvTicketPrice = findViewById(R.id.tv_success_ticket_price);
        tvComboPrice = findViewById(R.id.tv_success_combo_price);
        tvDiscountPrice = findViewById(R.id.tv_success_discount_price);
        tvTotalPrice = findViewById(R.id.tv_success_total_price);

        ivSuccessQr = findViewById(R.id.iv_success_qr);

        btnViewHistory = findViewById(R.id.btn_view_history);
        btnGoHome = findViewById(R.id.btn_go_home);
    }

    /** Gọi API `GET /api/bookings/:id` lấy chi tiết vé thật từ Database MySQL */
    private void fetchBookingDetailFromApi(int id) {
        String token = SharedPrefManager.getInstance(this).getJwtToken();
        if (token == null || token.isEmpty()) {
            Toast.makeText(this, "Vui lòng đăng nhập lại!", Toast.LENGTH_SHORT).show();
            return;
        }

        ApiClient.getApiService().getBookingById("Bearer " + token, id).enqueue(new Callback<BookingDetailResponse>() {
            @Override
            public void onResponse(Call<BookingDetailResponse> call, Response<BookingDetailResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().getDuLieu() != null) {
                    BookingDetailResponse.BookingDetailData data = response.body().getDuLieu();
                    populateDynamicData(data);
                } else {
                    Toast.makeText(BookingSuccessActivity.this, "Không thể tải chi tiết vé", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<BookingDetailResponse> call, Throwable t) {
                Toast.makeText(BookingSuccessActivity.this, "Lỗi kết nối chi tiết vé: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void populateDynamicData(BookingDetailResponse.BookingDetailData data) {
        if (tvMovieTitle != null) tvMovieTitle.setText(data.getMovieTitle());
        if (tvCinemaName != null) tvCinemaName.setText(data.getCinemaName());
        if (tvRoomName != null) tvRoomName.setText(data.getRoomName());
        if (tvShowtime != null) tvShowtime.setText(formatShowtimeString(data.getStartTime()));

        // Ghế ngồi
        StringBuilder seatsSb = new StringBuilder();
        double ticketSubtotal = 0;
        if (data.getSeats() != null) {
            for (int i = 0; i < data.getSeats().size(); i++) {
                if (i > 0) seatsSb.append(", ");
                seatsSb.append(data.getSeats().get(i).getSeatName());
                ticketSubtotal += data.getSeats().get(i).getPriceAtBooking();
            }
        }
        if (tvSeats != null) tvSeats.setText(seatsSb.toString());

        // Tiền vé
        if (tvTicketPrice != null) {
            tvTicketPrice.setText(formatter.format(ticketSubtotal) + " đ");
        }

        // Tiền bắp nước
        double comboSubtotal = 0;
        if (data.getSnacks() != null) {
            for (BookingDetailResponse.BookingDetailData.BookedSnackDetail sn : data.getSnacks()) {
                comboSubtotal += (sn.getPriceAtBooking() * sn.getQuantity());
            }
        }
        if (tvComboPrice != null) {
            tvComboPrice.setText("+ " + formatter.format(comboSubtotal) + " đ");
        }

        // Giảm giá
        if (tvDiscountPrice != null) {
            if (data.getDiscountAmount() > 0) {
                tvDiscountPrice.setText("- " + formatter.format(data.getDiscountAmount()) + " đ");
            } else {
                tvDiscountPrice.setText("0 đ");
            }
        }

        // Tổng tiền
        if (tvTotalPrice != null) {
            tvTotalPrice.setText(formatter.format(data.getTotalPrice()) + " đ");
        }

        // Vẽ mã QR Vé Điện Tử nội bộ CQS Cinema bằng ZXing từ orderCode duy nhất trong Database
        String ticketQrPayload = "CQS_TICKET_#" + (data.getOrderCode() > 0 ? data.getOrderCode() : data.getBookingId());
        if (ivSuccessQr != null) {
            try {
                BarcodeEncoder barcodeEncoder = new BarcodeEncoder();
                Bitmap bitmap = barcodeEncoder.encodeBitmap(ticketQrPayload, BarcodeFormat.QR_CODE, 500, 500);
                ivSuccessQr.setImageBitmap(bitmap);
            } catch (Exception ignored) {}
        }
    }

    private String formatShowtimeString(String isoDateStr) {
        if (isoDateStr == null || isoDateStr.trim().isEmpty()) return "--:-- • --/--/----";
        try {
            SimpleDateFormat parser = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault());
            Date date = parser.parse(isoDateStr.substring(0, Math.min(isoDateStr.length(), 19)));
            if (date != null) {
                SimpleDateFormat formatterDate = new SimpleDateFormat("HH:mm • dd/MM/yyyy", Locale.getDefault());
                return formatterDate.format(date);
            }
        } catch (Exception e) {
            return isoDateStr.replace("T", " ").replace(".000Z", "");
        }
        return isoDateStr;
    }

    private void setupEvents() {
        // Nút XEM LỊCH SỬ ĐẶT VÉ -> Mở TicketHistoryActivity
        if (btnViewHistory != null) {
            btnViewHistory.setOnClickListener(v -> {
                Intent intent = new Intent(BookingSuccessActivity.this, TicketHistoryActivity.class);
                startActivity(intent);
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
            });
        }

        // Nút VỀ TRANG CHỦ -> Về HomeActivity
        if (btnGoHome != null) {
            btnGoHome.setOnClickListener(v -> {
                Intent intent = new Intent(BookingSuccessActivity.this, HomeActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
                finish();
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
            });
        }
    }
}
