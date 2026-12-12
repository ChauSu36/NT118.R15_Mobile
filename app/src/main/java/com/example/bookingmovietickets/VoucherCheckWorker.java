package com.example.bookingmovietickets;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import retrofit2.Response;

public class VoucherCheckWorker extends Worker {

    private static final String CHANNEL_ID = "CQS_VOUCHER_CHANNEL";
    private static final String PREF_NAME = "CqsVoucherPrefs";
    private static final String KEY_SEEN_IDS = "seenPromotionIds";

    public VoucherCheckWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        try {
            Response<PromotionResponse> response = ApiClient.getApiService().getPromotions().execute();
            if (response.isSuccessful() && response.body() != null && response.body().getDuLieu() != null) {
                List<Promotion> promos = response.body().getDuLieu();

                SharedPreferences prefs = getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
                String seenIdsStr = prefs.getString(KEY_SEEN_IDS, "");
                Set<String> seenIds = new HashSet<>();
                if (!seenIdsStr.isEmpty()) {
                    for (String id : seenIdsStr.split(",")) {
                        seenIds.add(id.trim());
                    }
                }

                SharedPrefManager prefManager = SharedPrefManager.getInstance(getApplicationContext());
                boolean hasNewVoucher = false;
                StringBuilder newVoucherTitles = new StringBuilder();
                List<Integer> newPromoIds = new ArrayList<>();

                for (Promotion promo : promos) {
                    if (isVoucherExpired(promo.getEndDate())) {
                        continue;
                    }
                    int promoId = promo.getPromotionId();
                    String promoIdStr = String.valueOf(promoId);
                    if (!seenIds.contains(promoIdStr) && !prefManager.isVoucherSent(promoId)) {
                        // Phát hiện voucher hoàn toàn mới & chưa từng bắn!
                        hasNewVoucher = true;
                        seenIds.add(promoIdStr);
                        prefManager.markVoucherSent(promoId);
                        newPromoIds.add(promoId);
                        if (newVoucherTitles.length() > 0) newVoucherTitles.append(", ");
                        newVoucherTitles.append(promo.getTitle());
                    }
                }

                if (hasNewVoucher) {
                    // Lưu lại danh sách ID đã thấy
                    prefs.edit().putString(KEY_SEEN_IDS, TextUtils.join(",", seenIds)).apply();

                    if (SharedPrefManager.getInstance(getApplicationContext()).isShowtimeReminderEnabled()) {
                        long now = System.currentTimeMillis();
                        for (Integer promoId : newPromoIds) {
                            String notifKey = SharedPrefManager.NOTIF_KEY_VOUCHER + promoId;
                            if (SharedPrefManager.getInstance(getApplicationContext()).getNotificationOccurred(notifKey, 0L) == 0L) {
                                SharedPrefManager.getInstance(getApplicationContext()).markNotificationOccurred(notifKey, now);
                            }
                        }
                    }

                    // Bắn thông báo đẩy ra thanh trạng thái ngay cả khi tắt app
                    triggerBackgroundPushNotification(getApplicationContext(), "🎁 Có ưu đãi mới: " + newVoucherTitles.toString());
                }
            }
            return Result.success();
        } catch (Exception e) {
            return Result.retry();
        }
    }

    private boolean isVoucherExpired(String endDateStr) {
        if (endDateStr == null || endDateStr.trim().isEmpty()) return false;
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            Date endDate = sdf.parse(endDateStr);
            if (endDate == null) return false;
            Calendar endOfDay = Calendar.getInstance();
            endOfDay.setTime(endDate);
            endOfDay.set(Calendar.HOUR_OF_DAY, 23);
            endOfDay.set(Calendar.MINUTE, 59);
            endOfDay.set(Calendar.SECOND, 59);
            endOfDay.set(Calendar.MILLISECOND, 999);
            return System.currentTimeMillis() > endOfDay.getTimeInMillis();
        } catch (Exception e) {
            return false;
        }
    }

    private void triggerBackgroundPushNotification(Context context, String message) {
        if (!SharedPrefManager.getInstance(context).isShowtimeReminderEnabled()) {
            return; // Công tắc TẮT -> CHẶN không cho bắn thông báo đẩy voucher ra thanh trạng thái
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "CQS CINEMA - Thông Báo Hệ Thống";
            String description = "Nhắc nhở voucher khuyến mãi sắp hết hạn và mới";
            int importance = NotificationManager.IMPORTANCE_DEFAULT;
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, name, importance);
            channel.setDescription(description);

            NotificationManager notificationManager = context.getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }

        Intent intent = new Intent(context, NotificationActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, 999, intent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("🎁 CQS Cinema - Ưu Đãi Mới!")
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        try {
            NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
            notificationManager.notify(8888, builder.build());
        } catch (SecurityException ignored) {}
    }
}
