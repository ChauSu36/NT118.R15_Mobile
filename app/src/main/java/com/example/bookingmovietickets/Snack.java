package com.example.bookingmovietickets;

import com.google.gson.annotations.SerializedName;

public class Snack {

    @SerializedName("snack_id")
    private int snackId;

    @SerializedName("name")
    private String name;

    @SerializedName("description")
    private String description;

    @SerializedName("price")
    private double price;

    @SerializedName("image_url")
    private String imageUrl;

    private int quantity = 0; // Biến quản lý số lượng chọn trên UI

    public Snack() {}

    public int getSnackId() {
        return snackId;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public double getPrice() {
        return price;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }
}
