package com.example.bookingmovietickets;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.zxing.BarcodeFormat;

import com.journeyapps.barcodescanner.BarcodeEncoder;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PaymentActivity extends AppCompatActivity {

    private static final long COUNTDOWN_MILLIS = 10 * 60 * 1000;
    private static final String CHANNEL_ID = "CQS_VOUCHER_CHANNEL";

    private TextView tvCountdown, tvAmount, tvStatus, tvTransferCode;
    private ImageView ivQrPlaceholder;
    private TextView btnCancelPayment;

    private CountDownTimer countDownTimer;
    private final Handler pollingHandler = new Handler(Looper.getMainLooper());
    private Runnable pollingRunnable;

    private int bookingId = -1;
    private long orderCode = 0;
    private int totalPrice = 0;
    private String qrCodePayload = "";
    private String checkoutUrl = "";
    private String movieTitle = "Đặt vé phim";

    private final DecimalFormat formatter = new DecimalFormat("#,###");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_payment);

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

        // 1. Hiển thị thông tin tổng tiền và mã chuyển khoản ngay lập tức
        displayPaymentInfo();

        // 2. Tạo mã QR VietQR từ payload thanh toán qua ZXing
        generateVietQrCode(qrCodePayload);

        // 3. Khởi động bộ đếm ngược 10 phút hủy đơn
        startCountdownTimer();

        // 4. Bắt đầu Polling ngầm gọi API kiểm tra trạng thái thanh toán từ PayOS
        startPaymentPolling();
    }

    private void readIntentData() {
        Intent intent = getIntent();
        if (intent != null) {
            bookingId = intent.getIntExtra("EXTRA_BOOKING_ID", -1);
            orderCode = intent.getLongExtra("EXTRA_ORDER_CODE", 0);
            totalPrice = intent.getIntExtra("EXTRA_TOTAL_PRICE", 0);
            qrCodePayload = intent.getStringExtra("EXTRA_QR_CODE");
            checkoutUrl = intent.getStringExtra("EXTRA_CHECKOUT_URL");
            if (intent.hasExtra("EXTRA_MOVIE_TITLE")) {
                movieTitle = intent.getStringExtra("EXTRA_MOVIE_TITLE");
            }
        }
        if (qrCodePayload == null || qrCodePayload.isEmpty()) {
            qrCodePayload = "CQS_ORDER_" + orderCode;
        }
    }

    private void bindViews() {
        tvCountdown = findViewById(R.id.tv_countdown);
        tvAmount = findViewById(R.id.tv_amount);
        tvStatus = findViewById(R.id.tv_status);
        tvTransferCode = findViewById(R.id.tv_transfer_code);
        ivQrPlaceholder = findViewById(R.id.iv_qr_placeholder);
        btnCancelPayment = findViewById(R.id.btn_cancel_payment);
    }

    private void displayPaymentInfo() {
        if (tvAmount != null) {
            tvAmount.setText(formatter.format(totalPrice) + " đ");
        }
        if (tvTransferCode != null) {
            tvTransferCode.setText("VE CQS " + orderCode);
        }
    }

    private void generateVietQrCode(String payload) {
        if (ivQrPlaceholder == null) return;
        try {
            BarcodeEncoder barcodeEncoder = new BarcodeEncoder();
            Bitmap bitmap = barcodeEncoder.encodeBitmap(payload, BarcodeFormat.QR_CODE, 500, 500);
            ivQrPlaceholder.setImageBitmap(bitmap);
        } catch (Exception e) {
            Log.e("PaymentActivity", "Lỗi vẽ mã QR: " + e.getMessage());
        }
    }

    private void startCountdownTimer() {
        countDownTimer = new CountDownTimer(COUNTDOWN_MILLIS, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long minutes = TimeUnit.MILLISECONDS.toMinutes(millisUntilFinished);
                long seconds = TimeUnit.MILLISECONDS.toSeconds(millisUntilFinished) % 60;
                if (tvCountdown != null) {
                    tvCountdown.setText(String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds));
                }
            }

            @Override
            public void onFinish() {
                if (tvCountdown != null) tvCountdown.setText("00:00");
                if (tvStatus != null) {
                    tvStatus.setText("Đơn hàng đã hết hạn thanh toán!");
                    tvStatus.setTextColor(Color.parseColor("#D32F2F"));
                }
                Toast.makeText(PaymentActivity.this, "Đã hết thời gian thanh toán!", Toast.LENGTH_SHORT).show();
                finish();
            }
        }.start();
    }

    private void startPaymentPolling() {
        pollingRunnable = new Runnable() {
            @Override
            public void run() {
                checkPaymentStatusFromBackend();
            }
        };
        pollingHandler.postDelayed(pollingRunnable, 3000); // Poll mỗi 3 giây
    }

    private void checkPaymentStatusFromBackend() {
        if (bookingId == -1) return;
        String token = SharedPrefManager.getInstance(this).getJwtToken();
        if (token == null || token.isEmpty()) return;

        ApiClient.getApiService().getBookingById("Bearer " + token, bookingId).enqueue(new Callback<BookingDetailResponse>() {
            @Override
            public void onResponse(Call<BookingDetailResponse> call, Response<BookingDetailResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().getDuLieu() != null) {
                    BookingDetailResponse.BookingDetailData detail = response.body().getDuLieu();
                    String status = detail.getStatus();

                    if ("paid".equalsIgnoreCase(status)) {
                        // Thanh toán thành công! Dừng Polling & Chuyển sang màn hình thành công
                        stopPollingAndTimer();

                        String successKey = SharedPrefManager.NOTIF_KEY_SUCCESS + detail.getBookingId();
                        if (SharedPrefManager.getInstance(PaymentActivity.this).getNotificationOccurred(successKey, 0L) == 0L) {
                            SharedPrefManager.getInstance(PaymentActivity.this).markNotificationOccurred(successKey, System.currentTimeMillis());
                        }

                        if (SharedPrefManager.getInstance(PaymentActivity.this).isShowtimeReminderEnabled()) {
                            sendSuccessNotification(detail.getMovieTitle());

                            // BẮN NGAY LẬP TỨC THÔNG BÁO NHẮC LỊCH CHIẾU RA THANH TRẠNG THÁI NẾU TRONG VÒNG 30 PHÚT TỚI
                            checkAndSendShowtimeReminderImmediate(detail);
                        } else {
                            SharedPrefManager.getInstance(PaymentActivity.this).addPendingSuccessNotif(detail.getBookingId(), detail.getMovieTitle());
                        }

                        Intent intent = new Intent(PaymentActivity.this, BookingSuccessActivity.class);
                        intent.putExtra("EXTRA_BOOKING_ID", detail.getBookingId());
                        intent.putExtra("EXTRA_MOVIE_TITLE", detail.getMovieTitle());
                        intent.putExtra("EXTRA_CINEMA_NAME", detail.getCinemaName());
                        intent.putExtra("EXTRA_ROOM_NAME", detail.getRoomName());
                        intent.putExtra("EXTRA_START_TIME", detail.getStartTime());
                        intent.putExtra("EXTRA_TOTAL_PRICE", (int) detail.getTotalPrice());

                        StringBuilder seatsSb = new StringBuilder();
                        if (detail.getSeats() != null) {
                            for (int i = 0; i < detail.getSeats().size(); i++) {
                                if (i > 0) seatsSb.append(", ");
                                seatsSb.append(detail.getSeats().get(i).getSeatName());
                            }
                        }
                        intent.putExtra("EXTRA_SEATS", seatsSb.toString());

                        startActivity(intent);
                        finish();
                        overridePendingTransition(R.anim.fade_in, R.anim.fade_out);

                    } else if ("expired".equalsIgnoreCase(status) || "cancelled".equalsIgnoreCase(status)) {
                        stopPollingAndTimer();
                        Toast.makeText(PaymentActivity.this, "Đơn đặt vé đã bị hủy hoặc hết hạn!", Toast.LENGTH_SHORT).show();
                        finish();
                        overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
                    } else {
                        // Vẫn đang pending -> Tiếp tục hẹn Polling sau 3 giây nữa
                        pollingHandler.postDelayed(pollingRunnable, 3000);
                    }
                } else {
                    pollingHandler.postDelayed(pollingRunnable, 3000);
                }
            }

            @Override
            public void onFailure(Call<BookingDetailResponse> call, Throwable t) {
                pollingHandler.postDelayed(pollingRunnable, 3000);
            }
        });
    }

    private void sendSuccessNotification(String title) {
        SharedPrefManager pref = SharedPrefManager.getInstance(this);
        if (pref.isSuccessPushSent(bookingId)) {
            return; // Đơn này đã thông báo rồi -> không bắn lại
        }
        if (!pref.isShowtimeReminderEnabled()) {
            return; // Công tắc TẮT -> CHẶN NGAY không bắn thông báo đặt vé thành công ra thanh trạng thái!
        }

        try {
            Intent intent = new Intent(this, TicketHistoryActivity.class);
            PendingIntent pendingIntent = PendingIntent.getActivity(
                    this, 101, intent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

            NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setContentTitle("🎉 Đặt vé thành công!")
                    .setContentText("Bạn đã thanh toán thành công vé xem phim " + title + "!")
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setContentIntent(pendingIntent)
                    .setAutoCancel(true);

            NotificationManagerCompat notificationManager = NotificationManagerCompat.from(this);
            notificationManager.notify(7777 + (bookingId > 0 ? bookingId : 0), builder.build());
            SharedPrefManager.getInstance(this).markSuccessPushSent(bookingId);
        } catch (SecurityException ignored) {}
    }

    private void checkAndSendShowtimeReminderImmediate(BookingDetailResponse.BookingDetailData detail) {
        if (detail == null || detail.getStartTime() == null) return;
        try {
            SimpleDateFormat parser = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault());
            Date showtimeDate = parser.parse(detail.getStartTime().substring(0, Math.min(detail.getStartTime().length(), 19)));
            if (showtimeDate != null) {
                long diffMs = showtimeDate.getTime() - System.currentTimeMillis();
                long thirtyMinsMs = TimeUnit.MINUTES.toMillis(30);
                if (diffMs > 0 && diffMs <= thirtyMinsMs) {
                    String reminderKey = SharedPrefManager.NOTIF_KEY_REMINDER + detail.getBookingId();
                    if (SharedPrefManager.getInstance(this).getNotificationOccurred(reminderKey, 0L) == 0L) {
                        SharedPrefManager.getInstance(this).markNotificationOccurred(reminderKey, System.currentTimeMillis());
                    }
                    sendShowtimeReminderNotification(detail.getBookingId(), detail.getMovieTitle(), detail.getCinemaName());
                }
            }
        } catch (Exception ignored) {}
    }

    private void sendShowtimeReminderNotification(int bookingId, String movieTitle, String cinemaName) {
        if (!SharedPrefManager.getInstance(this).isShowtimeReminderEnabled()) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return;
            }
        }

        Intent intent = new Intent(this, BookingSuccessActivity.class);
        intent.putExtra("EXTRA_BOOKING_ID", bookingId);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, bookingId, intent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("🎬 Sắp đến giờ chiếu phim!")
                .setContentText("Phim \"" + movieTitle + "\" tại " + cinemaName + " sắp khởi chiếu trong 30 phút tới!")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(this);
        notificationManager.notify(bookingId + 8888, builder.build());
    }

    private void setupEvents() {
        if (btnCancelPayment != null) {
            btnCancelPayment.setOnClickListener(v -> {
                Toast.makeText(this, "Đã hủy thanh toán đơn hàng", Toast.LENGTH_SHORT).show();
                finish();
            });
        }
    }

    private void stopPollingAndTimer() {
        if (pollingHandler != null && pollingRunnable != null) {
            pollingHandler.removeCallbacks(pollingRunnable);
        }
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopPollingAndTransaction();
    }

    private void stopPollingAndTransaction() {
        if (pollingHandler != null && pollingRunnable != null) {
            pollingHandler.removeCallbacks(pollingRunnable);
        }
    }
}
