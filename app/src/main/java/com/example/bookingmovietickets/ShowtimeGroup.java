package com.example.bookingmovietickets;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class ShowtimeGroup {

    // Dùng khi gom nhóm theo Rạp (Luồng chọn từ Phim)
    @SerializedName("cinema_id")
    private Integer cinemaId;

    @SerializedName("cinema_name")
    private String cinemaName;

    @SerializedName("cinema_address")
    private String cinemaAddress;

    // Dùng khi gom nhóm theo Phim (Luồng chọn từ Rạp)
    @SerializedName("movie_id")
    private Integer movieId;

    @SerializedName("movie_title")
    private String movieTitle;

    @SerializedName("duration_minutes")
    private Integer durationMinutes;

    @SerializedName("genre")
    private String genre;

    @SerializedName("poster_url")
    private String posterUrl;

    @SerializedName("age_rating")
    private String ageRating;

    // Danh sách suất chiếu của nhóm này
    @SerializedName("showtimes")
    private List<ShowtimeItem> showtimes;

    // Các trường khoảng cách phục vụ UI
    private String formattedDistance = "";
    private float rawDistanceKm = 0f;
    private boolean isClosest = false;

    public ShowtimeGroup() {}

    public ShowtimeGroup(Integer cinemaId, String cinemaName, String cinemaAddress,
                         Integer movieId, String movieTitle, Integer durationMinutes,
                         String genre, String posterUrl, String ageRating,
                         List<ShowtimeItem> showtimes) {
        this.cinemaId = cinemaId;
        this.cinemaName = cinemaName;
        this.cinemaAddress = cinemaAddress;
        this.movieId = movieId;
        this.movieTitle = movieTitle;
        this.durationMinutes = durationMinutes;
        this.genre = genre;
        this.posterUrl = posterUrl;
        this.ageRating = ageRating;
        this.showtimes = showtimes;
    }

    public Integer getCinemaId() {
        return cinemaId;
    }

    public String getCinemaName() {
        return cinemaName;
    }

    public String getCinemaAddress() {
        return cinemaAddress;
    }

    public Integer getMovieId() {
        return movieId;
    }

    public String getMovieTitle() {
        return movieTitle;
    }

    public Integer getDurationMinutes() {
        return durationMinutes;
    }

    public String getGenre() {
        return genre;
    }

    public String getPosterUrl() {
        return posterUrl;
    }

    public String getAgeRating() {
        return ageRating;
    }

    public List<ShowtimeItem> getShowtimes() {
        return showtimes;
    }

    public String getFormattedDistance() {
        return formattedDistance;
    }

    public void setFormattedDistance(String formattedDistance) {
        this.formattedDistance = formattedDistance;
    }

    public float getRawDistanceKm() {
        return rawDistanceKm;
    }

    public void setRawDistanceKm(float rawDistanceKm) {
        this.rawDistanceKm = rawDistanceKm;
    }

    public boolean isClosest() {
        return isClosest;
    }

    public void setClosest(boolean closest) {
        isClosest = closest;
    }
}
