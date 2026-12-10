package com.example.bookingmovietickets;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.gson.Gson;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SelectSeatActivity extends AppCompatActivity {

    private ImageView btnBack;
    private RelativeLayout layoutVoucherBar;
    private AppCompatButton btnCombo, btnBookNow;
    private TextView tvMovieTitle, tvHeaderSub, tvCinemaInfo;
    private TextView tvTicketLabel, tvTicketPrice;
    private TextView tvComboPrice, tvDiscountPrice, tvTotalPrice;
    private TextView tvAppliedVoucher, tvVoucherStatus;
    private LinearLayout layoutSeatMatrix;

    private int currentShowtimeId = -1;
    private int basePrice = 50000;
    private String movieTitle = "Đặt vé xem phim";
    private String selectedCinemaName = "CQS Cinema";
    private String selectedShowtime = "18:30";
    private String selectedRoomName = "Phòng 01";

    // Quản lý danh sách ghế đã chọn và danh sách toàn bộ ghế trong phòng
    private final List<SelectedSeatInfo> selectedSeats = new ArrayList<>();
    private final List<SeatItem> allRoomSeats = new ArrayList<>();

    // Danh sách Bắp Nước & Khuyến Mãi từ Backend
    private final List<Snack> snackList = new ArrayList<>();
    private final List<Promotion> promotionList = new ArrayList<>();

    // Các biến giá trị tổng tiền
    private int ticketTotal = 0;
    private int comboTotal = 0;
    private int discountTotal = 0;
    private String selectedVoucherCode = "";
    private String pendingVoucherCode = "";
    private double pendingMinOrderValue = 0;
    private boolean hasShownMinOrderWarning = false;

    private final DecimalFormat formatter = new DecimalFormat("#,###");

    private static class SelectedSeatInfo {
        int seatId;
        String name; // Ví dụ: "A1"
        boolean isSweetbox;
        boolean isVip;
        int price;
        TextView view;

        SelectedSeatInfo(int seatId, String name, boolean isSweetbox, boolean isVip, int price, TextView view) {
            this.seatId = seatId;
            this.name = name;
            this.isSweetbox = isSweetbox;
            this.isVip = isVip;
            this.price = price;
            this.view = view;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_select_seat);

        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        bindViews();
        readIntentData();
        displayIntentData();
        setupEvents();
        recalculateAndRefreshUI();

        pendingVoucherCode = SharedPrefManager.getInstance(this).getPendingVoucherCode();
        SharedPrefManager.getInstance(this).clearPendingVoucherCode();
        if (!pendingVoucherCode.isEmpty()) {
            fetchPromotionDetailsForPending(pendingVoucherCode);
        }

        // Tải sơ đồ ghế thật từ Database MySQL qua API Backend
        if (currentShowtimeId != -1) {
            loadSeatsFromApi(currentShowtimeId);
        } else {
            Toast.makeText(this, "Chưa chọn suất chiếu!", Toast.LENGTH_SHORT).show();
        }
    }

    private void bindViews() {
        btnBack = findViewById(R.id.btn_back);
        layoutVoucherBar = findViewById(R.id.layout_voucher_bar);
        btnCombo = findViewById(R.id.btn_combo);
        btnBookNow = findViewById(R.id.btn_book_now);

        tvMovieTitle = findViewById(R.id.tv_movie_title);
        tvHeaderSub = findViewById(R.id.tv_header_sub);
        tvCinemaInfo = findViewById(R.id.tv_cinema_info);

        tvTicketLabel = findViewById(R.id.tv_ticket_label);
        tvTicketPrice = findViewById(R.id.tv_ticket_price);
        tvComboPrice = findViewById(R.id.tv_combo_price);
        tvDiscountPrice = findViewById(R.id.tv_discount_price);
        tvTotalPrice = findViewById(R.id.tv_total_price);

        tvAppliedVoucher = findViewById(R.id.tv_applied_voucher);
        tvVoucherStatus = findViewById(R.id.tv_voucher_status);

        layoutSeatMatrix = findViewById(R.id.layout_seat_matrix);
    }

    private void readIntentData() {
        Intent intent = getIntent();
        if (intent != null) {
            if (intent.hasExtra("EXTRA_SHOWTIME_ID")) {
                currentShowtimeId = intent.getIntExtra("EXTRA_SHOWTIME_ID", -1);
            }
            String title = intent.getStringExtra("EXTRA_MOVIE_TITLE");
            if (title != null) movieTitle = title;

            String cinemaName = intent.getStringExtra("EXTRA_CINEMA_NAME");
            if (cinemaName != null) selectedCinemaName = cinemaName;

            String roomName = intent.getStringExtra("EXTRA_ROOM_NAME");
            if (roomName != null) selectedRoomName = roomName;

            String showtime = intent.getStringExtra("EXTRA_SHOWTIME");
            if (showtime != null) selectedShowtime = showtime;

            if (intent.hasExtra("EXTRA_PRICE")) {
                basePrice = (int) intent.getDoubleExtra("EXTRA_PRICE", 50000);
            }
        }
    }

    private void displayIntentData() {
        if (tvMovieTitle != null) tvMovieTitle.setText(movieTitle);
        if (tvHeaderSub != null) {
            tvHeaderSub.setText(selectedCinemaName + " • " + selectedShowtime + " • " + selectedRoomName);
        }
        if (tvCinemaInfo != null) {
            tvCinemaInfo.setText(selectedCinemaName + " • " + selectedRoomName + " • " + selectedShowtime);
        }
    }

    /** Gọi API `GET /api/showtimes/:showtimeId/seats` lấy sơ đồ ghế từ MySQL */
    private void loadSeatsFromApi(int showtimeId) {
        ApiClient.getApiService().getSeatsByShowtime(showtimeId).enqueue(new Callback<SeatMapResponse>() {
            @Override
            public void onResponse(Call<SeatMapResponse> call, Response<SeatMapResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().getDuLieu() != null) {
                    List<SeatItem> seats = response.body().getDuLieu().getSeats();
                    if (seats != null && !seats.isEmpty()) {
                        renderDynamicSeatMatrix(seats);
                    } else {
                        Toast.makeText(SelectSeatActivity.this, "Không có dữ liệu ghế cho phòng chiếu này", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(SelectSeatActivity.this, "Không thể tải sơ đồ ghế", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<SeatMapResponse> call, Throwable t) {
                Toast.makeText(SelectSeatActivity.this, "Lỗi kết nối sơ đồ ghế: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    /** Gom nhóm các ghế theo hàng (A, B, C...) và tự động co giãn kích thước ghế theo số cột */
    private void renderDynamicSeatMatrix(List<SeatItem> seats) {
        if (layoutSeatMatrix == null) return;
        layoutSeatMatrix.removeAllViews();
        selectedSeats.clear();

        allRoomSeats.clear();
        if (seats != null) {
            allRoomSeats.addAll(seats);
        }

        Map<String, List<SeatItem>> seatMapByRow = new LinkedHashMap<>();
        int maxCols = 0;

        for (SeatItem seat : seats) {
            String seatName = seat.getSeatName();
            if (seatName != null && !seatName.isEmpty()) {
                String rowLetter = seatName.replaceAll("[0-9]", "").trim();
                if (!seatMapByRow.containsKey(rowLetter)) {
                    seatMapByRow.put(rowLetter, new ArrayList<>());
                }
                seatMapByRow.get(rowLetter).add(seat);

                if (seatMapByRow.get(rowLetter).size() > maxCols) {
                    maxCols = seatMapByRow.get(rowLetter).size();
                }
            }
        }

        int density = (int) getResources().getDisplayMetrics().density;
        int screenWidthPx = getResources().getDisplayMetrics().widthPixels;
        int headerWidthPx = 28 * density;
        int availableWidthPx = screenWidthPx - (68 * density);

        int seatWidth;
        int seatHeight = 32 * density;
        int seatMargin;
        float textSize;

        if (maxCols > 8) {
            seatMargin = 2 * density;
            int calculatedWidth = (availableWidthPx - (maxCols * seatMargin)) / maxCols;
            seatWidth = Math.max(calculatedWidth, 26 * density);
            textSize = 9f;
        } else {
            seatWidth = 32 * density;
            seatMargin = 4 * density;
            textSize = 10f;
        }

        for (Map.Entry<String, List<SeatItem>> entry : seatMapByRow.entrySet()) {
            String rowLetter = entry.getKey();
            List<SeatItem> rowSeats = entry.getValue();

            LinearLayout rowLayout = new LinearLayout(this);
            rowLayout.setOrientation(LinearLayout.HORIZONTAL);
            rowLayout.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            rowParams.bottomMargin = 8 * density;
            rowLayout.setLayoutParams(rowParams);

            TextView tvRowHeader = new TextView(this);
            tvRowHeader.setText(rowLetter);
            tvRowHeader.setTextColor(Color.BLACK);
            tvRowHeader.setTextSize(14);
            tvRowHeader.setTypeface(null, android.graphics.Typeface.BOLD);
            tvRowHeader.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams headerParams = new LinearLayout.LayoutParams(headerWidthPx, seatHeight);
            headerParams.rightMargin = 8 * density;
            tvRowHeader.setLayoutParams(headerParams);
            rowLayout.addView(tvRowHeader);

            for (SeatItem seat : rowSeats) {
                TextView tvSeat = new TextView(this);
                tvSeat.setGravity(Gravity.CENTER);
                tvSeat.setTextSize(textSize);

                LinearLayout.LayoutParams seatParams = new LinearLayout.LayoutParams(seatWidth, seatHeight);
                seatParams.rightMargin = seatMargin;
                tvSeat.setLayoutParams(seatParams);

                boolean isBooked = seat.isBooked();
                String seatType = seat.getType() != null ? seat.getType().toLowerCase() : "normal";
                boolean isSweetbox = "sweetbox".equalsIgnoreCase(seatType);
                boolean isVip = "vip".equalsIgnoreCase(seatType);

                int seatPrice = isSweetbox ? basePrice + 15000 : (isVip ? basePrice + 10000 : basePrice);

                String displayText = isSweetbox ? "💖" + seat.getSeatName() : seat.getSeatName();
                tvSeat.setText(displayText);

                if (isBooked) {
                    GradientDrawable bgSold = new GradientDrawable();
                    bgSold.setColor(Color.parseColor("#E0E0E0"));
                    bgSold.setCornerRadius(6 * density);
                    tvSeat.setBackground(bgSold);
                    tvSeat.setTextColor(Color.parseColor("#999999"));
                } else if (isSweetbox) {
                    GradientDrawable bgSweetbox = new GradientDrawable();
                    bgSweetbox.setColor(Color.parseColor("#D32F2F"));
                    bgSweetbox.setCornerRadius(6 * density);
                    tvSeat.setBackground(bgSweetbox);
                    tvSeat.setTextColor(Color.WHITE);
                } else if (isVip) {
                    GradientDrawable bgVip = new GradientDrawable();
                    bgVip.setColor(Color.parseColor("#FF9800"));
                    bgVip.setCornerRadius(6 * density);
                    tvSeat.setBackground(bgVip);
                    tvSeat.setTextColor(Color.WHITE);
                } else {
                    GradientDrawable bgNormal = new GradientDrawable();
                    bgNormal.setColor(Color.WHITE);
                    bgNormal.setCornerRadius(6 * density);
                    bgNormal.setStroke(1 * density, Color.parseColor("#CCCCCC"));
                    tvSeat.setBackground(bgNormal);
                    tvSeat.setTextColor(Color.BLACK);
                }

                tvSeat.setOnClickListener(v -> {
                    if (isBooked) {
                        Toast.makeText(SelectSeatActivity.this, "Ghế " + seat.getSeatName() + " đã có người đặt!", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    SelectedSeatInfo existing = null;
                    for (SelectedSeatInfo info : selectedSeats) {
                        if (info.seatId == seat.getSeatId()) {
                            existing = info;
                            break;
                        }
                    }

                    if (existing != null) {
                        selectedSeats.remove(existing);
                        if (isSweetbox) {
                            GradientDrawable bgSweetbox = new GradientDrawable();
                            bgSweetbox.setColor(Color.parseColor("#D32F2F"));
                            bgSweetbox.setCornerRadius(6 * density);
                            tvSeat.setBackground(bgSweetbox);
                            tvSeat.setTextColor(Color.WHITE);
                        } else if (isVip) {
                            GradientDrawable bgVip = new GradientDrawable();
                            bgVip.setColor(Color.parseColor("#FF9800"));
                            bgVip.setCornerRadius(6 * density);
                            tvSeat.setBackground(bgVip);
                            tvSeat.setTextColor(Color.WHITE);
                        } else {
                            GradientDrawable bgNormal = new GradientDrawable();
                            bgNormal.setColor(Color.WHITE);
                            bgNormal.setCornerRadius(6 * density);
                            bgNormal.setStroke(1 * density, Color.parseColor("#CCCCCC"));
                            tvSeat.setBackground(bgNormal);
                            tvSeat.setTextColor(Color.BLACK);
                        }
                    } else {
                        selectedSeats.add(new SelectedSeatInfo(seat.getSeatId(), seat.getSeatName(), isSweetbox, isVip, seatPrice, tvSeat));
                        GradientDrawable bgSelected = new GradientDrawable();
                        bgSelected.setColor(Color.parseColor("#4CAF50"));
                        bgSelected.setCornerRadius(6 * density);
                        tvSeat.setBackground(bgSelected);
                        tvSeat.setTextColor(Color.WHITE);
                    }

                    recalculateAndRefreshUI();
                    if (!selectedVoucherCode.isEmpty()) {
                        applyPromotionFromApi(selectedVoucherCode, false);
                    }
                });

                rowLayout.addView(tvSeat);
            }

            layoutSeatMatrix.addView(rowLayout);
        }

        recalculateAndRefreshUI();
    }

    private void setupEvents() {
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> {
                finish();
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
            });
        }

        if (btnCombo != null) {
            btnCombo.setOnClickListener(v -> showComboDialog());
        }

        if (layoutVoucherBar != null) {
            layoutVoucherBar.setOnClickListener(v -> showVoucherDialog());
        }

        if (btnBookNow != null) {
            btnBookNow.setOnClickListener(v -> {
                if (selectedSeats.isEmpty()) {
                    Toast.makeText(this, "Vui lòng chọn ít nhất 1 ghế!", Toast.LENGTH_SHORT).show();
                    return;
                }

                // 1. Kiểm tra 3 quy tắc chống ghế lẻ (Anti-Orphan Single-Seat Rules)
                String orphanError = validateSingleOrphanSeats();
                if (orphanError != null) {
                    Toast.makeText(this, orphanError, Toast.LENGTH_LONG).show();
                    return; // Chặn lại không cho thanh toán!
                }

                // 2. Kiểm tra Đăng nhập & JWT Token
                String jwtToken = SharedPrefManager.getInstance(this).getJwtToken();
                if (jwtToken == null || jwtToken.isEmpty()) {
                    Toast.makeText(this, "Vui lòng đăng nhập để tiến hành đặt vé!", Toast.LENGTH_SHORT).show();
                    Intent loginIntent = new Intent(SelectSeatActivity.this, MainActivity.class);
                    startActivity(loginIntent);
                    return;
                }

                // 3. Đóng gói danh sách ghế chọn
                List<Integer> seatIdsList = new ArrayList<>();
                for (SelectedSeatInfo seat : selectedSeats) {
                    seatIdsList.add(seat.seatId);
                }

                // 4. Đóng gói danh sách bắp nước chọn
                List<CreateBookingRequest.SnackRequestItem> snackRequestList = new ArrayList<>();
                for (Snack snack : snackList) {
                    if (snack.getQuantity() > 0) {
                        snackRequestList.add(new CreateBookingRequest.SnackRequestItem(snack.getSnackId(), snack.getQuantity()));
                    }
                }

                String promoCode = selectedVoucherCode.isEmpty() ? null : selectedVoucherCode;
                CreateBookingRequest request = new CreateBookingRequest(currentShowtimeId, seatIdsList, snackRequestList, promoCode);

                // 5. Gọi API `POST /api/bookings` tạo đơn khóa ghế & lấy mã VietQR từ Backend PayOS
                ApiClient.getApiService().createBooking("Bearer " + jwtToken, request).enqueue(new Callback<CreateBookingResponse>() {
                    @Override
                    public void onResponse(Call<CreateBookingResponse> call, Response<CreateBookingResponse> response) {
                        if (response.isSuccessful() && response.body() != null && response.body().getDuLieu() != null) {
                            CreateBookingResponse.BookingData data = response.body().getDuLieu();

                            Intent intent = new Intent(SelectSeatActivity.this, PaymentActivity.class);
                            intent.putExtra("EXTRA_BOOKING_ID", data.getBookingId());
                            intent.putExtra("EXTRA_ORDER_CODE", data.getOrderCode());
                            intent.putExtra("EXTRA_MOVIE_TITLE", data.getMovieTitle());
                            intent.putExtra("EXTRA_CINEMA_NAME", data.getCinemaName());
                            intent.putExtra("EXTRA_ROOM_NAME", data.getRoomName());
                            intent.putExtra("EXTRA_START_TIME", data.getStartTime());
                            intent.putExtra("EXTRA_QR_CODE", data.getQrCode());
                            intent.putExtra("EXTRA_CHECKOUT_URL", data.getCheckoutUrl());
                            intent.putExtra("EXTRA_TOTAL_PRICE", (int) data.getTotalPrice());
                            startActivity(intent);
                            overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
                        } else {
                            try (ResponseBody errorBody = response.errorBody()) {
                                if (errorBody != null) {
                                    String errJson = errorBody.string();
                                    CreateBookingResponse errRes = new Gson().fromJson(errJson, CreateBookingResponse.class);
                                    if (errRes != null && errRes.getChiTiet() != null) {
                                        Toast.makeText(SelectSeatActivity.this, errRes.getChiTiet(), Toast.LENGTH_LONG).show();
                                        if (response.code() == 409) {
                                            loadSeatsFromApi(currentShowtimeId);
                                        }
                                        return;
                                    }
                                }
                            } catch (Exception ignored) {}

                            Toast.makeText(SelectSeatActivity.this, "Không thể tạo đơn đặt vé!", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<CreateBookingResponse> call, Throwable t) {
                        Toast.makeText(SelectSeatActivity.this, "Lỗi kết nối đặt vé: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
            });
        }
    }

    /** Kiểm tra 3 Quy Tắc Chống Ghế Lẻ (Anti-Orphan Single-Seat Rules) trên từng hàng ghế */
    private String validateSingleOrphanSeats() {
        if (selectedSeats.isEmpty() || allRoomSeats == null || allRoomSeats.isEmpty()) {
            return null;
        }

        // 1. Gom nhóm tất cả ghế trong phòng theo Hàng (A, B, C, D, E...)
        Map<String, List<SeatItem>> seatMapByRow = new LinkedHashMap<>();
        for (SeatItem seat : allRoomSeats) {
            String seatName = seat.getSeatName();
            if (seatName != null && !seatName.isEmpty()) {
                String rowLetter = seatName.replaceAll("[0-9]", "").trim();
                if (!seatMapByRow.containsKey(rowLetter)) {
                    seatMapByRow.put(rowLetter, new ArrayList<>());
                }
                seatMapByRow.get(rowLetter).add(seat);
            }
        }

        Set<Integer> selectedSeatIds = new HashSet<>();
        for (SelectedSeatInfo info : selectedSeats) {
            selectedSeatIds.add(info.seatId);
        }

        // 2. Duyệt qua từng hàng ghế để kiểm tra 3 quy tắc
        for (Map.Entry<String, List<SeatItem>> entry : seatMapByRow.entrySet()) {
            List<SeatItem> rowSeats = entry.getValue();

            Collections.sort(rowSeats, (s1, s2) -> {
                int num1 = extractSeatNumber(s1.getSeatName());
                int num2 = extractSeatNumber(s2.getSeatName());
                return Integer.compare(num1, num2);
            });

            int size = rowSeats.size();
            if (size == 0) continue;

            int[] status = new int[size];
            for (int i = 0; i < size; i++) {
                SeatItem s = rowSeats.get(i);
                if (s.isBooked()) {
                    status[i] = 1; // BOOKED
                } else if (selectedSeatIds.contains(s.getSeatId())) {
                    status[i] = 2; // SELECTED
                } else {
                    status[i] = 0; // EMPTY
                }
            }

            // --- QUY TẮC 1: Không để trống 1 ghế ở giữa 2 ghế đang chọn ---
            for (int i = 1; i < size - 1; i++) {
                if (status[i] == 0 && status[i - 1] == 2 && status[i + 1] == 2) {
                    return "Không thể đặt vé! Ghế " + rowSeats.get(i).getSeatName() + " bị kẹp lẻ giữa 2 ghế bạn chọn. Vui lòng chọn ghế liền kề!";
                }
            }

            // --- QUY TẮC 2: Không để trống 1 ghế sát lối đi / mép tường ---
            if (size >= 2 && status[0] == 0 && status[1] == 2) {
                return "Không thể đặt vé! Ghế sát lối đi " + rowSeats.get(0).getSeatName() + " bị bỏ trống 1 ghế lẻ. Vui lòng chọn luôn ghế sát mép!";
            }
            if (size >= 2 && status[size - 1] == 0 && status[size - 2] == 2) {
                return "Không thể đặt vé! Ghế sát lối đi " + rowSeats.get(size - 1).getSeatName() + " bị bỏ trống 1 ghế lẻ. Vui lòng chọn luôn ghế sát mép!";
            }

            // --- QUY TẮC 3: Không để trống 1 ghế kẹp giữa ghế đã bán (BOOKED) và ghế đang chọn ---
            for (int i = 1; i < size - 1; i++) {
                if (status[i] == 0) {
                    if (status[i - 1] == 1 && status[i + 1] == 2) {
                        return "Không thể đặt vé! Ghế " + rowSeats.get(i).getSeatName() + " bị kẹp lẻ giữa ghế đã bán và ghế bạn chọn. Vui lòng chọn liền kề ghế đã bán!";
                    }
                    if (status[i - 1] == 2 && status[i + 1] == 1) {
                        return "Không thể đặt vé! Ghế " + rowSeats.get(i).getSeatName() + " bị kẹp lẻ giữa ghế bạn chọn và ghế đã bán. Vui lòng chọn liền kề ghế đã bán!";
                    }
                }
            }
        }

        return null;
    }

    private int extractSeatNumber(String seatName) {
        if (seatName == null) return 0;
        String digits = seatName.replaceAll("[^0-9]", "");
        try {
            return Integer.parseInt(digits);
        } catch (Exception e) {
            return 0;
        }
    }

    /** Mở BottomSheet Chọn Combo Bắp Nước Tải Động Từ API (`GET /api/snacks`) */
    private void showComboDialog() {
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_select_combo, null);
        bottomSheetDialog.setContentView(dialogView);

        RecyclerView rvSnacks = dialogView.findViewById(R.id.rv_snacks_dialog);
        View btnClose = dialogView.findViewById(R.id.btn_close_combo_dialog);
        View btnConfirm = dialogView.findViewById(R.id.btn_confirm_combo);

        if (rvSnacks != null) {
            rvSnacks.setLayoutManager(new LinearLayoutManager(this));
        }

        ApiClient.getApiService().getSnacks().enqueue(new Callback<SnackResponse>() {
            @Override
            public void onResponse(Call<SnackResponse> call, Response<SnackResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().getDuLieu() != null) {
                    List<Snack> apiSnacks = response.body().getDuLieu();
                    if (snackList.isEmpty()) {
                        snackList.addAll(apiSnacks);
                    }
                    if (rvSnacks != null) {
                        SnackAdapter adapter = new SnackAdapter(SelectSeatActivity.this, snackList, () -> {
                            calculateComboTotalFromList();
                        });
                        rvSnacks.setAdapter(adapter);
                    }
                } else {
                    Toast.makeText(SelectSeatActivity.this, "Không thể tải danh sách bắp nước", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<SnackResponse> call, Throwable t) {
                Toast.makeText(SelectSeatActivity.this, "Lỗi kết nối bắp nước: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });

        if (btnConfirm != null) {
            btnConfirm.setOnClickListener(v -> {
                calculateComboTotalFromList();
                recalculateAndRefreshUI();
                if (!selectedVoucherCode.isEmpty()) {
                    applyPromotionFromApi(selectedVoucherCode);
                }
                bottomSheetDialog.dismiss();
            });
        }

        if (btnClose != null) {
            btnClose.setOnClickListener(v -> bottomSheetDialog.dismiss());
        }

        bottomSheetDialog.show();
    }

    private void calculateComboTotalFromList() {
        comboTotal = 0;
        for (Snack snack : snackList) {
            if (snack.getQuantity() > 0) {
                comboTotal += (snack.getPrice() * snack.getQuantity());
            }
        }
    }

    /** Mở BottomSheet Chọn Khuyến Mãi / Voucher Tải Động Từ API (`GET /api/promotions`) */
    private void showVoucherDialog() {
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_select_voucher, null);
        bottomSheetDialog.setContentView(dialogView);

        RecyclerView rvPromotions = dialogView.findViewById(R.id.rv_promotions_dialog);
        View btnClose = dialogView.findViewById(R.id.btn_close_voucher_dialog);
        EditText etCodeInput = dialogView.findViewById(R.id.et_voucher_code_input);
        View btnApplyInput = dialogView.findViewById(R.id.btn_apply_code_input);

        if (rvPromotions != null) {
            rvPromotions.setLayoutManager(new LinearLayoutManager(this));
        }

        ApiClient.getApiService().getPromotions().enqueue(new Callback<PromotionResponse>() {
            @Override
            public void onResponse(Call<PromotionResponse> call, Response<PromotionResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().getDuLieu() != null) {
                    List<Promotion> apiPromos = response.body().getDuLieu();
                    promotionList.clear();
                    promotionList.addAll(apiPromos);

                    if (rvPromotions != null) {
                        PromotionAdapter adapter = new PromotionAdapter(SelectSeatActivity.this, promotionList, selectedVoucherCode, promo -> {
                            if (selectedVoucherCode.equalsIgnoreCase(promo.getCode())) {
                                selectedVoucherCode = "";
                                discountTotal = 0;
                                recalculateAndRefreshUI();
                                Toast.makeText(SelectSeatActivity.this, "Đã hủy áp dụng mã giảm giá!", Toast.LENGTH_SHORT).show();
                            } else {
                                applyPromotionFromApi(promo.getCode(), true);
                            }
                            bottomSheetDialog.dismiss();
                        });
                        rvPromotions.setAdapter(adapter);
                    }
                }
            }

            @Override
            public void onFailure(Call<PromotionResponse> call, Throwable t) {
                Toast.makeText(SelectSeatActivity.this, "Không thể tải mã giảm giá", Toast.LENGTH_SHORT).show();
            }
        });

        if (btnApplyInput != null && etCodeInput != null) {
            btnApplyInput.setOnClickListener(v -> {
                String inputCode = etCodeInput.getText().toString().trim();
                if (inputCode.isEmpty()) {
                    Toast.makeText(SelectSeatActivity.this, "Vui lòng nhập mã giảm giá!", Toast.LENGTH_SHORT).show();
                    return;
                }
                applyPromotionFromApi(inputCode, true);
                bottomSheetDialog.dismiss();
            });
        }

        if (btnClose != null) {
            btnClose.setOnClickListener(v -> bottomSheetDialog.dismiss());
        }

        bottomSheetDialog.show();
    }

    private void fetchPromotionDetailsForPending(String code) {
        ApiClient.getApiService().getPromotions().enqueue(new Callback<PromotionResponse>() {
            @Override
            public void onResponse(Call<PromotionResponse> call, Response<PromotionResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().getDuLieu() != null) {
                    for (Promotion p : response.body().getDuLieu()) {
                        if (p.getCode() != null && p.getCode().equalsIgnoreCase(code)) {
                            pendingMinOrderValue = p.getMinOrderValue();
                            break;
                        }
                    }
                    recalculateAndRefreshUI();
                }
            }

            @Override
            public void onFailure(Call<PromotionResponse> call, Throwable t) {
                // Ignore
            }
        });
    }

    private void applyPromotionFromApi(String code) {
        applyPromotionFromApi(code, false);
    }

    /** Gọi API Tạm Tính Tiền & Giảm Giá (`POST /api/promotions/apply`) */
    private void applyPromotionFromApi(String code, boolean showToast) {
        if (code == null || code.trim().isEmpty()) return;

        double orderTotal = ticketTotal + comboTotal;
        if (orderTotal <= 0) {
            if (showToast) {
                Toast.makeText(this, "Vui lòng chọn ghế hoặc bắp nước trước khi áp mã!", Toast.LENGTH_SHORT).show();
            }
            return;
        }

        ApplyPromotionRequest request = new ApplyPromotionRequest(code.trim(), orderTotal);

        ApiClient.getApiService().applyPromotion(request).enqueue(new Callback<ApplyPromotionResponse>() {
            @Override
            public void onResponse(Call<ApplyPromotionResponse> call, Response<ApplyPromotionResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().getDuLieu() != null) {
                    ApplyPromotionResponse.ApplyPromotionData resData = response.body().getDuLieu();
                    discountTotal = (int) resData.getDiscountAmount();
                    selectedVoucherCode = resData.getCode();
                    recalculateAndRefreshUI();

                    if (showToast) {
                        Toast.makeText(SelectSeatActivity.this, "Áp dụng mã " + selectedVoucherCode + " thành công!", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    try (ResponseBody errorBody = response.errorBody()) {
                        if (errorBody != null) {
                            String errJson = errorBody.string();
                            ApplyPromotionResponse errRes = new Gson().fromJson(errJson, ApplyPromotionResponse.class);
                            if (errRes != null && errRes.getChiTiet() != null) {
                                if (showToast) {
                                    Toast.makeText(SelectSeatActivity.this, errRes.getChiTiet(), Toast.LENGTH_LONG).show();
                                }
                                discountTotal = 0;
                                selectedVoucherCode = "";
                                recalculateAndRefreshUI();
                                return;
                            }
                        }
                    } catch (Exception ignored) {}

                    if (showToast) {
                        Toast.makeText(SelectSeatActivity.this, "Mã khuyến mãi không hợp lệ!", Toast.LENGTH_SHORT).show();
                    }
                    discountTotal = 0;
                    selectedVoucherCode = "";
                    recalculateAndRefreshUI();
                }
            }

            @Override
            public void onFailure(Call<ApplyPromotionResponse> call, Throwable t) {
                if (showToast) {
                    Toast.makeText(SelectSeatActivity.this, "Lỗi kết nối khuyến mãi: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    /** Cập nhật tính toán tiền vé, combo, giảm giá và hiển thị lại toàn bộ UI */
    private void recalculateAndRefreshUI() {
        ticketTotal = 0;
        StringBuilder seatNamesSb = new StringBuilder();
        int sweetboxCount = 0;
        int vipCount = 0;

        for (int i = 0; i < selectedSeats.size(); i++) {
            SelectedSeatInfo seat = selectedSeats.get(i);
            ticketTotal += seat.price;

            if (seat.isSweetbox) sweetboxCount++;
            else if (seat.isVip) vipCount++;

            if (seatNamesSb.length() > 0) seatNamesSb.append(", ");
            seatNamesSb.append(seat.name);
        }

        int orderTotal = ticketTotal + comboTotal;
        if (!pendingVoucherCode.isEmpty() && selectedVoucherCode.isEmpty() && orderTotal > 0) {
            if (orderTotal >= pendingMinOrderValue) {
                hasShownMinOrderWarning = false;
                String codeToApply = pendingVoucherCode;
                pendingVoucherCode = "";
                applyPromotionFromApi(codeToApply);
                return;
            } else {
                if (!hasShownMinOrderWarning) {
                    hasShownMinOrderWarning = true;
                    Toast.makeText(this, "Mã " + pendingVoucherCode + " yêu cầu đơn hàng tối thiểu " + formatter.format(pendingMinOrderValue) + " đ.", Toast.LENGTH_LONG).show();
                }
            }
        }

        if (tvTicketLabel != null) {
            if (selectedSeats.isEmpty()) {
                tvTicketLabel.setText("Tiền vé (0 ghế đã chọn):");
            } else {
                String typeStr = (sweetboxCount > 0) ? "Ghế Đôi Sweetbox " : ((vipCount > 0) ? "Ghế VIP " : "Ghế ");
                tvTicketLabel.setText("Tiền vé (" + selectedSeats.size() + "x " + typeStr + seatNamesSb + "):");
            }
        }
        if (tvTicketPrice != null) {
            tvTicketPrice.setText(formatter.format(ticketTotal) + " đ");
        }

        if (tvComboPrice != null) {
            if (comboTotal > 0) {
                tvComboPrice.setText("+ " + formatter.format(comboTotal) + " đ");
            } else {
                tvComboPrice.setText("0 đ");
            }
        }
        if (btnCombo != null) {
            if (comboTotal > 0) {
                btnCombo.setText("COMBO (+" + (comboTotal / 1000) + "k)");
            } else {
                btnCombo.setText("CHỌN COMBO");
            }
        }

        if (discountTotal > 0 && !selectedVoucherCode.isEmpty()) {
            if (tvAppliedVoucher != null) tvAppliedVoucher.setText("Đã áp dụng mã " + selectedVoucherCode);
            if (tvVoucherStatus != null) tvVoucherStatus.setText("Giảm -" + formatter.format(discountTotal) + " đ");
            if (tvDiscountPrice != null) tvDiscountPrice.setText("- " + formatter.format(discountTotal) + " đ");
        } else if (!pendingVoucherCode.isEmpty()) {
            if (tvAppliedVoucher != null) tvAppliedVoucher.setText("Mã " + pendingVoucherCode + " (Tối thiểu " + formatter.format(pendingMinOrderValue) + " đ)");
            if (tvVoucherStatus != null) tvVoucherStatus.setText("0 đ");
            if (tvDiscountPrice != null) tvDiscountPrice.setText("0 đ");
        } else {
            if (tvAppliedVoucher != null) tvAppliedVoucher.setText("Chưa áp dụng mã giảm giá");
            if (tvVoucherStatus != null) tvVoucherStatus.setText("0 đ");
            if (tvDiscountPrice != null) tvDiscountPrice.setText("0 đ");
        }

        int finalTotal = ticketTotal + comboTotal - discountTotal;
        if (finalTotal < 0) finalTotal = 0;

        String formattedTotal = formatter.format(finalTotal) + " đ";
        if (tvTotalPrice != null) {
            tvTotalPrice.setText(formattedTotal);
        }
        if (btnBookNow != null) {
            if (finalTotal > 0) {
                btnBookNow.setText("ĐẶT VÉ NGAY (" + (finalTotal / 1000) + "K)");
            } else {
                btnBookNow.setText("ĐẶT VÉ NGAY");
            }
        }
    }
}
