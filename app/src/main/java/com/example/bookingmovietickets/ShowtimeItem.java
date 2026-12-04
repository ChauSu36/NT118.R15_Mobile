package com.example.bookingmovietickets;

import com.google.gson.annotations.SerializedName;

public class ShowtimeItem {

    @SerializedName("showtime_id")
    private int showtimeId;

    @SerializedName("movie_id")
    private Integer movieId;

    @SerializedName("movie_title")
    private String movieTitle;

    @SerializedName("cinema_name")
    private String cinemaName;

    @SerializedName("room_id")
    private int roomId;

    @SerializedName("room_name")
    private String roomName;

    @SerializedName("start_time")
    private String startTime;

    @SerializedName("end_time")
    private String endTime;

    @SerializedName("base_price")
    private double basePrice;

    @SerializedName("member_price")
    private double memberPrice;

    @SerializedName("capacity")
    private int capacity;

    @SerializedName("available_seats")
    private int availableSeats;

    public int getShowtimeId() {
        return showtimeId;
    }

    public Integer getMovieId() {
        return movieId;
    }

    public String getMovieTitle() {
        return movieTitle;
    }

    public String getCinemaName() {
        return cinemaName;
    }

    public int getRoomId() {
        return roomId;
    }

    public String getRoomName() {
        return roomName;
    }

    public String getStartTime() {
        return startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    public double getBasePrice() {
        return basePrice;
    }

    public double getMemberPrice() {
        return memberPrice;
    }

    public int getCapacity() {
        return capacity;
    }

    public int getAvailableSeats() {
        return availableSeats;
    }

    /** Trích xuất giờ hiển thị HH:mm từ chuỗi ISO start_time */
    public String getFormattedTime() {
        if (startTime != null && startTime.contains("T")) {
            try {
                String timePart = startTime.split("T")[1];
                String[] timeParts = timePart.split(":");
                if (timeParts.length >= 2) {
                    return timeParts[0] + ":" + timeParts[1];
                }
            } catch (Exception ignored) {}
        }
        return startTime != null ? startTime : "";
    }
}
