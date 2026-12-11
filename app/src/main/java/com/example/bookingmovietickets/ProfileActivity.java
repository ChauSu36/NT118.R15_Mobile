package com.example.bookingmovietickets;

import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.bumptech.glide.Glide;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ProfileActivity extends AppCompatActivity {

    private boolean isAdmin = false;

    private TextView tvAvatar, tvName, tvEmail, tvPhone, tvRoleBadge, tvGender, tvDob;
    private ImageView ivAvatarProfile;
    private View layoutAdminSection, labelAdmin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_profile);

        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        bindViews();
        setupEditProfileListeners();
        setupAdminSection();
        setupSettingsRows();
        setupLogout();
        setupBottomNav();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Tự động nạp và cập nhật lại dữ liệu mỗi khi mở/quay lại màn hình Profile
        setupUserInfo();
    }

    private void bindViews() {
        tvAvatar = findViewById(R.id.tv_avatar);
        ivAvatarProfile = findViewById(R.id.iv_avatar_profile);
        tvName = findViewById(R.id.tv_name);
        tvEmail = findViewById(R.id.tv_email);
        tvPhone = findViewById(R.id.tv_phone);
        tvRoleBadge = findViewById(R.id.tv_role_badge);
        layoutAdminSection = findViewById(R.id.layout_admin_section);
        labelAdmin = findViewById(R.id.label_admin);
        tvGender = findViewById(R.id.tv_gender);
        tvDob = findViewById(R.id.tv_dob);
    }

    private void setupUserInfo() {
        // 1. Đọc dữ liệu đã lưu khi đăng nhập từ SharedPrefManager
        SharedPrefManager pref = SharedPrefManager.getInstance(this);
        String fullName = pref.getFullName();
        String email = pref.getEmail();
        String phone = pref.getPhone();
        String gender = pref.getGender();
        String dob = pref.getDob();
        String role = pref.getRole();
        String avatarUrl = pref.getAvatarUrl();

        // 2. Phân quyền Admin
        isAdmin = "admin".equalsIgnoreCase(role);

        // 3. Hiển thị lên giao diện
        if (tvName != null) tvName.setText(fullName);
        if (tvEmail != null) tvEmail.setText(email);
        if (tvPhone != null) tvPhone.setText("SĐT: " + phone);
        if (tvGender != null) tvGender.setText("Giới tính: " + gender);
        if (tvDob != null) tvDob.setText("Ngày sinh: " + dob);

        // Nạp Avatar (ảnh từ Glide nếu có, hoặc chữ cái đầu tên)
        if (avatarUrl != null && !avatarUrl.isEmpty() && ivAvatarProfile != null) {
            ivAvatarProfile.setVisibility(View.VISIBLE);
            if (tvAvatar != null) tvAvatar.setVisibility(View.GONE);

            Glide.with(this)
                    .load(avatarUrl)
                    .placeholder(R.drawable.bg_avatar_circle)
                    .error(R.drawable.bg_avatar_circle)
                    .circleCrop()
                    .into(ivAvatarProfile);
        } else if (tvAvatar != null && fullName != null && !fullName.isEmpty()) {
            tvAvatar.setVisibility(View.VISIBLE);
            if (ivAvatarProfile != null) ivAvatarProfile.setVisibility(View.GONE);
            tvAvatar.setText(String.valueOf(fullName.charAt(0)).toUpperCase());
        }
        // Hiện/ẩn huy hiệu Admin và khu vực Quản trị viên theo quyền hạn
        if (tvRoleBadge != null) {
            tvRoleBadge.setVisibility(isAdmin ? View.VISIBLE : View.GONE);
        }
        int adminVisibility = isAdmin ? View.VISIBLE : View.GONE;
        if (layoutAdminSection != null) layoutAdminSection.setVisibility(adminVisibility);
        if (labelAdmin != null) labelAdmin.setVisibility(adminVisibility);
    }

    private void setupEditProfileListeners() {
        View.OnClickListener openEditListener = v -> openEditProfile();
        View btnEdit = findViewById(R.id.btn_edit_profile);
        if (btnEdit != null) btnEdit.setOnClickListener(openEditListener);
        if (tvAvatar != null) tvAvatar.setOnClickListener(openEditListener);
        if (ivAvatarProfile != null) ivAvatarProfile.setOnClickListener(openEditListener);
    }

    private void openEditProfile() {
        Intent intent = new Intent(ProfileActivity.this, EditProfileActivity.class);
        startActivity(intent);
    }

    private void setupAdminSection() {
        View rowDashboard = findViewById(R.id.row_dashboard);
        if (rowDashboard != null) {
            rowDashboard.setOnClickListener(v -> {
                Intent intent = new Intent(ProfileActivity.this, DashboardActivity.class);
                startActivity(intent);
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
            });
        }

        View rowManageMovies = findViewById(R.id.row_manage_movies);
        if (rowManageMovies != null) {
            rowManageMovies.setOnClickListener(v -> {
                Intent intent = new Intent(ProfileActivity.this, ManageMoviesActivity.class);
                startActivity(intent);
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
            });
        }
    }

    private void setupSettingsRows() {
        View rowTicketHistory = findViewById(R.id.row_ticket_history);
        if (rowTicketHistory != null) {
            rowTicketHistory.setOnClickListener(v -> {
                Intent intent = new Intent(ProfileActivity.this, TicketHistoryActivity.class);
                startActivity(intent);
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
            });
        }

        View rowChangePassword = findViewById(R.id.row_change_password);
        if (rowChangePassword != null) {
            rowChangePassword.setOnClickListener(v -> {
                Intent intent = new Intent(ProfileActivity.this, ChangePasswordActivity.class);
                startActivity(intent);
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
            });
        }

        View rowAbout = findViewById(R.id.row_about);
        if (rowAbout != null) {
            rowAbout.setOnClickListener(v -> {
                Intent intent = new Intent(ProfileActivity.this, AboutTermsActivity.class);
                startActivity(intent);
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
            });
        }

        SwitchCompat switchNotification = findViewById(R.id.switch_notification);
        if (switchNotification != null) {
            boolean isEnabled = SharedPrefManager.getInstance(this).isShowtimeReminderEnabled();
            switchNotification.setChecked(isEnabled);

            switchNotification.setOnCheckedChangeListener((buttonView, isChecked) -> {
                SharedPrefManager.getInstance(this).setShowtimeReminderEnabled(isChecked);
                if (isChecked) {
                    // XẢ VÀ BẮN TỨC THÌ TOÀN BỘ THÔNG BÁO NỢ (Đặt vé + Nhắc lịch 30p + Voucher)
                    flushAndSendAllPendingPushNotifications();

                    Constraints constraints = new Constraints.Builder()
                            .setRequiredNetworkType(NetworkType.CONNECTED)
                            .build();

                    PeriodicWorkRequest reminderWorkRequest = new PeriodicWorkRequest.Builder(
                            ShowtimeReminderWorker.class, 15, TimeUnit.MINUTES)
                            .setConstraints(constraints)
                            .build();

                    WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                            "ShowtimeReminderWork",
                            ExistingPeriodicWorkPolicy.KEEP,
                            reminderWorkRequest
                    );
                    Toast.makeText(this, "Đã BẬT thông báo đẩy nhắc lịch chiếu trên thanh trạng thái", Toast.LENGTH_SHORT).show();
                } else {
                    WorkManager.getInstance(this).cancelUniqueWork("ShowtimeReminderWork");
                    Toast.makeText(this, "Đã TẮT thông báo đẩy nhắc lịch chiếu trên thanh trạng thái", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    /** Xả và bắn tức thì 100% tất cả các thông báo chưa đọc ra thanh trạng thái ngay khoảnh khắc BẬT công tắc */
    private void flushAndSendAllPendingPushNotifications() {
        SharedPrefManager pref = SharedPrefManager.getInstance(this);

        // 1. Bắn ngay các thông báo "Đặt vé thành công" nợ trong hàng chờ
        Set<String> pendingSuccess = pref.getPendingSuccessNotifs();
        if (pendingSuccess != null && !pendingSuccess.isEmpty()) {
            for (String item : pendingSuccess) {
                try {
                    String[] parts = item.split(":::");
                    int bookingId = Integer.parseInt(parts[0]);
                    String movieTitle = parts.length > 1 ? parts[1] : "xem phim";
                    if (!pref.isSuccessPushSent(bookingId)) {
                        pref.markSuccessPushSent(bookingId);
                        String notifKey = SharedPrefManager.NOTIF_KEY_SUCCESS + bookingId;
                        if (pref.getNotificationOccurred(notifKey, 0L) == 0L) {
                            pref.markNotificationOccurred(notifKey, System.currentTimeMillis());
                        }
                        sendSystemPushNotification(bookingId + 7000, "🎉 Đặt vé thành công!", "Bạn đã thanh toán thành công vé xem phim " + movieTitle + "!");
                    }
                } catch (Exception ignored) {}
            }
            pref.clearPendingSuccessNotifs();
        }

        // 2. Kiểm tra & Bắn TỨC THÌ thông báo "Nhắc lịch chiếu 30 phút" (không cần mở trang Thông báo)
        String token = pref.getJwtToken();
        if (token != null && !token.isEmpty()) {
            ApiClient.getApiService().getMyTickets("Bearer " + token).enqueue(new Callback<MyTicketsResponse>() {
                @Override
                public void onResponse(Call<MyTicketsResponse> call, Response<MyTicketsResponse> response) {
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
                                        if (diffMs > 0 && diffMs <= thirtyMinsMs) {
                                            if (!pref.isReminderSent(b.getBookingId())) {
                                                pref.markReminderSent(b.getBookingId());
                                                String notifKey = SharedPrefManager.NOTIF_KEY_REMINDER + b.getBookingId();
                                                if (pref.getNotificationOccurred(notifKey, 0L) == 0L) {
                                                    pref.markNotificationOccurred(notifKey, System.currentTimeMillis());
                                                }
                                                sendSystemPushNotification(b.getBookingId() + 8888, "🎬 Sắp đến giờ chiếu phim!", "Phim \"" + b.getMovieTitle() + "\" tại " + b.getCinemaName() + "\" sắp khởi chiếu trong 30 phút tới!");
                                            }
                                        }
                                    }
                                } catch (Exception ignored) {}
                            }
                        }
                    }
                }

                @Override
                public void onFailure(Call<MyTicketsResponse> call, Throwable t) {}
            });
        }

        // 3. Kiểm tra & Bắn TỨC THÌ thông báo Voucher khuyến mãi (<= 3 ngày)
        ApiClient.getApiService().getPromotions().enqueue(new Callback<PromotionResponse>() {
            @Override
            public void onResponse(Call<PromotionResponse> call, Response<PromotionResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().getDuLieu() != null) {
                    List<Promotion> promos = response.body().getDuLieu();
                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                    Date today = new Date();

                    for (Promotion promo : promos) {
                        try {
                            Date endDate = sdf.parse(promo.getEndDate());
                            long diffMs = endDate != null ? endDate.getTime() - today.getTime() : 0;
                            long daysLeft = TimeUnit.MILLISECONDS.toDays(diffMs);
                            if (daysLeft >= 0 && daysLeft <= 3) {
                                if (!pref.isVoucherSent(promo.getPromotionId())) {
                                    pref.markVoucherSent(promo.getPromotionId());
                                    sendSystemPushNotification(promo.getPromotionId() + 9000, "🔥 Mã " + promo.getCode() + " sắp hết hạn!", "Chỉ còn " + daysLeft + " ngày nữa! Dùng ngay " + promo.getTitle());
                                }
                            }
                        } catch (Exception ignored) {}
                    }
                }
            }

            @Override
            public void onFailure(Call<PromotionResponse> call, Throwable t) {}
        });
    }

    private void sendSystemPushNotification(int notificationId, String title, String message) {
        try {
            Intent intent = new Intent(this, NotificationActivity.class);
            PendingIntent pendingIntent = PendingIntent.getActivity(
                    this, notificationId, intent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

            NotificationCompat.Builder builder = new NotificationCompat.Builder(this, "CQS_VOUCHER_CHANNEL")
                    .setSmallIcon(R.drawable.ic_notification)
                    .setContentTitle(title)
                    .setContentText(message)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setContentIntent(pendingIntent)
                    .setAutoCancel(true);

            NotificationManagerCompat notificationManager = NotificationManagerCompat.from(this);
            notificationManager.notify(notificationId, builder.build());
        } catch (SecurityException ignored) {}
    }

    private void setupLogout() {
        View btnLogout = findViewById(R.id.btn_logout);
        if (btnLogout != null) {
            btnLogout.setOnClickListener(v -> {
                new AlertDialog.Builder(this)
                        .setTitle("Đăng xuất")
                        .setMessage("Bạn có chắc muốn đăng xuất tài khoản?")
                        .setNegativeButton("Hủy", null)
                        .setPositiveButton("Đăng xuất", (dialog, which) -> performLogout())
                        .show();
            });
        }
    }

    private void performLogout() {
        // 1. Xóa sạch dữ liệu đăng nhập trong SharedPrefManager
        SharedPrefManager.getInstance(this).clearSession();

        Toast.makeText(this, "Đã đăng xuất tài khoản!", Toast.LENGTH_SHORT).show();

        // 2. Quay lại MainActivity và xóa sạch luồng Activity cũ
        Intent intent = new Intent(ProfileActivity.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void setupBottomNav() {
        View navHome = findViewById(R.id.nav_home);
        if (navHome != null) navHome.setOnClickListener(v -> openHome());

        View navCinema = findViewById(R.id.nav_cinema);
        if (navCinema != null) {
            navCinema.setOnClickListener(v -> {
                Intent intent = new Intent(ProfileActivity.this, CinemaActivity.class);
                startActivity(intent);
                finish();
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
            });
        }

        View navNotification = findViewById(R.id.nav_notification);
        if (navNotification != null) {
            navNotification.setOnClickListener(v -> {
                Intent intent = new Intent(ProfileActivity.this, NotificationActivity.class);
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
