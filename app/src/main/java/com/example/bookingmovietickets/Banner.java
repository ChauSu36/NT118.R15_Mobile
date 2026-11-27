package com.example.bookingmovietickets;

import com.google.gson.annotations.SerializedName;

/**
 * Model đại diện cho một Banner quảng cáo trên Slider ở HomeActivity.
 */
public class Banner {

    @SerializedName("badge")
    private String badge;

    @SerializedName("title")
    private String title;

    @SerializedName("subtitle")
    private String subtitle;

    @SerializedName("poster_url")
    private String posterUrl;

    // 1. Constructor rỗng: Giúp Gson hoặc Firebase có thể tự động ánh xạ dữ liệu nếu lấy banner từ API
    public Banner() {
    }

    // 2. Constructor phụ (3 tham số): Tự động gọi sang Constructor chính và truyền posterUrl = null
    //    Cách viết này hiện đại hơn: không bị lặp lại code gán biến (Clean Code)
    public Banner(String badge, String title, String subtitle) {
        this(badge, title, subtitle, null);
    }

    // 3. Constructor chính (đầy đủ 4 tham số)
    public Banner(String badge, String title, String subtitle, String posterUrl) {
        this.badge = badge;
        this.title = title;
        this.subtitle = subtitle;
        this.posterUrl = posterUrl;
    }

    // --- GETTERS & SETTERS CHUẨN ---

    public String getBadge() {
        return badge;
    }

    public void setBadge(String badge) {
        this.badge = badge;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSubtitle() {
        return subtitle;
    }

    public void setSubtitle(String subtitle) {
        this.subtitle = subtitle;
    }

    public String getPosterUrl() {
        return posterUrl;
    }

    public void setPosterUrl(String posterUrl) {
        this.posterUrl = posterUrl;
    }

    /**
     * Hàm tiện ích kiểm tra nhanh xem banner này có ảnh hay không
     */
    public boolean hasPoster() {
        return posterUrl != null && !posterUrl.trim().isEmpty();
    }
}

