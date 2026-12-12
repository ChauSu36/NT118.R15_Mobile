package com.example.bookingmovietickets;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class BookingDetailResponse {

    @SerializedName("trangThai")
    private String trangThai;

    @SerializedName("chiTiet")
    private String chiTiet;

    @SerializedName("duLieu")
    private BookingDetailData duLieu;

    public static class BookingDetailData {
        @SerializedName("booking_id")
        private int bookingId;

        @SerializedName("user_id")
        private int userId;

        @SerializedName("order_code")
        private long orderCode;

        @SerializedName("movie_title")
        private String movieTitle;

        @SerializedName("poster_url")
        private String posterUrl;

        @SerializedName("cinema_name")
        private String cinemaName;

        @SerializedName("cinema_address")
        private String cinemaAddress;

        @SerializedName("room_name")
        private String roomName;

        @SerializedName("start_time")
        private String startTime;

        @SerializedName("created_at")
        private String createdAt;

        @SerializedName("paid_at")
        private String paidAt;

        @SerializedName("status")
        private String status;

        @SerializedName("qr_code")
        private String qrCode;

        @SerializedName("checkout_url")
        private String checkoutUrl;

        @SerializedName("original_price")
        private double originalPrice;

        @SerializedName("discount_amount")
        private double discountAmount;

        @SerializedName("total_price")
        private double totalPrice;

        @SerializedName("latitude")
        private double latitude;

        @SerializedName("longitude")
        private double longitude;

        @SerializedName("seats")
        private List<BookedSeatDetail> seats;

        @SerializedName("snacks")
        private List<BookedSnackDetail> snacks;

        public static class BookedSeatDetail {
            @SerializedName("seat_id")
            private int seatId;

            @SerializedName("seat_name")
            private String seatName;

            @SerializedName("price_at_booking")
            private double priceAtBooking;

            public int getSeatId() {
                return seatId;
            }

            public String getSeatName() {
                return seatName;
            }

            public double getPriceAtBooking() {
                return priceAtBooking;
            }
        }

        public static class BookedSnackDetail {
            @SerializedName("snack_name")
            private String snackName;

            @SerializedName("quantity")
            private int quantity;

            @SerializedName("price_at_booking")
            private double priceAtBooking;

            public String getSnackName() {
                return snackName;
            }

            public int getQuantity() {
                return quantity;
            }

            public double getPriceAtBooking() {
                return priceAtBooking;
            }
        }

        public int getBookingId() {
            return bookingId;
        }

        public int getUserId() {
            return userId;
        }

        public long getOrderCode() {
            return orderCode;
        }

        public String getMovieTitle() {
            return movieTitle;
        }

        public String getPosterUrl() {
            return posterUrl;
        }

        public String getCinemaName() {
            return cinemaName;
        }

        public String getCinemaAddress() {
            return cinemaAddress;
        }

        public String getRoomName() {
            return roomName;
        }

        public String getStartTime() {
            return startTime;
        }

        public String getCreatedAt() {
            return createdAt;
        }

        public String getPaidAt() {
            return paidAt;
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

        public double getOriginalPrice() {
            return originalPrice;
        }

        public double getDiscountAmount() {
            return discountAmount;
        }

        public double getTotalPrice() {
            return totalPrice;
        }

        public double getLatitude() {
            return latitude;
        }

        public double getLongitude() {
            return longitude;
        }

        public List<BookedSeatDetail> getSeats() {
            return seats;
        }

        public List<BookedSnackDetail> getSnacks() {
            return snacks;
        }
    }

    public String getTrangThai() {
        return trangThai;
    }

    public String getChiTiet() {
        return chiTiet;
    }

    public BookingDetailData getDuLieu() {
        return duLieu;
    }
}
