package com.example.bookingmovietickets;

public class NotificationItem {
    private String title;
    private String message;
    private String code;
    private String endDate;
    private long daysLeft;
    private String imageUrl;
    private boolean isExpiringSoon;
    private String actionText;
    private boolean isReminder;
    private int bookingId;
    private long occurredAt;

    public NotificationItem(String title, String message, String code, String endDate, long daysLeft, String imageUrl, boolean isExpiringSoon, String actionText, boolean isReminder, int bookingId, long occurredAt) {
        this.title = title;
        this.message = message;
        this.code = code;
        this.endDate = endDate;
        this.daysLeft = daysLeft;
        this.imageUrl = imageUrl;
        this.isExpiringSoon = isExpiringSoon;
        this.actionText = actionText != null ? actionText : "Áp dụng ngay >";
        this.isReminder = isReminder;
        this.bookingId = bookingId;
        this.occurredAt = occurredAt;
    }

    public NotificationItem(String title, String message, String code, String endDate, long daysLeft, String imageUrl, boolean isExpiringSoon, long occurredAt) {
        this(title, message, code, endDate, daysLeft, imageUrl, isExpiringSoon, "Áp dụng ngay >", false, -1, occurredAt);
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

    public String getActionText() {
        return actionText;
    }

    public boolean isReminder() {
        return isReminder;
    }

    public int getBookingId() {
        return bookingId;
    }

    public long getOccurredAt() {
        return occurredAt;
    }
}
