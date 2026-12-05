package com.example.bookingmovietickets;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.List;

public class ShowtimeGroupAdapter extends RecyclerView.Adapter<ShowtimeGroupAdapter.GroupViewHolder> {

    public interface OnShowtimeSelectedListener {
        void onShowtimeSelected(ShowtimeGroup group, ShowtimeItem slot, ShowtimeSlotAdapter adapter);
    }

    private final Context context;
    private final List<ShowtimeGroup> groupList;
    private final OnShowtimeSelectedListener listener;

    public ShowtimeGroupAdapter(Context context, List<ShowtimeGroup> groupList, OnShowtimeSelectedListener listener) {
        this.context = context;
        this.groupList = groupList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public GroupViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_showtime_group, parent, false);
        return new GroupViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull GroupViewHolder holder, int position) {
        ShowtimeGroup group = groupList.get(position);

        String title = group.getCinemaName() != null ? group.getCinemaName() : (group.getMovieTitle() != null ? group.getMovieTitle() : "CQS Cinema");
        holder.tvTitle.setText(title);

        String subtitle = "";
        if (group.getCinemaAddress() != null) {
            String dist = group.getFormattedDistance() != null ? group.getFormattedDistance() : "1.1 km";
            if (group.isClosest()) {
                subtitle = "📍 " + group.getCinemaAddress() + " • Gần bạn nhất (" + dist + ")";
            } else {
                subtitle = "📍 " + group.getCinemaAddress() + " • " + dist;
            }
        } else if (group.getGenre() != null || group.getDurationMinutes() != null) {
            String genre = group.getGenre() != null ? "Thể loại: " + group.getGenre() : "";
            String duration = group.getDurationMinutes() != null ? " • " + group.getDurationMinutes() + " phút" : "";
            subtitle = genre + duration;
        }
        holder.tvSubtitle.setText(subtitle);

        // Nạp nhãn độ tuổi nếu có
        if (group.getAgeRating() != null && !group.getAgeRating().isEmpty() && holder.tvAge != null) {
            holder.tvAge.setText(group.getAgeRating());
            holder.tvAge.setVisibility(View.VISIBLE);
        } else if (holder.tvAge != null) {
            holder.tvAge.setVisibility(View.GONE);
        }

        // Tải ảnh Poster nếu có (Luồng xem danh sách phim trong rạp)
        if (group.getPosterUrl() != null && !group.getPosterUrl().isEmpty() && holder.imgPoster != null) {
            holder.imgPoster.setVisibility(View.VISIBLE);
            Glide.with(context)
                    .load(group.getPosterUrl())
                    .placeholder(R.color.color_poster_placeholder)
                    .error(R.color.color_poster_placeholder)
                    .centerCrop()
                    .into(holder.imgPoster);
        } else if (holder.imgPoster != null) {
            holder.imgPoster.setVisibility(View.GONE);
        }

        // Setup horizontal slots RecyclerView
        if (group.getShowtimes() != null) {
            ShowtimeSlotAdapter slotAdapter = new ShowtimeSlotAdapter(group.getShowtimes(), (slot, adapter) -> {
                if (listener != null) {
                    listener.onShowtimeSelected(group, slot, adapter);
                }
            });
            holder.rvSlots.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false));
            holder.rvSlots.setAdapter(slotAdapter);
        }
    }

    @Override
    public int getItemCount() {
        return groupList != null ? groupList.size() : 0;
    }

    static class GroupViewHolder extends RecyclerView.ViewHolder {
        ImageView imgPoster;
        TextView tvTitle, tvSubtitle, tvAge;
        RecyclerView rvSlots;

        GroupViewHolder(@NonNull View itemView) {
            super(itemView);
            imgPoster = itemView.findViewById(R.id.img_group_poster);
            tvTitle = itemView.findViewById(R.id.tv_group_title);
            tvSubtitle = itemView.findViewById(R.id.tv_group_subtitle);
            tvAge = itemView.findViewById(R.id.tv_group_age);
            rvSlots = itemView.findViewById(R.id.rv_showtime_slots);
        }
    }
}
