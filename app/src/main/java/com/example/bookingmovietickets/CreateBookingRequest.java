package com.example.bookingmovietickets;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class CreateBookingRequest {

    @SerializedName("showtime_id")
    private int showtimeId;

    @SerializedName("seat_ids")
    private List<Integer> seatIds;

    @SerializedName("snacks")
    private List<SnackRequestItem> snacks;

    @SerializedName("promotion_code")
    private String promotionCode;

    public static class SnackRequestItem {
        @SerializedName("snack_id")
        private int snackId;

        @SerializedName("quantity")
        private int quantity;

        public SnackRequestItem(int snackId, int quantity) {
            this.snackId = snackId;
            this.quantity = quantity;
        }

        public int getSnackId() {
            return snackId;
        }

        public int getQuantity() {
            return quantity;
        }
    }

    public CreateBookingRequest(int showtimeId, List<Integer> seatIds, List<SnackRequestItem> snacks, String promotionCode) {
        this.showtimeId = showtimeId;
        this.seatIds = seatIds;
        this.snacks = snacks;
        this.promotionCode = promotionCode;
    }

    public int getShowtimeId() {
        return showtimeId;
    }

    public List<Integer> getSeatIds() {
        return seatIds;
    }

    public List<SnackRequestItem> getSnacks() {
        return snacks;
    }

    public String getPromotionCode() {
        return promotionCode;
    }
}
