package com.example.bookingmovietickets;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class MyTicketsResponse {

    @SerializedName("trangThai")
    private String trangThai;

    @SerializedName("soLuong")
    private int soLuong;

    @SerializedName("chiTiet")
    private String chiTiet;

    @SerializedName("duLieu")
    private List<BookingDetailResponse.BookingDetailData> duLieu;

    public String getTrangThai() {
        return trangThai;
    }

    public int getSoLuong() {
        return soLuong;
    }

    public String getChiTiet() {
        return chiTiet;
    }

    public List<BookingDetailResponse.BookingDetailData> getDuLieu() {
        return duLieu;
    }
}
