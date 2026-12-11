package com.example.bookingmovietickets;

import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;
import com.google.zxing.BarcodeFormat;
import com.journeyapps.barcodescanner.BarcodeEncoder;

import java.io.OutputStream;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TicketDetailActivity extends AppCompatActivity {

    private ImageView btnBack, ivDetailPoster, ivDetailQr;
    private TextView tvStatus, tvMovieTitle, tvCinemaName, tvShowtime;
    private TextView tvDate, tvHour, tvHall, tvSeats, tvTotal, tvOrderCode, tvTicketType, tvPaidTime;
    private TextView btnSaveQr, btnDirections;

    private int bookingId = -1;
    private double cinemaLat = 10.7769;
    private double cinemaLng = 106.7009;
    private final DecimalFormat formatter = new DecimalFormat("#,###");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_ticket_detail);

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

        if (bookingId != -1) {
            fetchBookingDetailFromApi(bookingId);
        } else {
            Toast.makeText(this, "Không tìm thấy thông tin vé!", Toast.LENGTH_SHORT).show();
        }
    }

    private void readIntentData() {
        Intent intent = getIntent();
        if (intent != null) {
            bookingId = intent.getIntExtra("EXTRA_BOOKING_ID", -1);
        }
    }

    private void bindViews() {
        btnBack = findViewById(R.id.btn_back);
        ivDetailPoster = findViewById(R.id.iv_detail_poster);
        ivDetailQr = findViewById(R.id.iv_detail_qr);

        tvStatus = findViewById(R.id.tv_detail_status);
        tvMovieTitle = findViewById(R.id.tv_detail_movie_title);
        tvCinemaName = findViewById(R.id.tv_detail_cinema_name);
        tvShowtime = findViewById(R.id.tv_detail_showtime);

        tvDate = findViewById(R.id.tv_detail_date);
        tvHour = findViewById(R.id.tv_detail_hour);
        tvHall = findViewById(R.id.tv_detail_hall);
        tvSeats = findViewById(R.id.tv_detail_seats);
        tvTotal = findViewById(R.id.tv_detail_total);
        tvOrderCode = findViewById(R.id.tv_detail_order_code);
        tvTicketType = findViewById(R.id.tv_detail_ticket_type);
        tvPaidTime = findViewById(R.id.tv_detail_paid_time);

        btnSaveQr = findViewById(R.id.btn_save_qr);
        btnDirections = findViewById(R.id.btn_directions);
    }

    /** Gọi API `GET /api/bookings/:id` lấy chi tiết vé thật từ Database MySQL */
    private void fetchBookingDetailFromApi(int id) {
        String token = SharedPrefManager.getInstance(this).getJwtToken();
        if (token == null || token.isEmpty()) {
            Toast.makeText(this, "Vui lòng đăng nhập lại!", Toast.LENGTH_SHORT).show();
            return;
        }

        ApiClient.getApiService().getBookingById("Bearer " + token, id).enqueue(new Callback<BookingDetailResponse>() {
            @Override
            public void onResponse(Call<BookingDetailResponse> call, Response<BookingDetailResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().getDuLieu() != null) {
                    BookingDetailResponse.BookingDetailData data = response.body().getDuLieu();
                    populateDynamicTicketData(data);
                } else {
                    Toast.makeText(TicketDetailActivity.this, "Không thể tải chi tiết vé", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<BookingDetailResponse> call, Throwable t) {
                Toast.makeText(TicketDetailActivity.this, "Lỗi kết nối chi tiết vé: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void populateDynamicTicketData(BookingDetailResponse.BookingDetailData data) {
        if (tvMovieTitle != null) tvMovieTitle.setText(data.getMovieTitle());
        if (tvCinemaName != null) tvCinemaName.setText("Rạp: " + data.getCinemaName());

        if (data.getLatitude() != 0 && data.getLongitude() != 0) {
            cinemaLat = data.getLatitude();
            cinemaLng = data.getLongitude();
        } else {
            // Tra cứu tọa độ rạp từ API danh sách rạp
            ApiClient.getApiService().getAllCinemas().enqueue(new Callback<CinemaResponse>() {
                @Override
                public void onResponse(Call<CinemaResponse> call, Response<CinemaResponse> response) {
                    if (response.isSuccessful() && response.body() != null && response.body().getDuLieu() != null) {
                        List<Cinema> cinemas = response.body().getDuLieu();
                        String targetCinema = data.getCinemaName() != null ? data.getCinemaName().toLowerCase() : "";
                        for (Cinema c : cinemas) {
                            if (c.getName() != null && targetCinema.contains(c.getName().toLowerCase())) {
                                if (c.getLatitude() != 0 && c.getLongitude() != 0) {
                                    cinemaLat = c.getLatitude();
                                    cinemaLng = c.getLongitude();
                                    break;
                                }
                            }
                        }
                    }
                }

                @Override
                public void onFailure(Call<CinemaResponse> call, Throwable t) {
                    // Ignore
                }
            });
        }

        // Trạng thái vé
        String rawStatus = data.getStatus();
        String statusStr = "SẮP XEM";
        if ("cancelled".equalsIgnoreCase(rawStatus) || "expired".equalsIgnoreCase(rawStatus)) {
            statusStr = "ĐÃ HỦY";
        } else if ("paid".equalsIgnoreCase(rawStatus)) {
            try {
                SimpleDateFormat parser = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault());
                Date showtimeDate = parser.parse(data.getStartTime().substring(0, Math.min(data.getStartTime().length(), 19)));
                if (showtimeDate != null && new Date().after(showtimeDate)) {
                    statusStr = "ĐÃ XEM";
                }
            } catch (Exception ignored) {}
        }
        if (tvStatus != null) {
            tvStatus.setText("● " + statusStr);
            if ("SẮP XEM".equalsIgnoreCase(statusStr)) {
                tvStatus.setBackgroundResource(R.drawable.bg_badge_hot);
                tvStatus.setTextColor(Color.BLACK);
            } else if ("ĐÃ XEM".equalsIgnoreCase(statusStr)) {
                tvStatus.setBackgroundResource(R.drawable.bg_badge_rating);
                tvStatus.setTextColor(Color.WHITE);
            } else {
                tvStatus.setBackgroundResource(R.drawable.bg_button_outline);
                tvStatus.setTextColor(Color.GRAY);
            }
        }

        // Định dạng thời gian chiếu
        String dateStr = "--/--/----";
        String hourStr = "--:--";
        if (data.getStartTime() != null) {
            try {
                SimpleDateFormat parser = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault());
                Date date = parser.parse(data.getStartTime().substring(0, Math.min(data.getStartTime().length(), 19)));
                if (date != null) {
                    SimpleDateFormat fmtDate = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
                    SimpleDateFormat fmtHour = new SimpleDateFormat("HH:mm", Locale.getDefault());
                    dateStr = fmtDate.format(date);
                    hourStr = fmtHour.format(date);
                }
            } catch (Exception e) {
                dateStr = data.getStartTime();
            }
        }

        if (tvShowtime != null) tvShowtime.setText("Suất: " + hourStr + " • " + dateStr);
        if (tvDate != null) tvDate.setText(dateStr);
        if (tvHour != null) tvHour.setText(hourStr);
        if (tvHall != null) tvHall.setText(data.getRoomName() != null ? data.getRoomName() : "Phòng chiếu");

        // Ghế ngồi
        StringBuilder seatsSb = new StringBuilder();
        if (data.getSeats() != null) {
            for (int i = 0; i < data.getSeats().size(); i++) {
                if (i > 0) seatsSb.append(", ");
                seatsSb.append(data.getSeats().get(i).getSeatName());
            }
        }
        if (tvSeats != null) tvSeats.setText(seatsSb.toString());

        if (tvTotal != null) tvTotal.setText(formatter.format(data.getTotalPrice()) + " đ");
        if (tvOrderCode != null) tvOrderCode.setText("#" + data.getBookingId());

        int seatCount = data.getSeats() != null ? data.getSeats().size() : 1;
        if (tvTicketType != null) tvTicketType.setText(seatCount + "x Vé Người Đơn");

        if (tvPaidTime != null) {
            tvPaidTime.setText("Thời gian: " + dateStr + " • " + hourStr);
        }

        // Tải Poster qua Glide
        if (ivDetailPoster != null && data.getPosterUrl() != null && !data.getPosterUrl().isEmpty()) {
            Glide.with(this)
                    .load(data.getPosterUrl())
                    .placeholder(R.color.color_poster_placeholder)
                    .error(R.color.color_poster_placeholder)
                    .centerCrop()
                    .into(ivDetailPoster);
        } else if (ivDetailPoster != null) {
            ivDetailPoster.setImageResource(R.color.color_poster_placeholder);
        }

        // Vẽ mã QR Vé Điện Tử nội bộ CQS Cinema bằng ZXing từ orderCode duy nhất trong Database
        String ticketQrPayload = "CQS_TICKET_#" + (data.getOrderCode() > 0 ? data.getOrderCode() : data.getBookingId());
        if (ivDetailQr != null) {
            try {
                BarcodeEncoder barcodeEncoder = new BarcodeEncoder();
                Bitmap bitmap = barcodeEncoder.encodeBitmap(ticketQrPayload, BarcodeFormat.QR_CODE, 500, 500);
                ivDetailQr.setImageBitmap(bitmap);
            } catch (Exception ignored) {}
        }
    }

    private void saveQrCodeToGallery() {
        if (ivDetailQr == null) {
            Toast.makeText(this, "Không tìm thấy mã QR", Toast.LENGTH_SHORT).show();
            return;
        }

        Bitmap bitmap = null;
        if (ivDetailQr.getDrawable() instanceof BitmapDrawable) {
            bitmap = ((BitmapDrawable) ivDetailQr.getDrawable()).getBitmap();
        }

        if (bitmap == null) {
            ivDetailQr.setDrawingCacheEnabled(true);
            try {
                bitmap = Bitmap.createBitmap(ivDetailQr.getDrawingCache());
            } catch (Exception ignored) {}
            ivDetailQr.setDrawingCacheEnabled(false);
        }

        if (bitmap == null) {
            Toast.makeText(this, "Vui lòng đợi mã QR tải xong để lưu", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            ContentValues values = new ContentValues();
            String fileName = "CQS_Ticket_QR_" + (bookingId != -1 ? bookingId : System.currentTimeMillis()) + ".png";
            values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/CQS_Cinema");
            }

            Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (uri != null) {
                try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                    if (out != null) {
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
                        Toast.makeText(this, "🎉 Đã lưu mã QR vé điện tử vào Thư viện ảnh của máy!", Toast.LENGTH_LONG).show();
                    }
                }
            } else {
                Toast.makeText(this, "Không thể tạo file ảnh trong thư viện", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "Lưu ảnh thất bại: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void setupEvents() {
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> {
                finish();
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
            });
        }

        if (btnSaveQr != null) {
            btnSaveQr.setOnClickListener(v -> saveQrCodeToGallery());
        }

        // Tái sử dụng 100% hàm Dẫn đường từ MapUtils theo yêu cầu toàn cục
        if (btnDirections != null) {
            btnDirections.setOnClickListener(v -> {
                MapUtils.launchGoogleMapsNavigation(this, cinemaLat, cinemaLng);
            });
        }
    }
}
