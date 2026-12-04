package com.example.bookingmovietickets;

import com.google.gson.annotations.SerializedName;

public class SeatItem {

    @SerializedName("seat_id")
    private int seatId;

    @SerializedName("seat_name")
    private String seatName;

    @SerializedName("type")
    private String type; // "normal" hoặc "sweetbox"

    @SerializedName("is_booked")
    private boolean isBooked;

    public SeatItem() {}

    public SeatItem(int seatId, String seatName, String type, boolean isBooked) {
        this.seatId = seatId;
        this.seatName = seatName;
        this.type = type;
        this.isBooked = isBooked;
    }

    public int getSeatId() {
        return seatId;
    }

    public String getSeatName() {
        return seatName;
    }

    public String getType() {
        return type;
    }

    public boolean isBooked() {
        return isBooked;
    }
}
