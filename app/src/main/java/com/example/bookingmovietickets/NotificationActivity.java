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
import java.util.Date;
import java.util.List;
import java.util.Locale;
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

        // 1. Khởi tạo Notification Channel cho đẩy thông báo ra thanh trạng thái
        createNotificationChannel();

        // 2. Xin quyền gửi thông báo trên Android 13+
        checkNotificationPermission();

        // 3. Tải danh sách voucher từ API Backend & 4. Tải vé đặt để nhắc lịch chiếu 30 phút
        fetchPromotionsAndNotify();
        fetchMyBookingsForNotifications();
    }

    private void bindViews() {
        rvNotifications = findViewById(R.id.rvNotifications);
        if (rvNotifications != null) {
            rvNotifications.setLayoutManager(new LinearLayoutManager(this));
            adapter = new NotificationAdapter(this, notificationList, item -> {
                if (item.isReminder()) {
                    // Mở màn hình Chi tiết hóa đơn (BookingSuccessActivity)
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

    /** Gọi API `GET /api/promotions` nạp danh sách voucher thật & nhắc nhở sắp hết hạn */
    private void fetchPromotionsAndNotify() {
        ApiClient.getApiService().getPromotions().enqueue(new Callback<PromotionResponse>() {
            @Override
            public void onResponse(Call<PromotionResponse> call, Response<PromotionResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().getDuLieu() != null) {
                    List<Promotion> promos = response.body().getDuLieu();
                    processPromotionsData(promos);
                } else {
                    Toast.makeText(NotificationActivity.this, "Không thể tải danh sách thông báo", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<PromotionResponse> call, Throwable t) {
                Toast.makeText(NotificationActivity.this, "Lỗi kết nối thông báo: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    /** Gọi API `GET /api/bookings/my-tickets` kiểm tra suất chiếu sắp đến trong 30 phút */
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
        SimpleDateFormat parser = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault());
        long now = System.currentTimeMillis();
        long thirtyMinsMs = TimeUnit.MINUTES.toMillis(30);

        for (BookingDetailResponse.BookingDetailData b : list) {
            if ("paid".equalsIgnoreCase(b.getStatus()) && b.getStartTime() != null) {
                try {
                    Date showtimeDate = parser.parse(b.getStartTime().substring(0, Math.min(b.getStartTime().length(), 19)));
                    if (showtimeDate != null) {
                        long diffMs = showtimeDate.getTime() - now;
                        // Nếu suất chiếu trong khoảng từ bây giờ đến 30 phút nữa (0 < diffMs <= 30 phút)
                        if (diffMs > 0 && diffMs <= thirtyMinsMs) {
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
                            notificationList.add(0, reminderItem);

                            // Bắn thông báo đẩy ra thanh trạng thái
                            sendShowtimeReminderNotification(b.getBookingId(), b.getMovieTitle(), b.getCinemaName());
                        }
                    }
                } catch (Exception ignored) {}
            }
        }

        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private void sendShowtimeReminderNotification(int bookingId, String movieTitle, String cinemaName) {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return;
        }

        Intent intent = new Intent(this, BookingSuccessActivity.class);
        intent.putExtra("EXTRA_BOOKING_ID", bookingId);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, bookingId, intent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("🎬 Sắp đến giờ chiếu phim!")
                .setContentText("Phim " + movieTitle + " tại " + cinemaName + " sắp khởi chiếu trong 30 phút tới!")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(this);
        notificationManager.notify(bookingId + 8888, builder.build());
    }

    /** Bóc tách ngày hết hạn `end_date`, tính số ngày còn lại và đẩy thông báo thanh trạng thái */
    private void processPromotionsData(List<Promotion> promos) {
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

                notificationList.add(item);

                // Bắn thông báo đẩy thật ra thanh trạng thái điện thoại nếu voucher sắp hết hạn (<= 3 ngày)
                if (isExpiringSoon) {
                    sendSystemPushNotification(promo.getPromotionId(), promo.getCode(), promo.getTitle(), daysLeft);
                }

            } catch (Exception e) {
                NotificationItem item = new NotificationItem(
                        "TẶNG VOUCHER KHUYẾN MÃI", promo.getDescription(),
                        promo.getCode(), promo.getEndDate(), 10, promo.getImageUrl(), false
                );
                notificationList.add(item);
            }
        }

        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    /** Bắn thông báo đẩy thật ra thanh trạng thái (Status Bar Push Notification) */
    private void sendSystemPushNotification(int notificationId, String code, String title, long daysLeft) {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return;
        }

        Intent intent = new Intent(this, NotificationActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, notificationId, intent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("🔥 Mã " + code + " sắp hết hạn!")
                .setContentText("Chỉ còn " + daysLeft + " ngày nữa! Dùng ngay " + title)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(this);
        notificationManager.notify(notificationId, builder.build());
    }

    private void setupBottomNav() {
        if (findViewById(R.id.nav_home) != null) {
            findViewById(R.id.nav_home).setOnClickListener(v -> {
                Intent intent = new Intent(this, HomeActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
                finish();
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
            });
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
