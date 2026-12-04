package com.example.bookingmovietickets;

import com.google.gson.annotations.SerializedName;

public class SeatMapResponse {

    @SerializedName("trangThai")
    private String trangThai;

    @SerializedName("duLieu")
    private SeatMapData duLieu;

    @SerializedName("chiTiet")
    private String chiTiet;

    public String getTrangThai() {
        return trangThai;
    }

    public SeatMapData getDuLieu() {
        return duLieu;
    }

    public String getChiTiet() {
        return chiTiet;
    }
}
