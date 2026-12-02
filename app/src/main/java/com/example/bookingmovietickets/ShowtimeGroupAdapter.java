package com.example.bookingmovietickets;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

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
            subtitle = "📍 " + group.getCinemaAddress() + " • Gần bạn (1.2 km)";
        } else if (group.getGenre() != null && group.getDurationMinutes() != null) {
            subtitle = group.getGenre() + " • " + group.getDurationMinutes() + " phút";
        }
        holder.tvSubtitle.setText(subtitle);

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
        TextView tvTitle, tvSubtitle;
        RecyclerView rvSlots;

        GroupViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_group_title);
            tvSubtitle = itemView.findViewById(R.id.tv_group_subtitle);
            rvSlots = itemView.findViewById(R.id.rv_showtime_slots);
        }
    }
}
