package com.example.bookingmovietickets;

import com.google.gson.annotations.SerializedName;

public class Promotion {

    @SerializedName("promotion_id")
    private int promotionId;

    @SerializedName("title")
    private String title;

    @SerializedName("image_url")
    private String imageUrl;

    @SerializedName("description")
    private String description;

    @SerializedName("code")
    private String code;

    @SerializedName("discount_type")
    private String discountType; // "percent" hoặc "fixed"

    @SerializedName("discount_value")
    private double discountValue;

    @SerializedName("min_order_value")
    private double minOrderValue;

    @SerializedName("start_date")
    private String startDate;

    @SerializedName("end_date")
    private String endDate;

    @SerializedName("created_at")
    private String createdAt;

    public int getPromotionId() {
        return promotionId;
    }

    public String getTitle() {
        return title;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public String getDescription() {
        return description;
    }

    public String getCode() {
        return code;
    }

    public String getDiscountType() {
        return discountType;
    }

    public double getDiscountValue() {
        return discountValue;
    }

    public double getMinOrderValue() {
        return minOrderValue;
    }

    public String getStartDate() {
        return startDate;
    }

    public String getEndDate() {
        return endDate;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}
