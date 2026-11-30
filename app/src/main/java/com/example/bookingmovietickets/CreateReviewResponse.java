package com.example.bookingmovietickets;

import com.google.gson.annotations.SerializedName;

public class CreateReviewResponse {

    @SerializedName("trangThai")
    private String trangThai;

    @SerializedName("thongBao")
    private String thongBao;

    @SerializedName("chiTiet")
    private String chiTiet;

    @SerializedName("duLieu")
    private Review duLieu;

    public String getTrangThai() {
        return trangThai;
    }

    public String getThongBao() {
        return thongBao;
    }

    public String getChiTiet() {
        return chiTiet;
    }

    public Review getDuLieu() {
        return duLieu;
    }
}
