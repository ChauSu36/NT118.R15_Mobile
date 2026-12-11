package com.example.bookingmovietickets;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class NotificationActivity extends AppCompatActivity {

    private static final String CHANNEL_ID = "CQS_VOUCHER_CHANNEL";
    private static final int NOTIFICATION_PERMISSION_REQUEST_CODE = 2002;

    private RecyclerView rvNotifications;
    private NotificationAdapter adapter;
    private final List<NotificationItem> notificationList = new ArrayList<>();
    private final List<NotificationItem> bookingNotifList = new ArrayList<>();
    private final List<NotificationItem> voucherNotifList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_notification);

        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        bindViews();
        setupBottomNav();

        createNotificationChannel();
        checkNotificationPermission();

        fetchPromotionsAndNotify();
        fetchMyBookingsForNotifications();
    }

    @Override
    protected void onResume() {
        super.onResume();
        fetchPromotionsAndNotify();
        fetchMyBookingsForNotifications();
    }

    private void bindViews() {
        rvNotifications = findViewById(R.id.rvNotifications);
        if (rvNotifications != null) {
            rvNotifications.setLayoutManager(new LinearLayoutManager(this));
            adapter = new NotificationAdapter(this, notificationList, item -> {
                if (item.isReminder()) {
                    Intent intent = new Intent(this, BookingSuccessActivity.class);
                    intent.putExtra("EXTRA_BOOKING_ID", item.getBookingId());
                    startActivity(intent);
                    overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
                } else {
                    SharedPrefManager.getInstance(this).setPendingVoucherCode(item.getCode());
                    Toast.makeText(this, "Đã lưu mã " + item.getCode() + "! Hãy chọn ghế để áp dụng tự động.", Toast.LENGTH_LONG).show();
                    openHome();
                }
            });
            rvNotifications.setAdapter(adapter);
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "Thông Báo Voucher & Khuyến Mãi CQS";
            String description = "Nhắc nhở voucher khuyến mãi sắp hết hạn";
            int importance = NotificationManager.IMPORTANCE_DEFAULT;
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, name, importance);
            channel.setDescription(description);

            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }

    private void checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, NOTIFICATION_PERMISSION_REQUEST_CODE);
            }
        }
    }

    private void fetchPromotionsAndNotify() {
        ApiClient.getApiService().getPromotions().enqueue(new Callback<PromotionResponse>() {
            @Override
            public void onResponse(Call<PromotionResponse> call, Response<PromotionResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().getDuLieu() != null) {
                    List<Promotion> promos = response.body().getDuLieu();
                    processPromotionsData(promos);
                }
            }

            @Override
            public void onFailure(Call<PromotionResponse> call, Throwable t) {
                // Ignore or log
            }
        });
    }

    private void fetchMyBookingsForNotifications() {
        String token = SharedPrefManager.getInstance(this).getJwtToken();
        if (token == null || token.isEmpty()) return;

        ApiClient.getApiService().getMyTickets("Bearer " + token).enqueue(new Callback<MyTicketsResponse>() {
            @Override
            public void onResponse(Call<MyTicketsResponse> call, Response<MyTicketsResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().getDuLieu() != null) {
                    List<BookingDetailResponse.BookingDetailData> list = response.body().getDuLieu();
                    processBookingsForNotifications(list);
                }
            }

            @Override
            public void onFailure(Call<MyTicketsResponse> call, Throwable t) {
                // Ignore
            }
        });
    }

    private void processBookingsForNotifications(List<BookingDetailResponse.BookingDetailData> list) {
        bookingNotifList.clear();
        if (list == null || list.isEmpty()) {
            mergeAndRefreshNotifications();
            return;
        }

        // Sắp xếp đơn vé mới vừa thanh toán lên vị trí số 1 trên cùng (bookingId giảm dần)
        Collections.sort(list, (b1, b2) -> Integer.compare(b2.getBookingId(), b1.getBookingId()));

        SimpleDateFormat parser = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault());
        long now = System.currentTimeMillis();
        long thirtyMinsMs = TimeUnit.MINUTES.toMillis(30);

        Set<String> addedKeys = new HashSet<>();

        for (BookingDetailResponse.BookingDetailData b : list) {
            if ("paid".equalsIgnoreCase(b.getStatus())) {
                String keySuccess = "SUCCESS_" + b.getBookingId();

                if (!addedKeys.contains(keySuccess)) {
                    addedKeys.add(keySuccess);
                    String successMsg = "Bạn đã thanh toán thành công vé xem phim \"" + b.getMovieTitle() + "\" tại " + b.getCinemaName() + "!";
                    NotificationItem successItem = new NotificationItem(
                            "🎉 ĐẶT VÉ THÀNH CÔNG",
                            successMsg,
                            "",
                            b.getStartTime() != null ? b.getStartTime() : "Đã thanh toán",
                            0,
                            b.getPosterUrl(),
                            false,
                            "Xem chi tiết hóa đơn >",
                            true,
                            b.getBookingId()
                    );
                    bookingNotifList.add(successItem);
                }

                if (b.getStartTime() != null) {
                    try {
                        Date showtimeDate = parser.parse(b.getStartTime().substring(0, Math.min(b.getStartTime().length(), 19)));
                        if (showtimeDate != null) {
                            long diffMs = showtimeDate.getTime() - now;
                            String keyReminder = "REMINDER_" + b.getBookingId();

                            if (diffMs > 0 && diffMs <= thirtyMinsMs && !addedKeys.contains(keyReminder)) {
                                addedKeys.add(keyReminder);
                                String msg = "Phim \"" + b.getMovieTitle() + "\" sẽ khởi chiếu lúc " + b.getStartTime() + " tại " + b.getCinemaName() + ". Hãy chuẩn bị ra rạp nhé!";
                                NotificationItem reminderItem = new NotificationItem(
                                        "🎬 NHẮC LỊCH CHIẾU SẮP ĐẾN",
                                        msg,
                                        "",
                                        b.getStartTime(),
                                        0,
                                        b.getPosterUrl(),
                                        true,
                                        "Xem chi tiết hóa đơn >",
                                        true,
                                        b.getBookingId()
                                );
                                bookingNotifList.add(reminderItem);
                            }
                        }
                    } catch (Exception ignored) {}
                }
            }
        }

        mergeAndRefreshNotifications();
    }

    private void processPromotionsData(List<Promotion> promos) {
        voucherNotifList.clear();
        if (promos == null || promos.isEmpty()) {
            mergeAndRefreshNotifications();
            return;
        }

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        Date today = new Date();

        for (Promotion promo : promos) {
            try {
                Date endDate = sdf.parse(promo.getEndDate());
                long diffMs = endDate != null ? endDate.getTime() - today.getTime() : 0;
                long daysLeft = TimeUnit.MILLISECONDS.toDays(diffMs);
                if (daysLeft < 0) daysLeft = 0;

                boolean isExpiringSoon = (daysLeft <= 3);

                String title = promo.getTitle() != null ? promo.getTitle().toUpperCase() : "TẶNG VOUCHER KHUYẾN MÃI";
                String message = promo.getDescription();

                NotificationItem item = new NotificationItem(
                        title, message, promo.getCode(), promo.getEndDate(),
                        daysLeft, promo.getImageUrl(), isExpiringSoon
                );

                voucherNotifList.add(item);
            } catch (Exception e) {
                NotificationItem item = new NotificationItem(
                        "TẶNG VOUCHER KHUYẾN MÃI", promo.getDescription(),
                        promo.getCode(), promo.getEndDate(), 10, promo.getImageUrl(), false
                );
                voucherNotifList.add(item);
            }
        }

        mergeAndRefreshNotifications();
    }

    /** Gộp danh sách vé mới nhất và voucher lại mà không bị xóa nhầm dữ liệu của nhau */
    private synchronized void mergeAndRefreshNotifications() {
        notificationList.clear();
        notificationList.addAll(bookingNotifList);
        notificationList.addAll(voucherNotifList);

        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private void setupBottomNav() {
        if (findViewById(R.id.nav_home) != null) {
            findViewById(R.id.nav_home).setOnClickListener(v -> openHome());
        }

        if (findViewById(R.id.nav_cinema) != null) {
            findViewById(R.id.nav_cinema).setOnClickListener(v -> {
                Intent intent = new Intent(this, CinemaActivity.class);
                startActivity(intent);
                finish();
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
            });
        }

        if (findViewById(R.id.nav_notification) != null) {
            findViewById(R.id.nav_notification).setOnClickListener(v ->
                    Toast.makeText(this, "Đang ở màn hình Thông báo", Toast.LENGTH_SHORT).show());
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
