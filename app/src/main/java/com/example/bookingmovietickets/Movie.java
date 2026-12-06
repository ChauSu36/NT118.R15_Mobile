package com.example.bookingmovietickets;

import com.google.gson.annotations.SerializedName;

public class Movie {

    @SerializedName("movie_id")
    private int movieId;

    @SerializedName("title")
    private String title;

    @SerializedName("director")
    private String director;

    @SerializedName("actors")
    private String actors;

    @SerializedName("genre")
    private String genre;

    @SerializedName("description")
    private String description;

    @SerializedName("duration_minutes")
    private int durationMinutes;

    @SerializedName("release_date")
    private String releaseDate;

    @SerializedName("poster_url")
    private String posterUrl;

    @SerializedName(value = "trailer_url", alternate = {"trailerUrl", "trailer", "link_trailer"})
    private String trailerUrl;

    @SerializedName("age_rating")
    private String ageRating;

    @SerializedName("status")
    private String status;

    @SerializedName("avg_rating")
    private double avgRating;

    @SerializedName("total_reviews")
    private int totalReviews;

    public Movie() {}

    public Movie(int movieId, String title, String genre, int durationMinutes, String posterUrl, String ageRating, String status) {
        this.movieId = movieId;
        this.title = title;
        this.genre = genre;
        this.durationMinutes = durationMinutes;
        this.posterUrl = posterUrl;
        this.ageRating = ageRating;
        this.status = status;
    }

    public int getMovieId() {
        return movieId;
    }

    public String getTitle() {
        return title;
    }

    public String getDirector() {
        return director;
    }

    public String getActors() {
        return actors;
    }

    public String getGenre() {
        return genre;
    }

    public String getDescription() {
        return description;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public String getReleaseDate() {
        return releaseDate;
    }

    public String getPosterUrl() {
        return posterUrl;
    }

    public String getTrailerUrl() {
        return trailerUrl;
    }

    public String getAgeRating() {
        return ageRating;
    }

    public String getStatus() {
        return status;
    }

    public double getAvgRating() {
        return avgRating;
    }

    public void setAvgRating(double avgRating) {
        this.avgRating = avgRating;
    }

    public int getTotalReviews() {
        return totalReviews;
    }

    public String getGenreAndDuration() {
        return (genre != null ? genre : "") + " • " + durationMinutes + "p";
    }

    public String getRating() {
        if (avgRating > 0) {
            return String.format(java.util.Locale.getDefault(), "%.1f", avgRating);
        }
        return "0.0";
    }
}
