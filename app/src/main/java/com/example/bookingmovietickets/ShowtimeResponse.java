package com.example.bookingmovietickets;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class ShowtimeResponse {

    @SerializedName("trangThai")
    private String trangThai;

    @SerializedName("soLuongNhom")
    private int soLuongNhom;

    @SerializedName("duLieu")
    private List<ShowtimeGroup> duLieu;

    @SerializedName("chiTiet")
    private String chiTiet;

    public String getTrangThai() {
        return trangThai;
    }

    public int getSoLuongNhom() {
        return soLuongNhom;
    }

    public List<ShowtimeGroup> getDuLieu() {
        return duLieu;
    }

    public String getChiTiet() {
        return chiTiet;
    }
}
