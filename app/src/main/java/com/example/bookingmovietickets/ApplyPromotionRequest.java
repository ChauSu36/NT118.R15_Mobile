package com.example.bookingmovietickets;

import com.google.gson.annotations.SerializedName;

public class ApplyPromotionRequest {

    @SerializedName("code")
    private String code;

    @SerializedName("order_total")
    private double orderTotal;

    public ApplyPromotionRequest(String code, double orderTotal) {
        this.code = code;
        this.orderTotal = orderTotal;
    }

    public String getCode() {
        return code;
    }

    public double getOrderTotal() {
        return orderTotal;
    }
}
