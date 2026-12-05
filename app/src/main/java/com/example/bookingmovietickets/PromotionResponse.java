package com.example.bookingmovietickets;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class PromotionResponse {

    @SerializedName("trangThai")
    private String trangThai;

    @SerializedName("soLuong")
    private int soLuong;

    @SerializedName("duLieu")
    private List<Promotion> duLieu;

    @SerializedName("chiTiet")
    private String chiTiet;

    public String getTrangThai() {
        return trangThai;
    }

    public int getSoLuong() {
        return soLuong;
    }

    public List<Promotion> getDuLieu() {
        return duLieu;
    }

    public String getChiTiet() {
        return chiTiet;
    }
}
