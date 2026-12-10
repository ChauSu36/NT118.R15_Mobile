package com.example.bookingmovietickets;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class CreateBookingResponse {

    @SerializedName("trangThai")
    private String trangThai;

    @SerializedName("chiTiet")
    private String chiTiet;

    @SerializedName("duLieu")
    private BookingData duLieu;

    public static class BookingData {
        @SerializedName("booking_id")
        private int bookingId;

        @SerializedName("order_code")
        private long orderCode;

        @SerializedName("movie_title")
        private String movieTitle;

        @SerializedName("cinema_name")
        private String cinemaName;

        @SerializedName("room_name")
        private String roomName;

        @SerializedName("start_time")
        private String startTime;

        @SerializedName("seats")
        private List<String> seats;

        @SerializedName("original_price")
        private double originalPrice;

        @SerializedName("discount_amount")
        private double discountAmount;

        @SerializedName("total_price")
        private double totalPrice;

        @SerializedName("status")
        private String status;

        @SerializedName("qr_code")
        private String qrCode;

        @SerializedName("checkout_url")
        private String checkoutUrl;

        @SerializedName("expires_in_minutes")
        private int expiresInMinutes;

        public int getBookingId() {
            return bookingId;
        }

        public long getOrderCode() {
            return orderCode;
        }

        public String getMovieTitle() {
            return movieTitle;
        }

        public String getCinemaName() {
            return cinemaName;
        }

        public String getRoomName() {
            return roomName;
        }

        public String getStartTime() {
            return startTime;
        }

        public List<String> getSeats() {
            return seats;
        }

        public double getOriginalPrice() {
            return originalPrice;
        }

        public double getDiscountAmount() {
            return discountAmount;
        }

        public double getTotalPrice() {
            return totalPrice;
        }

        public String getStatus() {
            return status;
        }

        public String getQrCode() {
            return qrCode;
        }

        public String getCheckoutUrl() {
            return checkoutUrl;
        }

        public int getExpiresInMinutes() {
            return expiresInMinutes;
        }
    }

    public String getTrangThai() {
        return trangThai;
    }

    public String getChiTiet() {
        return chiTiet;
    }

    public BookingData getDuLieu() {
        return duLieu;
    }
}
