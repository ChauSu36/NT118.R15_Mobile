package com.example.bookingmovietickets;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class SeatMapData {

    @SerializedName("showtime")
    private ShowtimeItem showtime;

    @SerializedName("total_seats")
    private int totalSeats;

    @SerializedName("available_seats")
    private int availableSeats;

    @SerializedName("seats")
    private List<SeatItem> seats;

    public ShowtimeItem getShowtime() {
        return showtime;
    }

    public int getTotalSeats() {
        return totalSeats;
    }

    public int getAvailableSeats() {
        return availableSeats;
    }

    public List<SeatItem> getSeats() {
        return seats;
    }
}
