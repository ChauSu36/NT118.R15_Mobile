package com.example.bookingmovietickets;

import com.google.gson.annotations.SerializedName;

public class MovieDetailResponse {

    @SerializedName("trangThai")
    private String trangThai;

    @SerializedName("duLieu")
    private Movie duLieu;

    public String getTrangThai() {
        return trangThai;
    }

    public Movie getDuLieu() {
        return duLieu;
    }
}
