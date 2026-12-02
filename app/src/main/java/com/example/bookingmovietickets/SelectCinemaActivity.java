package com.example.bookingmovietickets;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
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

import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SelectCinemaActivity extends AppCompatActivity {

    private ImageView btnBack;
    private View btnContinue;
    private TextView tvMovieSubtitle, tvSelectedInfo;
    private RecyclerView rvShowtimeGroups, rvDates;
    private EditText etSearchCinema;

    private ShowtimeGroupAdapter groupAdapter;
    private final List<ShowtimeGroup> groupList = new ArrayList<>();
    private final List<ShowtimeGroup> originalGroupList = new ArrayList<>();

    private final List<ShowtimeGroup> allFetchedGroups = new ArrayList<>();

    private DateChipAdapter dateChipAdapter;
    private final List<String> dateList = new ArrayList<>(); // "YYYY-MM-DD"
    private final List<String> displayList = new ArrayList<>(); // "02/12"
    private final List<String> dayNameList = new ArrayList<>(); // "Hôm nay", "Ngày mai"...

    private int currentMovieId = 1;
    private String movieTitle = "LẬT MẶT 7: ONE WISH";
    private int selectedShowtimeId = -1;
    private String selectedShowtime = "";
    private String selectedCinemaName = "CQS Cinema";
    private String selectedRoomName = "";
    private double selectedPrice = 50000;
    private String selectedDate = "";

    private ShowtimeSlotAdapter lastSelectedSlotAdapter = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_select_cinema);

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
        displayIntentData();
        setupEvents();

        // 1. Gọi API lấy toàn bộ suất chiếu của phim để trích xuất 100% các ngày thực tế từ Database MySQL
        loadAllShowtimesForMovie(currentMovieId);
    }

    private void readIntentData() {
        Intent intent = getIntent();
        if (intent != null) {
            if (intent.hasExtra("EXTRA_MOVIE_ID")) {
                currentMovieId = intent.getIntExtra("EXTRA_MOVIE_ID", 1);
            }
            String title = intent.getStringExtra("EXTRA_MOVIE_TITLE");
            if (title != null && !title.isEmpty()) {
                movieTitle = title;
            }
        }
    }

    private void bindViews() {
        btnBack = findViewById(R.id.btn_back);
        btnContinue = findViewById(R.id.btn_continue_seat);
        tvMovieSubtitle = findViewById(R.id.tv_cinema_header_subtitle);
        tvSelectedInfo = findViewById(R.id.tv_selected_info);
        rvShowtimeGroups = findViewById(R.id.rv_showtime_groups);
        rvDates = findViewById(R.id.rv_dates);
        etSearchCinema = findViewById(R.id.et_search_cinema);

        if (rvShowtimeGroups != null) {
            rvShowtimeGroups.setLayoutManager(new LinearLayoutManager(this));
            groupAdapter = new ShowtimeGroupAdapter(this, groupList, (group, slot, slotAdapter) -> {
                if (lastSelectedSlotAdapter != null && lastSelectedSlotAdapter != slotAdapter) {
                    lastSelectedSlotAdapter.clearSelection();
                }
                lastSelectedSlotAdapter = slotAdapter;

                selectedShowtimeId = slot.getShowtimeId();
                selectedShowtime = slot.getFormattedTime();
                selectedCinemaName = group.getCinemaName() != null ? group.getCinemaName() : "CQS Cinema";
                selectedRoomName = slot.getRoomName() != null ? slot.getRoomName() : "Phòng chiếu";
                selectedPrice = slot.getBasePrice() > 0 ? slot.getBasePrice() : 50000;

                updateSelectedInfoUI();
            });
            rvShowtimeGroups.setAdapter(groupAdapter);
        }

        if (etSearchCinema != null) {
            etSearchCinema.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    filterCinemaList(s.toString());
                }

                @Override
                public void afterTextChanged(Editable s) {}
            });
        }
    }

    private void displayIntentData() {
        if (tvMovieSubtitle != null) {
            tvMovieSubtitle.setText(movieTitle);
        }
        updateSelectedInfoUI();
    }

    /** Gọi API lấy toàn bộ suất chiếu, trích xuất 100% các ngày thực tế từ Database MySQL */
    private void loadAllAllAvailableDates(int movieId) {
        ApiClient.getApiService().getShowtimes(movieId, null, null).enqueue(new Callback<ShowtimeResponse>() {
            @Override
            public void onResponse(Call<ShowtimeResponse> call, Response<ShowtimeResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<ShowtimeGroup> list = response.body().getDuLieu();
                    if (list != null && !list.isEmpty()) {
                        allFetchedGroups.clear();
                        allFetchedGroups.addAll(list);

                        // Trích xuất CHÍNH XÁC tất cả các mốc ngày có suất chiếu từ Database
                        Set<String> dbDates = new HashSet<>();
                        for (ShowtimeGroup g : list) {
                            if (g.getShowtimes() != null) {
                                for (ShowtimeItem slot : g.getShowtimes()) {
                                    String st = slot.getStartTime(); // "2026-12-01T16:45:00.000Z"
                                    if (st != null && st.length() >= 10) {
                                        dbDates.add(st.substring(0, 10));
                                    }
                                }
                            }
                        }

                        // Đưa 100% các ngày thực tế từ Database vào dateList và sắp xếp tăng dần
                        dateList.clear();
                        dateList.addAll(dbDates);
                        Collections.sort(dateList);

                        setupDateChipAdapter();

                        if (!dateList.isEmpty()) {
                            selectedDate = dateList.get(0);
                            filterGroupsByDate(selectedDate);
                        }
                    } else {
                        Toast.makeText(SelectCinemaActivity.this, "Phim này hiện chưa có suất chiếu nào", Toast.LENGTH_SHORT).show();
                    }
                }
            }

            @Override
            public void onFailure(Call<ShowtimeResponse> call, Throwable t) {
                Toast.makeText(SelectCinemaActivity.this, "Lỗi kết nối lịch chiếu: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    /** Xây dựng thanh chọn ngày dựa trên 100% các ngày có trong Database */
    private void setupDateChipAdapter() {
        displayList.clear();
        dayNameList.clear();

        SimpleDateFormat displayFormat = new SimpleDateFormat("dd/MM", Locale.getDefault());
        SimpleDateFormat parseFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat dayFormat = new SimpleDateFormat("EEEE", new Locale("vi", "VN"));

        String todayStr = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, 1);
        String tomorrowStr = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.getTime());

        for (String dateStr : dateList) {
            try {
                Date date = parseFormat.parse(dateStr);
                if (date != null) {
                    displayList.add(displayFormat.format(date));

                    if (dateStr.equals(todayStr)) {
                        dayNameList.add("Hôm nay");
                    } else if (dateStr.equals(tomorrowStr)) {
                        dayNameList.add("Ngày mai");
                    } else {
                        String dayOfWeek = dayFormat.format(date);
                        if (!dayOfWeek.isEmpty()) {
                            dayOfWeek = dayOfWeek.substring(0, 1).toUpperCase() + dayOfWeek.substring(1);
                        }
                        dayNameList.add(dayOfWeek);
                    }
                }
            } catch (Exception e) {
                displayList.add(dateStr);
                dayNameList.add("Lịch");
            }
        }

        if (rvDates != null) {
            rvDates.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
            dateChipAdapter = new DateChipAdapter(dateList, displayList, dayNameList, (dateStr, position) -> {
                selectedDate = dateStr;
                filterGroupsByDate(selectedDate);
            });
            rvDates.setAdapter(dateChipAdapter);
        }
    }

    /** Lọc các rạp và suất chiếu thực tế có lịch chiếu thuộc về ngày được chọn */
    private void filterGroupsByDate(String dateStr) {
        groupList.clear();
        for (ShowtimeGroup g : allFetchedGroups) {
            if (g.getShowtimes() != null) {
                List<ShowtimeItem> validSlots = new ArrayList<>();
                for (ShowtimeItem slot : g.getShowtimes()) {
                    if (slot.getStartTime() != null && slot.getStartTime().startsWith(dateStr)) {
                        validSlots.add(slot);
                    }
                }
                if (!validSlots.isEmpty()) {
                    ShowtimeGroup newGroup = new ShowtimeGroup(
                            g.getCinemaId(), g.getCinemaName(), g.getCinemaAddress(),
                            g.getMovieId(), g.getMovieTitle(), g.getDurationMinutes(),
                            g.getGenre(), g.getPosterUrl(), g.getAgeRating(), validSlots
                    );
                    groupList.add(newGroup);
                }
            }
        }

        originalGroupList.clear();
        originalGroupList.addAll(groupList);

        if (etSearchCinema != null && etSearchCinema.getText() != null) {
            String query = etSearchCinema.getText().toString();
            if (!query.isEmpty()) {
                filterCinemaList(query);
            }
        }

        if (groupAdapter != null) {
            groupAdapter.notifyDataSetChanged();
        }
    }

    /** Loại bỏ dấu tiếng Việt (VD: "Thủ Đức" -> "thu duc") để tìm kiếm không phân biệt dấu */
    private String removeVietnameseAccents(String str) {
        if (str == null) return "";
        String normalized = Normalizer.normalize(str, Normalizer.Form.NFD);
        Pattern pattern = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
        return pattern.matcher(normalized).replaceAll("").replaceAll("Đ", "D").replaceAll("đ", "d").toLowerCase().trim();
    }

    /** Lọc danh sách rạp theo từ khóa tìm kiếm (so sánh không phân biệt dấu) */
    private void filterCinemaList(String query) {
        groupList.clear();
        if (query == null || query.trim().isEmpty()) {
            groupList.addAll(originalGroupList);
        } else {
            String pattern = removeVietnameseAccents(query);
            for (ShowtimeGroup group : originalGroupList) {
                String nameNormalized = removeVietnameseAccents(group.getCinemaName());
                String addressNormalized = removeVietnameseAccents(group.getCinemaAddress());

                boolean matchName = nameNormalized.contains(pattern);
                boolean matchAddress = addressNormalized.contains(pattern);

                if (matchName || matchAddress) {
                    groupList.add(group);
                }
            }
        }
        if (groupAdapter != null) {
            groupAdapter.notifyDataSetChanged();
        }
    }

    private void loadAllShowtimesForMovie(int movieId) {
        loadAllAllAvailableDates(movieId);
    }

    private void updateSelectedInfoUI() {
        if (tvSelectedInfo != null) {
            if (selectedShowtimeId != -1) {
                tvSelectedInfo.setText(selectedCinemaName + " • " + selectedShowtime);
            } else {
                tvSelectedInfo.setText("Chưa chọn suất chiếu");
            }
        }
    }

    private void setupEvents() {
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> {
                finish();
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
            });
        }

        if (btnContinue != null) {
            btnContinue.setOnClickListener(v -> {
                if (selectedShowtimeId == -1) {
                    Toast.makeText(this, "Vui lòng chọn suất chiếu!", Toast.LENGTH_SHORT).show();
                    return;
                }

                Intent intent = new Intent(SelectCinemaActivity.this, SelectSeatActivity.class);
                intent.putExtra("EXTRA_SHOWTIME_ID", selectedShowtimeId);
                intent.putExtra("EXTRA_MOVIE_TITLE", movieTitle);
                intent.putExtra("EXTRA_SHOWTIME", selectedShowtime);
                intent.putExtra("EXTRA_CINEMA_NAME", selectedCinemaName);
                intent.putExtra("EXTRA_ROOM_NAME", selectedRoomName);
                intent.putExtra("EXTRA_PRICE", selectedPrice);
                startActivity(intent);
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
            });
        }
    }
}
