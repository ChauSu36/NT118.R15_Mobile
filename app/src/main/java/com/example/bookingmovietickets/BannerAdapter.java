package com.example.bookingmovietickets;

import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.List;

public class BannerAdapter extends RecyclerView.Adapter<BannerAdapter.BannerViewHolder> {

    public interface OnBannerClickListener {
        void onBannerClick(Banner banner);
    }

    private final List<Banner> bannerList;
    private final OnBannerClickListener listener;

    public BannerAdapter(List<Banner> bannerList, OnBannerClickListener listener) {
        this.bannerList = bannerList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public BannerViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_banner, parent, false);
        return new BannerViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BannerViewHolder holder, int position) {
        Banner banner = bannerList.get(position);
        holder.tvBadge.setText(banner.getBadge());
        holder.tvTitle.setText(banner.getTitle());
        holder.tvSubtitle.setText(banner.getSubtitle());

        // 1. Tải ảnh poster: Dùng hàm hasPoster() mới tạo bên Banner.java
        if (banner.hasPoster()) {
            Glide.with(holder.itemView.getContext())
                    .load(banner.getPosterUrl())
                    .centerCrop()
                    .into(holder.imgBannerPoster);
        } else {
            holder.imgBannerPoster.setImageResource(R.color.color_poster_placeholder);
        }

        // 2. Bắt sự kiện bấm vào nút hoặc bấm cả banner: dùng chung 1 listener ngắn gọn
        View.OnClickListener clickListener = v -> {
            if (listener != null) {
                listener.onBannerClick(banner);
            }
        };
        holder.btnDetail.setOnClickListener(clickListener);
        holder.itemView.setOnClickListener(clickListener);
    }

    @Override
    public int getItemCount() {
        // Phòng thủ: nếu danh sách null thì trả về 0, không bao giờ lo văng app
        return bannerList != null ? bannerList.size() : 0;
    }

    static class BannerViewHolder extends RecyclerView.ViewHolder {
        ImageView imgBannerPoster;
        TextView tvBadge, tvTitle, tvSubtitle, btnDetail;

        BannerViewHolder(@NonNull View itemView) {
            super(itemView);
            imgBannerPoster = itemView.findViewById(R.id.img_banner_poster);
            tvBadge = itemView.findViewById(R.id.tv_badge);
            tvTitle = itemView.findViewById(R.id.tv_banner_title);
            tvSubtitle = itemView.findViewById(R.id.tv_banner_subtitle);
            btnDetail = itemView.findViewById(R.id.btn_banner_detail);

            // Gạch chân chữ "Xem chi tiết" đặt ở đây để chỉ chạy 1 lần duy nhất, tối ưu CPU
            btnDetail.setPaintFlags(btnDetail.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        }
    }
}

