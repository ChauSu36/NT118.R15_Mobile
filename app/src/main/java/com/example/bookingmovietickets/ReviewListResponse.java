package com.example.bookingmovietickets;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class ReviewListResponse {

    @SerializedName("trangThai")
    private String trangThai;

    @SerializedName("soLuong")
    private int soLuong;

    @SerializedName("duLieu")
    private List<Review> duLieu;

    public String getTrangThai() {
        return trangThai;
    }

    public int getSoLuong() {
        return soLuong;
    }

    public List<Review> getDuLieu() {
        return duLieu;
    }
}
