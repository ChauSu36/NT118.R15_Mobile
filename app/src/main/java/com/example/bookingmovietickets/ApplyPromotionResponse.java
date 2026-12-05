package com.example.bookingmovietickets;

import com.google.gson.annotations.SerializedName;

public class ApplyPromotionResponse {

    @SerializedName("trangThai")
    private String trangThai;

    @SerializedName("duLieu")
    private ApplyPromotionData duLieu;

    @SerializedName("chiTiet")
    private String chiTiet;

    public String getTrangThai() {
        return trangThai;
    }

    public ApplyPromotionData getDuLieu() {
        return duLieu;
    }

    public String getChiTiet() {
        return chiTiet;
    }

    public static class ApplyPromotionData {
        @SerializedName("promotion_id")
        private int promotionId;

        @SerializedName("code")
        private String code;

        @SerializedName("title")
        private String title;

        @SerializedName("discount_type")
        private String discountType;

        @SerializedName("discount_value")
        private double discountValue;

        @SerializedName("order_total")
        private double orderTotal;

        @SerializedName("discount_amount")
        private double discountAmount;

        @SerializedName("final_total")
        private double finalTotal;

        public int getPromotionId() {
            return promotionId;
        }

        public String getCode() {
            return code;
        }

        public String getTitle() {
            return title;
        }

        public String getDiscountType() {
            return discountType;
        }

        public double getDiscountValue() {
            return discountValue;
        }

        public double getOrderTotal() {
            return orderTotal;
        }

        public double getDiscountAmount() {
            return discountAmount;
        }

        public double getFinalTotal() {
            return finalTotal;
        }
    }
}
