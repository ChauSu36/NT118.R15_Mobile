package com.example.bookingmovietickets;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class Cinema {

    @SerializedName("cinema_id")
    private int cinemaId;

    @SerializedName("name")
    private String name;

    @SerializedName("address")
    private String address;

    @SerializedName("hotline")
    private String hotline;

    @SerializedName("latitude")
    private double latitude;

    @SerializedName("longitude")
    private double longitude;

    // Fields phục vụ UI
    private String distance = "1.2 km";
    private float rawDistanceKm = 0f;
    private boolean isNear = false;
    private List<String> showtimes;
    private String selectedShowtime = "";

    public Cinema() {}

    public Cinema(String name, String address, String distance, boolean isNear, List<String> showtimes) {
        this.name = name;
        this.address = address;
        this.distance = distance;
        this.isNear = isNear;
        this.showtimes = showtimes;
    }

    public int getCinemaId() {
        return cinemaId;
    }

    public String getName() {
        return name;
    }

    public String getAddress() {
        return address;
    }

    public String getHotline() {
        return hotline;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public String getDistance() {
        return distance;
    }

    public void setDistance(String distance) {
        this.distance = distance;
    }

    public float getRawDistanceKm() {
        return rawDistanceKm;
    }

    public void setRawDistanceKm(float rawDistanceKm) {
        this.rawDistanceKm = rawDistanceKm;
    }

    public boolean isNear() {
        return isNear;
    }

    public void setNear(boolean near) {
        isNear = near;
    }

    public List<String> getShowtimes() {
        return showtimes;
    }

    public void setShowtimes(List<String> showtimes) {
        this.showtimes = showtimes;
    }

    public String getSelectedShowtime() {
        return selectedShowtime;
    }

    public void setSelectedShowtime(String selectedShowtime) {
        this.selectedShowtime = selectedShowtime;
    }
}
