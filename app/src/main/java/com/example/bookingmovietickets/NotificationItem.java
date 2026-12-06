package com.example.bookingmovietickets;

public class NotificationItem {
    private String title;
    private String message;
    private String code;
    private String endDate;
    private long daysLeft;
    private String imageUrl;
    private boolean isExpiringSoon;

    public NotificationItem(String title, String message, String code, String endDate, long daysLeft, String imageUrl, boolean isExpiringSoon) {
        this.title = title;
        this.message = message;
        this.code = code;
        this.endDate = endDate;
        this.daysLeft = daysLeft;
        this.imageUrl = imageUrl;
        this.isExpiringSoon = isExpiringSoon;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }

    public String getCode() {
        return code;
    }

    public String getEndDate() {
        return endDate;
    }

    public long getDaysLeft() {
        return daysLeft;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public boolean isExpiringSoon() {
        return isExpiringSoon;
    }
}
