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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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
            adapter = new NotificationAdapter(this, notificationList, new NotificationAdapter.OnNotificationClickListener() {
                @Override
                public void onApplyClick(NotificationItem item) {
                    if (item.isReminder()) {
                        Intent intent = new Intent(NotificationActivity.this, BookingSuccessActivity.class);
                        intent.putExtra("EXTRA_BOOKING_ID", item.getBookingId());
                        startActivity(intent);
                        overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
                    } else {
                        SharedPrefManager.getInstance(NotificationActivity.this).setPendingVoucherCode(item.getCode());
                        Toast.makeText(NotificationActivity.this, "Đã lưu mã " + item.getCode() + "! Hãy chọn ghế để áp dụng tự động.", Toast.LENGTH_LONG).show();
                        openHome();
                    }
                }

                @Override
                public void onDeleteClick(NotificationItem item, int position) {
                    String uniqueKey = item.getTitle() + "_" + item.getBookingId() + "_" + item.getCode();
                    SharedPrefManager.getInstance(NotificationActivity.this).dismissNotification(uniqueKey);

                    if (position >= 0 && position < notificationList.size()) {
                        notificationList.remove(position);
                        adapter.notifyItemRemoved(position);
                    } else {
                        notificationList.remove(item);
                        adapter.notifyDataSetChanged();
                    }
                    Toast.makeText(NotificationActivity.this, "Đã xóa thông báo", Toast.LENGTH_SHORT).show();
                }
            });
            rvNotifications.setAdapter(adapter);
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "CQS CINEMA - Thông Báo Hệ Thống";
            String description = "Nhắc nhở vé xem phim & voucher khuyến mãi";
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
                // Ignore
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

        Map<Integer, BookingDetailResponse.BookingDetailData> uniqueMap = new LinkedHashMap<>();
        for (BookingDetailResponse.BookingDetailData b : list) {
            if (b.getBookingId() > 0 && !uniqueMap.containsKey(b.getBookingId())) {
                uniqueMap.put(b.getBookingId(), b);
            }
        }
        List<BookingDetailResponse.BookingDetailData> uniqueList = new ArrayList<>(uniqueMap.values());
        Collections.sort(uniqueList, (b1, b2) -> Integer.compare(b2.getBookingId(), b1.getBookingId()));

        SimpleDateFormat parser = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault());
        long now = System.currentTimeMillis();
        long thirtyMinsMs = TimeUnit.MINUTES.toMillis(30);

        Set<String> addedKeys = new HashSet<>();
        Set<String> dismissedSet = SharedPrefManager.getInstance(this).getDismissedNotifs();

        for (BookingDetailResponse.BookingDetailData b : uniqueList) {
            if ("paid".equalsIgnoreCase(b.getStatus())) {
                String formattedShowtime = formatShowtimeString(b.getStartTime());
                long showtimeMs = parseIsoToMillis(b.getStartTime());

                // 1. Thêm thông báo "Đặt vé thành công"
                String successTitle = "🎉 ĐẶT VÉ THÀNH CÔNG";
                String keySuccess = successTitle + "_" + b.getBookingId() + "_";
                if (!addedKeys.contains(keySuccess) && !dismissedSet.contains(keySuccess)) {
                    addedKeys.add(keySuccess);

                    String bookingTimeStr = (b.getPaidAt() != null && !b.getPaidAt().trim().isEmpty())
                            ? b.getPaidAt()
                            : b.getCreatedAt();
                    long bookingTimeMs = parseDateTimeToMillis(bookingTimeStr);

                    String successKey = SharedPrefManager.NOTIF_KEY_SUCCESS + b.getBookingId();
                    long successAt = bookingTimeMs > 0L
                            ? bookingTimeMs
                            : SharedPrefManager.getInstance(this).getNotificationOccurred(successKey, 0L);
                    if (successAt <= 0L) {
                        successAt = showtimeMs > 0L ? Math.min(showtimeMs - TimeUnit.MINUTES.toMillis(15), System.currentTimeMillis()) : System.currentTimeMillis();
                    }
                    SharedPrefManager.getInstance(this).markNotificationOccurred(successKey, successAt);

                    String displayBookingTime = formatDateTimeToVietnamese(bookingTimeStr, null);
                    String successTimeLabel = !"--/--/----".equals(displayBookingTime)
                            ? displayBookingTime
                            : "Đặt lúc: --:--";

                    String successMsg = "Bạn đã thanh toán thành công vé xem phim \"" + b.getMovieTitle() + "\" tại " + b.getCinemaName() + "!";
                    NotificationItem successItem = new NotificationItem(
                            successTitle,
                            successMsg,
                            "",
                            successTimeLabel,
                            0,
                            b.getPosterUrl(),
                            false,
                            "Xem chi tiết hóa đơn >",
                            true,
                            b.getBookingId(),
                            successAt
                    );
                    bookingNotifList.add(successItem);
                }

                // 2. Thêm thông báo "Nhắc lịch chiếu sắp đến" (CHỈ HIỆN KHI THỜI GIÁN CHIẾU - HIỆN TẠI <= 30 PHÚT HOẶC ĐÃ TỪNG NHẮC)
                if (b.getStartTime() != null) {
                    try {
                        Date showtimeDate = parser.parse(b.getStartTime().substring(0, Math.min(b.getStartTime().length(), 19)));
                        if (showtimeDate != null) {
                            long diffMs = showtimeDate.getTime() - now;
                            String keyReminder = "REMINDER_" + b.getBookingId();
                            String reminderKeyPrefs = SharedPrefManager.NOTIF_KEY_REMINDER + b.getBookingId();
                            long existingReminderAt = SharedPrefManager.getInstance(this).getNotificationOccurred(reminderKeyPrefs, 0L);

                            // Điều kiện chuẩn: Đã từng nhắc trước đó HOẶC hiện tại đang trong khoảng <= 30 phút nữa
                            if ((existingReminderAt > 0L || (diffMs > 0 && diffMs <= thirtyMinsMs)) && !addedKeys.contains(keyReminder) && !dismissedSet.contains(keyReminder)) {
                                addedKeys.add(keyReminder);

                                long reminderAt = existingReminderAt > 0L ? existingReminderAt : showtimeDate.getTime() - thirtyMinsMs;
                                if (existingReminderAt <= 0L) {
                                    SharedPrefManager.getInstance(this).markNotificationOccurred(reminderKeyPrefs, reminderAt);
                                }

                                String label = formatRemainingTimeLabel(showtimeDate.getTime(), now, b.getStartTime());
                                String msg = "Phim \"" + b.getMovieTitle() + "\" sẽ khởi chiếu lúc " + formattedShowtime + " tại " + b.getCinemaName() + ". Hãy chuẩn bị ra rạp nhé!";
                                NotificationItem reminderItem = new NotificationItem(
                                        "🎬 NHẮC LỊCH CHIẾU SẮP ĐẾN",
                                        msg,
                                        "",
                                        label,
                                        0,
                                        b.getPosterUrl(),
                                        true, // isReminder = true
                                        "Xem chi tiết hóa đơn >",
                                        true,
                                        b.getBookingId(),
                                        reminderAt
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

    private String formatRemainingTimeLabel(long showtimeMs, long nowMs, String isoDateStr) {
        long diffMs = showtimeMs - nowMs;
        long mins = TimeUnit.MILLISECONDS.toMinutes(diffMs);
        if (mins < 0) mins = 0;

        String remainingStr;
        if (mins < 60) {
            remainingStr = mins + " phút";
        } else {
            long hours = mins / 60;
            long remainMins = mins % 60;
            if (remainMins == 0) {
                remainingStr = hours + " giờ";
            } else {
                remainingStr = hours + " giờ " + remainMins + " phút";
            }
        }

        String formattedDate = "--/--/----";
        try {
            SimpleDateFormat parser = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault());
            Date date = parser.parse(isoDateStr.substring(0, Math.min(isoDateStr.length(), 19)));
            if (date != null) {
                SimpleDateFormat fmtDate = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
                formattedDate = fmtDate.format(date);
            }
        } catch (Exception ignored) {}

        return "Còn: " + remainingStr + " • " + formattedDate;
    }

    private long parseIsoToMillis(String isoDateStr) {
        if (isoDateStr == null || isoDateStr.trim().isEmpty()) return 0L;
        try {
            SimpleDateFormat parser = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault());
            Date date = parser.parse(isoDateStr.substring(0, Math.min(isoDateStr.length(), 19)));
            return date != null ? date.getTime() : 0L;
        } catch (Exception e) {
            return 0L;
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

    private long parseDateToMillis(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) return 0L;
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            Date date = sdf.parse(dateStr);
            return date != null ? date.getTime() : 0L;
        } catch (Exception e) {
            return 0L;
        }
    }

    private long parseDateTimeToMillis(String dateTimeStr) {
        if (dateTimeStr == null || dateTimeStr.trim().isEmpty()) return 0L;
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
            Date date = sdf.parse(dateTimeStr);
            if (date != null) return date.getTime();
        } catch (Exception ignored) {}

        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault());
            Date date = sdf.parse(dateTimeStr.substring(0, Math.min(dateTimeStr.length(), 19)));
            if (date != null) return date.getTime();
        } catch (Exception ignored) {}

        return parseDateToMillis(dateTimeStr);
    }

    private String formatDateTimeToVietnamese(String dateTimeStr, String fallbackDateStr) {
        if (dateTimeStr != null && !dateTimeStr.trim().isEmpty()) {
            try {
                SimpleDateFormat parser = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
                Date date = parser.parse(dateTimeStr);
                if (date != null) {
                    SimpleDateFormat formatter = new SimpleDateFormat("HH:mm • dd/MM/yyyy", Locale.getDefault());
                    return formatter.format(date);
                }
            } catch (Exception ignored) {}

            try {
                SimpleDateFormat parser = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault());
                Date date = parser.parse(dateTimeStr.substring(0, Math.min(dateTimeStr.length(), 19)));
                if (date != null) {
                    SimpleDateFormat formatter = new SimpleDateFormat("HH:mm • dd/MM/yyyy", Locale.getDefault());
                    return formatter.format(date);
                }
            } catch (Exception ignored) {}
        }
        return formatDateToVietnamese(fallbackDateStr);
    }

    private String formatDateToVietnamese(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) return "--/--/----";
        try {
            SimpleDateFormat parser = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            Date date = parser.parse(dateStr);
            if (date != null) {
                SimpleDateFormat formatter = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
                return formatter.format(date);
            }
        } catch (Exception e) {
            return dateStr;
        }
        return dateStr;
    }

    private void processPromotionsData(List<Promotion> promos) {
        voucherNotifList.clear();
        if (promos == null || promos.isEmpty()) {
            mergeAndRefreshNotifications();
            return;
        }

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        Date today = new Date();
        Set<String> dismissedSet = SharedPrefManager.getInstance(this).getDismissedNotifs();

        for (Promotion promo : promos) {
            try {
                Date endDate = sdf.parse(promo.getEndDate());
                if (endDate != null) {
                    long endOfDayMs = endDate.getTime() + TimeUnit.HOURS.toMillis(23) + TimeUnit.MINUTES.toMillis(59) + TimeUnit.SECONDS.toMillis(59);
                    if (today.getTime() > endOfDayMs) {
                        continue; // Voucher đã hết hạn -> không hiển thị và không bắn lên thanh trạng thái
                    }
                }
                long diffMs = endDate != null ? endDate.getTime() - today.getTime() : 0;
                long daysLeft = TimeUnit.MILLISECONDS.toDays(diffMs);
                if (daysLeft < 0) daysLeft = 0;

                boolean isExpiringSoon = (daysLeft <= 3);

                String title = promo.getTitle() != null ? promo.getTitle().toUpperCase() : "TẶNG VOUCHER KHUYẾN MÃI";
                String message = promo.getDescription();
                String uniqueKey = title + "_-1_" + promo.getCode();

                if (dismissedSet.contains(uniqueKey)) {
                    continue;
                }

                String displayDateTime = formatDateTimeToVietnamese(promo.getCreatedAt(), promo.getStartDate());
                long voucherTimestamp = parseDateTimeToMillis(promo.getCreatedAt());
                if (voucherTimestamp <= 0L) {
                    voucherTimestamp = parseDateToMillis(promo.getStartDate());
                }

                // Tự động bắn thông báo đẩy ra thanh trạng thái TỨC THÌ khi phát hiện voucher mới trên app
                if (!SharedPrefManager.getInstance(this).isVoucherSent(promo.getPromotionId())) {
                    sendVoucherSystemPushNotification(promo.getPromotionId(), promo.getCode(), title);
                }

                NotificationItem item = new NotificationItem(
                        title, message, promo.getCode(), displayDateTime,
                        daysLeft, promo.getImageUrl(), isExpiringSoon,
                        "Áp dụng ngay >", false, -1, voucherTimestamp
                );

                voucherNotifList.add(item);
            } catch (Exception e) {
                String title = "TẶNG VOUCHER KHUYẾN MÃI";
                String uniqueKey = title + "_-1_" + promo.getCode();
                if (dismissedSet.contains(uniqueKey)) continue;

                String displayDateTime = formatDateTimeToVietnamese(promo.getCreatedAt(), promo.getStartDate());
                long voucherTimestamp = parseDateTimeToMillis(promo.getCreatedAt());
                if (voucherTimestamp <= 0L) {
                    voucherTimestamp = parseDateToMillis(promo.getStartDate());
                }

                NotificationItem item = new NotificationItem(
                        title, promo.getDescription(),
                        promo.getCode(), displayDateTime, 10, promo.getImageUrl(), false,
                        "Áp dụng ngay >", false, -1, voucherTimestamp
                );
                voucherNotifList.add(item);
            }
        }

        mergeAndRefreshNotifications();
    }

    private void sendVoucherSystemPushNotification(int promoId, String code, String title) {
        if (!SharedPrefManager.getInstance(this).isShowtimeReminderEnabled()) return;

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        Intent intent = new Intent(this, NotificationActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, promoId + 9000, intent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("🎁 CQS CINEMA - Ưu Đãi Mới!")
                .setContentText("Mã " + code + ": " + title)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        try {
            NotificationManagerCompat notificationManager = NotificationManagerCompat.from(this);
            notificationManager.notify(promoId + 9000, builder.build());
            SharedPrefManager.getInstance(this).markVoucherSent(promoId);
        } catch (SecurityException ignored) {}
    }

    private synchronized void mergeAndRefreshNotifications() {
        notificationList.clear();
        notificationList.addAll(bookingNotifList);
        notificationList.addAll(voucherNotifList);

        Collections.sort(notificationList, (n1, n2) -> Long.compare(n2.getOccurredAt(), n1.getOccurredAt()));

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
