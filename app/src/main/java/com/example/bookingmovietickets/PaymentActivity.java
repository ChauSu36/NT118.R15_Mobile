package com.example.bookingmovietickets;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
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
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.zxing.BarcodeFormat;

import com.journeyapps.barcodescanner.BarcodeEncoder;

import java.text.DecimalFormat;
import java.util.Locale;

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
        displayData();
        setupCancelButton();
        startCountdown();

        // Khởi tạo Polling hỏi thăm trạng thái đơn vé từ Backend mỗi 3 giây
        setupPolling();
    }

    private void readIntentData() {
        Intent intent = getIntent();
        if (intent != null) {
            bookingId = intent.getIntExtra("EXTRA_BOOKING_ID", -1);
            orderCode = intent.getLongExtra("EXTRA_ORDER_CODE", 0);
            totalPrice = intent.getIntExtra("EXTRA_TOTAL_PRICE", 0);
            qrCodePayload = intent.getStringExtra("EXTRA_QR_CODE");
            checkoutUrl = intent.getStringExtra("EXTRA_CHECKOUT_URL");
            String title = intent.getStringExtra("EXTRA_MOVIE_TITLE");
            if (title != null) movieTitle = title;
        }
    }

    private void bindViews() {
        tvCountdown = findViewById(R.id.tv_countdown);
        tvAmount = findViewById(R.id.tv_amount);
        tvStatus = findViewById(R.id.tv_status);
        tvTransferCode = findViewById(R.id.tv_transfer_code);
        ivQrPlaceholder = findViewById(R.id.iv_qr_placeholder);
        btnCancelPayment = findViewById(R.id.btn_cancel_payment);

        View layoutStatus = findViewById(R.id.layout_status);
        if (layoutStatus != null) {
            layoutStatus.setOnClickListener(v -> {
                Toast.makeText(this, "Đang kiểm tra giao dịch với ngân hàng...", Toast.LENGTH_SHORT).show();
                checkBookingStatusFromApi();
            });
        }
    }

    private void displayData() {
        if (tvAmount != null) {
            tvAmount.setText(formatter.format(totalPrice) + " đ");
        }
        if (tvTransferCode != null) {
            tvTransferCode.setText("VE CQS " + (orderCode > 0 ? orderCode : ""));
        }

        // Vẽ chuỗi qr_code từ PayOS thành ảnh QR VietQR bằng thư viện ZXing Embedded
        if (qrCodePayload != null && !qrCodePayload.trim().isEmpty()) {
            renderQrCodeBitmap(qrCodePayload);
        }
    }

    /** Sinh ảnh QR VietQR động từ chuỗi payload bằng thư viện ZXing */
    private void renderQrCodeBitmap(String payload) {
        if (payload == null || payload.trim().isEmpty() || ivQrPlaceholder == null) return;

        try {
            BarcodeEncoder barcodeEncoder = new BarcodeEncoder();
            Bitmap bitmap = barcodeEncoder.encodeBitmap(payload.trim(), BarcodeFormat.QR_CODE, 600, 600);
            ivQrPlaceholder.setImageBitmap(bitmap);
            ivQrPlaceholder.invalidate();
        } catch (Exception e) {
            Log.e("ZXING_QR_ERROR", "Lỗi sinh mã QR VietQR: " + e.getMessage(), e);
        }
    }

    private void setupCancelButton() {
        if (btnCancelPayment != null) {
            btnCancelPayment.setOnClickListener(v -> cancelBookingFromApi());
        }
    }

    /** Gọi API `PUT /api/bookings/:id/cancel` khách chủ động hủy đơn để nhả ghế */
    private void cancelBookingFromApi() {
        String token = SharedPrefManager.getInstance(this).getJwtToken();
        if (token == null || token.isEmpty() || bookingId == -1) {
            finish();
            return;
        }

        ApiClient.getApiService().cancelBooking("Bearer " + token, bookingId).enqueue(new Callback<BookingDetailResponse>() {
            @Override
            public void onResponse(Call<BookingDetailResponse> call, Response<BookingDetailResponse> response) {
                stopPollingAndTimer();
                Toast.makeText(PaymentActivity.this, "Đã hủy đơn đặt vé thành công!", Toast.LENGTH_SHORT).show();
                finish();
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
            }

            @Override
            public void onFailure(Call<BookingDetailResponse> call, Throwable t) {
                stopPollingAndTimer();
                finish();
            }
        });
    }

    private void startCountdown() {
        countDownTimer = new CountDownTimer(COUNTDOWN_MILLIS, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long totalSeconds = millisUntilFinished / 1000;
                long minutes = totalSeconds / 60;
                long seconds = totalSeconds % 60;
                if (tvCountdown != null) {
                    tvCountdown.setText(String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds));
                }
            }

            @Override
            public void onFinish() {
                if (tvCountdown != null) tvCountdown.setText("00:00");
                stopPollingAndTimer();
                Toast.makeText(PaymentActivity.this, "Hết thời gian giữ vé (10 phút). Ghế đã được nhả!", Toast.LENGTH_LONG).show();
                finish();
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
            }
        };
        countDownTimer.start();
    }

    /** Bật Handler Polling mỗi 3 giây gọi API `GET /api/bookings/:id` kiểm tra status */
    private void setupPolling() {
        pollingRunnable = new Runnable() {
            @Override
            public void run() {
                checkBookingStatusFromApi();
            }
        };
        pollingHandler.postDelayed(pollingRunnable, 3000);
    }

    private void checkBookingStatusFromApi() {
        String token = SharedPrefManager.getInstance(this).getJwtToken();
        if (token == null || token.isEmpty() || bookingId == -1) return;

        ApiClient.getApiService().getBookingById("Bearer " + token, bookingId).enqueue(new Callback<BookingDetailResponse>() {
            @Override
            public void onResponse(Call<BookingDetailResponse> call, Response<BookingDetailResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().getDuLieu() != null) {
                    BookingDetailResponse.BookingDetailData detail = response.body().getDuLieu();
                    String status = detail.getStatus();

                    // Tự động bổ sung mã QR nếu lúc đầu chưa nạp kịp
                    if (detail.getQrCode() != null && !detail.getQrCode().isEmpty() && (qrCodePayload == null || qrCodePayload.isEmpty())) {
                        qrCodePayload = detail.getQrCode();
                        renderQrCodeBitmap(qrCodePayload);
                    }

                    if ("paid".equalsIgnoreCase(status)) {
                        // Thanh toán thành công! Dừng Polling & Chuyển sang màn hình thành công
                        stopPollingAndTimer();

                        if (SharedPrefManager.getInstance(PaymentActivity.this).isShowtimeReminderEnabled()) {
                            sendSuccessNotification(detail.getMovieTitle());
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
        if (!SharedPrefManager.getInstance(this).isShowtimeReminderEnabled()) {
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
        stopPollingAndTimer();
    }
}
