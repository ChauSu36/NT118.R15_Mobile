package com.example.bookingmovietickets;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import retrofit2.Response;

public class ShowtimeReminderWorker extends Worker {

    private static final String CHANNEL_ID = "CQS_VOUCHER_CHANNEL";

    public ShowtimeReminderWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        if (!SharedPrefManager.getInstance(context).isShowtimeReminderEnabled()) {
            return Result.success(); // Công tắc TẮT -> Không làm gì cả
        }

        String token = SharedPrefManager.getInstance(context).getJwtToken();
        if (token == null || token.isEmpty()) {
            return Result.success();
        }

        try {
            Response<MyTicketsResponse> response = ApiClient.getApiService().getMyTickets("Bearer " + token).execute();
            if (response.isSuccessful() && response.body() != null && response.body().getDuLieu() != null) {
                List<BookingDetailResponse.BookingDetailData> list = response.body().getDuLieu();
                SimpleDateFormat parser = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault());
                long now = System.currentTimeMillis();
                long thirtyMinsMs = TimeUnit.MINUTES.toMillis(30);

                for (BookingDetailResponse.BookingDetailData b : list) {
                    if ("paid".equalsIgnoreCase(b.getStatus()) && b.getStartTime() != null) {
                        try {
                            Date showtimeDate = parser.parse(b.getStartTime().substring(0, Math.min(b.getStartTime().length(), 19)));
                            if (showtimeDate != null) {
                                long diffMs = showtimeDate.getTime() - now;
                                // Nếu suất chiếu trong khoảng 0 đến 30 phút nữa
                                if (diffMs > 0 && diffMs <= thirtyMinsMs) {
                                    sendSystemReminderNotification(context, b.getBookingId(), b.getMovieTitle(), b.getCinemaName());
                                }
                            }
                        } catch (Exception ignored) {}
                    }
                }
            }
        } catch (Exception e) {
            return Result.retry();
        }

        return Result.success();
    }

    private void sendSystemReminderNotification(Context context, int bookingId, String movieTitle, String cinemaName) {
        SharedPrefManager pref = SharedPrefManager.getInstance(context);
        if (pref.isReminderSent(bookingId)) {
            return; // Đã nhắc đơn này rồi -> không bắn lại
        }
        if (!pref.isShowtimeReminderEnabled()) {
            return; // Công tắc TẮT -> Không bắn thông báo đẩy hệ thống
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return;
            }
        }

        Intent intent = new Intent(context, BookingSuccessActivity.class);
        intent.putExtra("EXTRA_BOOKING_ID", bookingId);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, bookingId, intent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("🎬 Sắp đến giờ chiếu phim!")
                .setContentText("Phim \"" + movieTitle + "\" tại " + cinemaName + " sắp khởi chiếu trong 30 phút tới!")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
        notificationManager.notify(bookingId + 8888, builder.build());

        pref.markReminderSent(bookingId);
        String notifKey = SharedPrefManager.NOTIF_KEY_REMINDER + bookingId;
        if (pref.getNotificationOccurred(notifKey, 0L) == 0L) {
            pref.markNotificationOccurred(notifKey, System.currentTimeMillis());
        }
    }
}
