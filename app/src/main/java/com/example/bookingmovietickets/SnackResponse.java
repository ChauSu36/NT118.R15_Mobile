package com.example.bookingmovietickets;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class SnackResponse {

    @SerializedName("trangThai")
    private String trangThai;

    @SerializedName("soLuong")
    private int soLuong;

    @SerializedName("duLieu")
    private List<Snack> duLieu;

    @SerializedName("chiTiet")
    private String chiTiet;

    public String getTrangThai() {
        return trangThai;
    }

    public int getSoLuong() {
        return soLuong;
    }

    public List<Snack> getDuLieu() {
        return duLieu;
    }

    public String getChiTiet() {
        return chiTiet;
    }
}
