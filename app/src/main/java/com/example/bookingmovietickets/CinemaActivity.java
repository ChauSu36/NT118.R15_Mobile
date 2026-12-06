package com.example.bookingmovietickets;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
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

public class CinemaActivity extends AppCompatActivity {

    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1001;

    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;

    private RecyclerView rvCinemas;
    private EditText edtSearchCinema;
    private ProgressBar progressBar;
    private CinemaAdapter adapter;

    private final List<Cinema> cinemaList = new ArrayList<>();
    private final List<Cinema> originalCinemaList = new ArrayList<>();

    // Tọa độ mặc định trung tâm TP.HCM (Quận 1, Việt Nam)
    private static final double DEFAULT_LAT = 10.7769;
    private static final double DEFAULT_LNG = 106.7009;

    private double userLat = DEFAULT_LAT;
    private double userLng = DEFAULT_LNG;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_cinema);

        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        bindViews();
        setupSearchLogic();
        setupBottomNav();

        // 1. Hiển thị ProgressBar Loading trên Foreground
        if (progressBar != null) {
            progressBar.setVisibility(View.VISIBLE);
        }
        if (rvCinemas != null) {
            rvCinemas.setVisibility(View.GONE);
        }

        // 2. Chạy ngầm định vị GPS (Background Task) & Lấy dữ liệu API
        checkLocationPermissionsAndFetchData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null) {
            adapter.clearAllSelections();
        }
        startLocationUpdates();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (fusedLocationClient != null && locationCallback != null) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
        }
    }

    private void bindViews() {
        rvCinemas = findViewById(R.id.rvCinemas);
        edtSearchCinema = findViewById(R.id.edtSearchCinema);
        progressBar = findViewById(R.id.progressBar);

        if (rvCinemas != null) {
            rvCinemas.setLayoutManager(new LinearLayoutManager(this));
            adapter = new CinemaAdapter(this, cinemaList, new CinemaAdapter.OnCinemaClickListener() {
                @Override
                public void onCinemaClick(Cinema cinema) {
                    // Xử lý chạm thẻ rạp
                }

                @Override
                public void onNavigateClick(Cinema cinema) {
                    launchGoogleMapsNavigation(cinema);
                }
            });
            rvCinemas.setAdapter(adapter);
        }
    }

    /** Kiểm tra xin quyền GPS kép (`FINE` & `COARSE`) */
    private void checkLocationPermissionsAndFetchData() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                    LOCATION_PERMISSION_REQUEST_CODE);
        } else {
            fetchUserLocationHighAccuracy();
            startLocationUpdates();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            fetchUserLocationHighAccuracy();
            startLocationUpdates();
        }
    }

    /** Ép GPS lấy vị trí và kiểm tra nếu tọa độ nằm ngoài Việt Nam (VD: Máy ảo Mỹ) -> Ép về TP.HCM Việt Nam */
    private void fetchUserLocationHighAccuracy() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {

            fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                    .addOnSuccessListener(this, location -> {
                        if (location != null && isLocationInVietnam(location.getLatitude(), location.getLongitude())) {
                            userLat = location.getLatitude();
                            userLng = location.getLongitude();
                        } else {
                            userLat = DEFAULT_LAT;
                            userLng = DEFAULT_LNG;
                        }
                        fetchCinemasFromDatabase();
                    })
                    .addOnFailureListener(this, e -> {
                        userLat = DEFAULT_LAT;
                        userLng = DEFAULT_LNG;
                        fetchCinemasFromDatabase();
                    });
        } else {
            userLat = DEFAULT_LAT;
            userLng = DEFAULT_LNG;
            fetchCinemasFromDatabase();
        }
    }

    /** Lắng nghe cập nhật GPS liên tục khi di chuyển thực tế ngoài đời */
    private void startLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {

            LocationRequest locationRequest = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 4000)
                    .setMinUpdateIntervalMillis(2000)
                    .build();

            locationCallback = new LocationCallback() {
                @Override
                public void onLocationResult(@NonNull LocationResult locationResult) {
                    for (Location location : locationResult.getLocations()) {
                        if (location != null) {
                            if (isLocationInVietnam(location.getLatitude(), location.getLongitude())) {
                                userLat = location.getLatitude();
                                userLng = location.getLongitude();
                            }
                            if (!cinemaList.isEmpty()) {
                                calculateDistancesAndSort(cinemaList);
                                if (adapter != null) {
                                    adapter.notifyDataSetChanged();
                                }
                            }
                        }
                    }
                }
            };

            fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, getMainLooper());
        }
    }

    /** Kiểm tra xem tọa độ có nằm trong lãnh thổ Việt Nam hay không */
    private boolean isLocationInVietnam(double lat, double lng) {
        return (lat >= 8.0 && lat <= 24.0 && lng >= 102.0 && lng <= 110.0);
    }

    private void setupSearchLogic() {
        if (edtSearchCinema != null) {
            edtSearchCinema.addTextChangedListener(new TextWatcher() {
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

    /** Gọi API `GET /api/cinemas` lấy danh sách rạp thật từ Database MySQL */
    private void fetchCinemasFromDatabase() {
        ApiClient.getApiService().getAllCinemas().enqueue(new Callback<CinemaResponse>() {
            @Override
            public void onResponse(Call<CinemaResponse> call, Response<CinemaResponse> response) {
                if (progressBar != null) {
                    progressBar.setVisibility(View.GONE);
                }
                if (rvCinemas != null) {
                    rvCinemas.setVisibility(View.VISIBLE);
                }

                if (response.isSuccessful() && response.body() != null) {
                    List<Cinema> list = response.body().getDuLieu();
                    if (list != null && !list.isEmpty()) {
                        calculateDistancesAndSort(list);

                        originalCinemaList.clear();
                        originalCinemaList.addAll(list);

                        cinemaList.clear();
                        cinemaList.addAll(list);

                        if (adapter != null) {
                            adapter.notifyDataSetChanged();
                        }

                        // Tải các ô giờ chiếu động hôm nay cho từng rạp
                        loadTodayShowtimesForCinemas(list);
                    }
                } else {
                    Toast.makeText(CinemaActivity.this, "Không thể tải danh sách rạp phim", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<CinemaResponse> call, Throwable t) {
                if (progressBar != null) {
                    progressBar.setVisibility(View.GONE);
                }
                if (rvCinemas != null) {
                    rvCinemas.setVisibility(View.VISIBLE);
                }
                Toast.makeText(CinemaActivity.this, "Lỗi kết nối máy chủ rạp: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    /** Tính khoảng cách thực tế từ vị trí tại Việt Nam đến từng rạp và sắp xếp theo khoảng cách tăng dần (gần nhất lên đầu) */
    private void calculateDistancesAndSort(List<Cinema> list) {
        float[] results = new float[1];
        for (Cinema c : list) {
            if (c.getLatitude() != 0 && c.getLongitude() != 0) {
                Location.distanceBetween(userLat, userLng, c.getLatitude(), c.getLongitude(), results);
                float distKm = results[0] / 1000f;
                c.setRawDistanceKm(distKm);
                c.setDistance(String.format(Locale.getDefault(), "%.1f km", distKm));
                c.setNear(false);
            } else {
                c.setRawDistanceKm(1.2f);
                c.setDistance("1.2 km");
            }
        }

        // Sắp xếp danh sách rạp theo khoảng cách tăng dần thực tế (VD: 1.1 km -> 3.5 km -> 5.6 km -> 6.0 km)
        Collections.sort(list, (c1, c2) -> Float.compare(c1.getRawDistanceKm(), c2.getRawDistanceKm()));

        // Gán duy nhất rạp đứng đầu tiên (gần nhất) làm "GẦN BẠN NHẤT"
        if (!list.isEmpty()) {
            list.get(0).setNear(true);
        }
    }

    /** Mở Google Maps Intent bật chế độ dẫn đường giọng nói từng ngã rẽ */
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

    /** Tải các ô suất chiếu hôm nay cho từng rạp (`GET /api/showtimes?cinema_id=...`) */
    private void loadTodayShowtimesForCinemas(List<Cinema> cinemas) {
        String todayDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

        for (Cinema cinema : cinemas) {
            ApiClient.getApiService().getShowtimes(null, cinema.getCinemaId(), todayDate, null).enqueue(new Callback<ShowtimeResponse>() {
                @Override
                public void onResponse(Call<ShowtimeResponse> call, Response<ShowtimeResponse> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        List<ShowtimeGroup> movieGroups = response.body().getDuLieu();
                        if (movieGroups != null) {
                            Set<String> timeSet = new HashSet<>();
                            for (ShowtimeGroup group : movieGroups) {
                                if (group.getShowtimes() != null) {
                                    for (ShowtimeItem slot : group.getShowtimes()) {
                                        if (slot.getFormattedTime() != null && !slot.getFormattedTime().isEmpty()) {
                                            timeSet.add(slot.getFormattedTime());
                                        }
                                    }
                                }
                            }
                            List<String> sortedTimes = new ArrayList<>(timeSet);
                            Collections.sort(sortedTimes);
                            cinema.setShowtimes(sortedTimes);

                            if (adapter != null) {
                                adapter.notifyDataSetChanged();
                            }
                        }
                    }
                }

                @Override
                public void onFailure(Call<ShowtimeResponse> call, Throwable t) {
                    // Ignore
                }
            });
        }
    }

    /** Loại bỏ dấu tiếng Việt (VD: "Bến Thành" -> "ben thanh") để tìm kiếm mờ */
    private String removeVietnameseAccents(String str) {
        if (str == null) return "";
        String normalized = Normalizer.normalize(str, Normalizer.Form.NFD);
        Pattern pattern = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
        return pattern.matcher(normalized).replaceAll("").replaceAll("Đ", "D").replaceAll("đ", "d").toLowerCase().trim();
    }

    /** Lọc danh sách rạp theo từ khóa gõ */
    private void filterCinemaList(String query) {
        cinemaList.clear();
        if (query == null || query.trim().isEmpty()) {
            cinemaList.addAll(originalCinemaList);
        } else {
            String pattern = removeVietnameseAccents(query);
            for (Cinema cinema : originalCinemaList) {
                String nameNormalized = removeVietnameseAccents(cinema.getName());
                String addressNormalized = removeVietnameseAccents(cinema.getAddress());

                if (nameNormalized.contains(pattern) || addressNormalized.contains(pattern)) {
                    cinemaList.add(cinema);
                }
            }
        }
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private void setupBottomNav() {
        if (findViewById(R.id.nav_home) != null) {
            findViewById(R.id.nav_home).setOnClickListener(v -> openHome());
        }

        if (findViewById(R.id.nav_cinema) != null) {
            findViewById(R.id.nav_cinema).setOnClickListener(v ->
                    Toast.makeText(this, "Đang ở màn hình Rạp chiếu", Toast.LENGTH_SHORT).show());
        }

        if (findViewById(R.id.nav_notification) != null) {
            findViewById(R.id.nav_notification).setOnClickListener(v -> {
                Intent intent = new Intent(this, NotificationActivity.class);
                startActivity(intent);
                finish();
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
            });
        }

        if (findViewById(R.id.nav_profile) != null) {
            findViewById(R.id.nav_profile).setOnClickListener(v -> {
                Intent intent = new Intent(this, ProfileActivity.class);
                startActivity(intent);
                finish();
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
            });
        }
    }

    private void openHome() {
        Intent intent = new Intent(this, HomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
        overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
    }
}
