package com.example.bookingmovietickets;

public class Banner {

    private int movieId;
    private String badge;
    private String title;
    private String subtitle;
    private String posterUrl;

    public Banner(String badge, String title, String subtitle) {
        this.movieId = 1;
        this.badge = badge;
        this.title = title;
        this.subtitle = subtitle;
        this.posterUrl = null;
    }

    public Banner(int movieId, String badge, String title, String subtitle, String posterUrl) {
        this.movieId = movieId;
        this.badge = badge;
        this.title = title;
        this.subtitle = subtitle;
        this.posterUrl = posterUrl;
    }

    public int getMovieId() {
        return movieId;
    }

    public String getBadge() {
        return badge;
    }

    public String getTitle() {
        return title;
    }

    public String getSubtitle() {
        return subtitle;
    }

    public String getPosterUrl() {
        return posterUrl;
    }
}
