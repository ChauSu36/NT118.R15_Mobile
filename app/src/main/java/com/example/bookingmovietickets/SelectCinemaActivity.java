package com.example.bookingmovietickets;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Location;
import android.net.Uri;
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
import androidx.appcompat.widget.AppCompatButton;
import androidx.core.app.ActivityCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SelectCinemaActivity extends AppCompatActivity {

    private ImageView btnBack;
    private AppCompatButton btnContinue;
    private TextView tvHeaderTitle, tvMovieSubtitle, tvSelectedLabel, tvSelectedInfo;
    private RecyclerView rvShowtimeGroups, rvDates;
    private EditText etSearchCinema;

    private ShowtimeGroupAdapter groupAdapter;
    private final List<ShowtimeGroup> groupList = new ArrayList<>();
    private final List<ShowtimeGroup> originalGroupList = new ArrayList<>();

    private final List<ShowtimeGroup> allFetchedGroups = new ArrayList<>();
    private final Map<Integer, Cinema> cinemaMap = new HashMap<>();
    private Cinema selectedCinemaObject = null;

    private DateChipAdapter dateChipAdapter;
    private final List<String> dateList = new ArrayList<>(); // "YYYY-MM-DD"
    private final List<String> displayList = new ArrayList<>(); // "02/12"
    private final List<String> dayNameList = new ArrayList<>(); // "Hôm nay", "Ngày mai"...

    private FusedLocationProviderClient fusedLocationClient;
    private static final double DEFAULT_LAT = 10.7769; // TP.HCM
    private static final double DEFAULT_LNG = 106.7009;

    private double userLat = DEFAULT_LAT;
    private double userLng = DEFAULT_LNG;

    private int currentMovieId = -1;
    private int currentCinemaId = -1;
    private String movieTitle = "Hệ thống Rạp CQS";
    private int selectedShowtimeId = -1;
    private String selectedShowtime = "";
    private String filterTimeHour = ""; // Giờ chiếu bấm chọn từ CinemaActivity (VD: "16:45")
    private String selectedCinemaName = "CQS Cinema";
    private String selectedRoomName = "";
    private double selectedPrice = 50000;
    private String selectedDate = "";
    private boolean isComingSoon = false;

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

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        readIntentData();
        bindViews();
        displayIntentData();
        setupEvents();

        // Tải vị trí GPS thực tế & tọa độ các rạp
        fetchUserLocationAndCinemas();

        if (currentCinemaId != -1) {
            // Đặt hint ô tìm kiếm khi mở từ danh sách Rạp
            if (etSearchCinema != null) {
                etSearchCinema.setHint("Tìm tên phim trong rạp...");
            }
            loadAllShowtimesForCinema(currentCinemaId);
        } else {
            if (etSearchCinema != null) {
                etSearchCinema.setHint("Tìm tên rạp, đường, quận/huyện...");
            }
            if (currentMovieId == -1) currentMovieId = 1;
            loadAllShowtimesForMovie(currentMovieId);
        }
    }

    private void fetchUserLocationAndCinemas() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {

            fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                    .addOnSuccessListener(this, location -> {
                        if (location != null && (location.getLatitude() >= 8.0 && location.getLatitude() <= 24.0)) {
                            userLat = location.getLatitude();
                            userLng = location.getLongitude();
                        }
                        loadCinemaCoordinatesFromApi();
                    })
                    .addOnFailureListener(this, e -> loadCinemaCoordinatesFromApi());
        } else {
            loadCinemaCoordinatesFromApi();
        }
    }

    /** Gọi API `GET /api/cinemas` lấy tọa độ thực tế của tất cả các rạp */
    private void loadCinemaCoordinatesFromApi() {
        ApiClient.getApiService().getAllCinemas().enqueue(new Callback<CinemaResponse>() {
            @Override
            public void onResponse(Call<CinemaResponse> call, Response<CinemaResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().getDuLieu() != null) {
                    for (Cinema c : response.body().getDuLieu()) {
                        cinemaMap.put(c.getCinemaId(), c);
                    }
                    if (!allFetchedGroups.isEmpty() && selectedDate != null && !selectedDate.isEmpty()) {
                        filterGroupsByDate(selectedDate);
                    }
                }
            }

            @Override
            public void onFailure(Call<CinemaResponse> call, Throwable t) {
                // Ignore
            }
        });
    }

    private void readIntentData() {
        Intent intent = getIntent();
        if (intent != null) {
            if (intent.hasExtra("EXTRA_MOVIE_ID")) {
                currentMovieId = intent.getIntExtra("EXTRA_MOVIE_ID", -1);
            }
            if (intent.hasExtra("EXTRA_CINEMA_ID")) {
                currentCinemaId = intent.getIntExtra("EXTRA_CINEMA_ID", -1);
            }
            String title = intent.getStringExtra("EXTRA_MOVIE_TITLE");
            if (title != null && !title.isEmpty()) {
                movieTitle = title;
            }
            String cinemaName = intent.getStringExtra("EXTRA_CINEMA_NAME");
            if (cinemaName != null && !cinemaName.isEmpty()) {
                selectedCinemaName = cinemaName;
            }
            if (intent.hasExtra("EXTRA_SHOWTIME")) {
                filterTimeHour = intent.getStringExtra("EXTRA_SHOWTIME");
            }
            if (intent.hasExtra("EXTRA_IS_COMING_SOON")) {
                isComingSoon = intent.getBooleanExtra("EXTRA_IS_COMING_SOON", false);
            }
        }
    }

    private void bindViews() {
        btnBack = findViewById(R.id.btn_back);
        btnContinue = findViewById(R.id.btn_continue_seat);
        tvHeaderTitle = findViewById(R.id.tv_cinema_header_title);
        tvMovieSubtitle = findViewById(R.id.tv_cinema_header_subtitle);
        tvSelectedLabel = findViewById(R.id.tv_selected_label);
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
                selectedCinemaName = group.getCinemaName() != null ? group.getCinemaName() : selectedCinemaName;

                if (group.getCinemaId() != null && cinemaMap.containsKey(group.getCinemaId())) {
                    selectedCinemaObject = cinemaMap.get(group.getCinemaId());
                }

                if (group.getMovieTitle() != null) {
                    movieTitle = group.getMovieTitle();
                }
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
                    searchShowtimesFromApi(s.toString());
                }

                @Override
                public void afterTextChanged(Editable s) {}
            });
        }
    }

    private void displayIntentData() {
        if (tvMovieSubtitle != null) {
            if (currentCinemaId != -1 && selectedCinemaName != null) {
                tvMovieSubtitle.setText(selectedCinemaName);
            } else {
                tvMovieSubtitle.setText(movieTitle);
            }
        }

        // Nếu là Phim Sắp Chiếu: Tùy biến giao diện theo đúng yêu cầu
        if (isComingSoon) {
            if (tvHeaderTitle != null) {
                tvHeaderTitle.setText("XEM RẠP & SUẤT CHIẾU");
            }
            if (tvSelectedLabel != null) {
                tvSelectedLabel.setText("Rạp và giờ đang chọn:");
            }
            if (btnContinue != null) {
                btnContinue.setText("BẮT ĐẦU ĐI");
                btnContinue.setBackgroundResource(R.drawable.bg_button_outline_red);
                btnContinue.setTextColor(Color.parseColor("#D32F2F"));
            }
        }

        updateSelectedInfoUI();
    }

    /** Gọi API tìm kiếm trực tiếp lên Backend Database với từ khóa `keyword` */
    private void searchShowtimesFromApi(String keyword) {
        Integer movieIdParam = currentCinemaId != -1 ? null : currentMovieId;
        Integer cinemaIdParam = currentCinemaId != -1 ? currentCinemaId : null;

        ApiClient.getApiService().getShowtimes(movieIdParam, cinemaIdParam, selectedDate, keyword.trim()).enqueue(new Callback<ShowtimeResponse>() {
            @Override
            public void onResponse(Call<ShowtimeResponse> call, Response<ShowtimeResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<ShowtimeGroup> list = response.body().getDuLieu();
                    groupList.clear();
                    if (list != null) {
                        groupList.addAll(list);
                    }
                    if (groupAdapter != null) {
                        groupAdapter.notifyDataSetChanged();
                    }
                }
            }

            @Override
            public void onFailure(Call<ShowtimeResponse> call, Throwable t) {
                // Ignore or log
            }
        });
    }

    /** Gọi API lấy toàn bộ suất chiếu của Phim, trích xuất ngày thực tế từ Database */
    private void loadAllShowtimesForMovie(int movieId) {
        ApiClient.getApiService().getShowtimes(movieId, null, null, null).enqueue(new Callback<ShowtimeResponse>() {
            @Override
            public void onResponse(Call<ShowtimeResponse> call, Response<ShowtimeResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<ShowtimeGroup> list = response.body().getDuLieu();
                    if (list != null && !list.isEmpty()) {
                        allFetchedGroups.clear();
                        allFetchedGroups.addAll(list);

                        Set<String> dbDates = new HashSet<>();
                        for (ShowtimeGroup g : list) {
                            if (g.getShowtimes() != null) {
                                for (ShowtimeItem slot : g.getShowtimes()) {
                                    String st = slot.getStartTime();
                                    if (st != null && st.length() >= 10) {
                                        dbDates.add(st.substring(0, 10));
                                    }
                                }
                            }
                        }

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

    /** Gọi API lấy toàn bộ suất chiếu của Rạp, trích xuất ngày thực tế từ Database */
    private void loadAllShowtimesForCinema(int cinemaId) {
        ApiClient.getApiService().getShowtimes(null, cinemaId, null, null).enqueue(new Callback<ShowtimeResponse>() {
            @Override
            public void onResponse(Call<ShowtimeResponse> call, Response<ShowtimeResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<ShowtimeGroup> list = response.body().getDuLieu();
                    if (list != null && !list.isEmpty()) {
                        allFetchedGroups.clear();
                        allFetchedGroups.addAll(list);

                        Set<String> dbDates = new HashSet<>();
                        for (ShowtimeGroup g : list) {
                            if (g.getShowtimes() != null) {
                                for (ShowtimeItem slot : g.getShowtimes()) {
                                    String st = slot.getStartTime();
                                    if (st != null && st.length() >= 10) {
                                        dbDates.add(st.substring(0, 10));
                                    }
                                }
                            }
                        }

                        dateList.clear();
                        dateList.addAll(dbDates);
                        Collections.sort(dateList);

                        setupDateChipAdapter();

                        if (!dateList.isEmpty()) {
                            selectedDate = dateList.get(0);
                            filterGroupsByDate(selectedDate);
                        }
                    } else {
                        Toast.makeText(SelectCinemaActivity.this, "Rạp này hiện chưa có lịch chiếu", Toast.LENGTH_SHORT).show();
                    }
                }
            }

            @Override
            public void onFailure(Call<ShowtimeResponse> call, Throwable t) {
                Toast.makeText(SelectCinemaActivity.this, "Lỗi kết nối lịch chiếu rạp: " + t.getMessage(), Toast.LENGTH_SHORT).show();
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

    /** Lọc các rạp/phim và suất chiếu thực tế thuộc về ngày được chọn, tính khoảng cách GPS & sắp xếp rạp gần nhất lên vị trí số 1 */
    private void filterGroupsByDate(String dateStr) {
        groupList.clear();
        float[] results = new float[1];

        for (ShowtimeGroup g : allFetchedGroups) {
            if (g.getShowtimes() != null) {
                List<ShowtimeItem> validSlots = new ArrayList<>();
                boolean hasMatchingHour = (filterTimeHour == null || filterTimeHour.trim().isEmpty());

                for (ShowtimeItem slot : g.getShowtimes()) {
                    if (slot.getStartTime() != null && slot.getStartTime().startsWith(dateStr)) {
                        validSlots.add(slot);
                        if (filterTimeHour != null && !filterTimeHour.trim().isEmpty()) {
                            if (filterTimeHour.equals(slot.getFormattedTime())) {
                                hasMatchingHour = true;
                            }
                        }
                    }
                }

                if (!validSlots.isEmpty() && hasMatchingHour) {
                    ShowtimeGroup newGroup = new ShowtimeGroup(
                            g.getCinemaId(), g.getCinemaName(), g.getCinemaAddress(),
                            g.getMovieId(), g.getMovieTitle(), g.getDurationMinutes(),
                            g.getGenre(), g.getPosterUrl(), g.getAgeRating(), validSlots
                    );

                    // Đo khoảng cách GPS chuẩn từ vị trí thực tế của người dùng tới rạp
                    if (g.getCinemaId() != null && cinemaMap.containsKey(g.getCinemaId())) {
                        Cinema c = cinemaMap.get(g.getCinemaId());
                        if (c != null && c.getLatitude() != 0 && c.getLongitude() != 0) {
                            Location.distanceBetween(userLat, userLng, c.getLatitude(), c.getLongitude(), results);
                            float distKm = results[0] / 1000f;
                            newGroup.setRawDistanceKm(distKm);
                            newGroup.setFormattedDistance(String.format(Locale.getDefault(), "%.1f km", distKm));
                        }
                    }

                    groupList.add(newGroup);
                }
            }
        }

        // Sắp xếp các rạp theo thứ tự khoảng cách tăng dần (gần nhất lên vị trí số 1) luôn cho mọi luồng
        Collections.sort(groupList, (g1, g2) -> Float.compare(g1.getRawDistanceKm(), g2.getRawDistanceKm()));

        // Gán duy nhất rạp đứng đầu tiên là "Gần bạn nhất"
        for (int i = 0; i < groupList.size(); i++) {
            groupList.get(i).setClosest(i == 0);
        }

        originalGroupList.clear();
        originalGroupList.addAll(groupList);

        if (etSearchCinema != null && etSearchCinema.getText() != null) {
            String query = etSearchCinema.getText().toString();
            if (!query.isEmpty()) {
                searchShowtimesFromApi(query);
            }
        }

        if (groupAdapter != null) {
            groupAdapter.notifyDataSetChanged();
        }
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
                if (isComingSoon) {
                    // Dành cho Phim Sắp Chiếu: Tái sử dụng 100% hàm Dẫn đường Google Maps từ CinemaActivity
                    if (selectedCinemaObject != null && selectedCinemaObject.getLatitude() != 0) {
                        launchGoogleMapsNavigation(selectedCinemaObject);
                    } else if (!groupList.isEmpty()) {
                        Integer cId = groupList.get(0).getCinemaId();
                        if (cId != null && cinemaMap.containsKey(cId)) {
                            launchGoogleMapsNavigation(cinemaMap.get(cId));
                        } else {
                            Toast.makeText(this, "Không tìm thấy thông tin rạp!", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(this, "Vui lòng chọn rạp trước khi bắt đầu đi!", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    // Dành cho Phim Đang Chiếu: Chuyển sang chọn ghế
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
                }
            });
        }
    }

    /** Tái sử dụng 100% hàm Dẫn đường Google Maps từ màn hình Rạp Chiếu (`CinemaActivity`) */
    private void launchGoogleMapsNavigation(Cinema cinema) {
        if (cinema == null || cinema.getLatitude() == 0 || cinema.getLongitude() == 0) {
            Toast.makeText(this, "Không có tọa độ rạp để dẫn đường", Toast.LENGTH_SHORT).show();
            return;
        }

        Uri navUri = Uri.parse("google.navigation:q=" + cinema.getLatitude() + "," + cinema.getLongitude() + "&mode=d");
        Intent mapIntent = new Intent(Intent.ACTION_VIEW, navUri);
        mapIntent.setPackage("com.google.android.apps.maps");

        if (mapIntent.resolveActivity(getPackageManager()) != null) {
            startActivity(mapIntent);
        } else {
            Uri webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=" + cinema.getLatitude() + "," + cinema.getLongitude());
            Intent webIntent = new Intent(Intent.ACTION_VIEW, webUri);
            startActivity(webIntent);
        }
    }
}
