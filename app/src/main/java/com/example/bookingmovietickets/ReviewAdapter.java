package com.example.bookingmovietickets;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.List;

public class ReviewAdapter extends RecyclerView.Adapter<ReviewAdapter.ReviewViewHolder> {

    private final List<Review> reviewList;

    public ReviewAdapter(List<Review> reviewList) {
        this.reviewList = reviewList;
    }

    @NonNull
    @Override
    public ReviewViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_review, parent, false);
        return new ReviewViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ReviewViewHolder holder, int position) {
        Review review = reviewList.get(position);

        if (review.getFullName() != null && !review.getFullName().isEmpty()) {
            holder.tvUserName.setText(review.getFullName());
        } else {
            holder.tvUserName.setText("Khách hàng");
        }

        if (review.getCreatedAt() != null) {
            String dateStr = review.getCreatedAt();
            if (dateStr.contains("T")) {
                dateStr = dateStr.split("T")[0];
            }
            holder.tvCreatedAt.setText(dateStr);
        }

        holder.tvRatingStars.setText("★ " + review.getRating() + "/5");
        holder.tvComment.setText(review.getComment());

        if (review.getAvatarUrl() != null && !review.getAvatarUrl().isEmpty()) {
            Glide.with(holder.itemView.getContext())
                    .load(review.getAvatarUrl())
                    .placeholder(R.drawable.bg_avatar_circle)
                    .error(R.drawable.bg_avatar_circle)
                    .circleCrop()
                    .into(holder.ivUserAvatar);
        } else {
            holder.ivUserAvatar.setImageResource(R.drawable.bg_avatar_circle);
        }
    }

    @Override
    public int getItemCount() {
        return reviewList != null ? reviewList.size() : 0;
    }

    static class ReviewViewHolder extends RecyclerView.ViewHolder {
        ImageView ivUserAvatar;
        TextView tvUserName, tvCreatedAt, tvRatingStars, tvComment;

        ReviewViewHolder(@NonNull View itemView) {
            super(itemView);
            ivUserAvatar = itemView.findViewById(R.id.iv_user_avatar);
            tvUserName = itemView.findViewById(R.id.tv_user_name);
            tvCreatedAt = itemView.findViewById(R.id.tv_created_at);
            tvRatingStars = itemView.findViewById(R.id.tv_rating_stars);
            tvComment = itemView.findViewById(R.id.tv_comment);
        }
    }
}
