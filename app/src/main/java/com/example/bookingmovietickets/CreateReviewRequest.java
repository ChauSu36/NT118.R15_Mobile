package com.example.bookingmovietickets;

import com.google.gson.annotations.SerializedName;

public class CreateReviewRequest {

    @SerializedName("movie_id")
    private int movieId;

    @SerializedName("rating")
    private int rating;

    @SerializedName("comment")
    private String comment;

    public CreateReviewRequest(int movieId, int rating, String comment) {
        this.movieId = movieId;
        this.rating = rating;
        this.comment = comment;
    }

    public int getMovieId() {
        return movieId;
    }

    public int getRating() {
        return rating;
    }

    public String getComment() {
        return comment;
    }
}
