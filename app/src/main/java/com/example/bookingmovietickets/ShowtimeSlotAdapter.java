package com.example.bookingmovietickets;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ShowtimeSlotAdapter extends RecyclerView.Adapter<ShowtimeSlotAdapter.SlotViewHolder> {

    public interface OnSlotClickListener {
        void onSlotClick(ShowtimeItem slot, ShowtimeSlotAdapter adapter);
    }

    private final List<ShowtimeItem> slotList;
    private final OnSlotClickListener listener;
    private int selectedPosition = -1;

    public ShowtimeSlotAdapter(List<ShowtimeItem> slotList, OnSlotClickListener listener) {
        this.slotList = slotList;
        this.listener = listener;
    }

    public void clearSelection() {
        int old = selectedPosition;
        selectedPosition = -1;
        if (old != -1) {
            notifyItemChanged(old);
        }
    }

    @NonNull
    @Override
    public SlotViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_showtime_slot, parent, false);
        return new SlotViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SlotViewHolder holder, int position) {
        ShowtimeItem slot = slotList.get(position);

        holder.tvTime.setText(slot.getFormattedTime());
        holder.tvRoom.setText(slot.getRoomName() != null ? slot.getRoomName() : "Phòng chiếu");

        int available = slot.getAvailableSeats();

        if (available <= 0) {
            holder.tvTime.setTextColor(0xFF888888);
            holder.tvRoom.setTextColor(0xFF888888);
            holder.layoutRoot.setAlpha(0.5f);
            holder.layoutRoot.setEnabled(false);
            holder.layoutRoot.setBackgroundResource(R.drawable.bg_option_card_unselected);
        } else {
            holder.layoutRoot.setAlpha(1.0f);
            holder.layoutRoot.setEnabled(true);

            if (position == selectedPosition) {
                holder.layoutRoot.setBackgroundResource(R.drawable.bg_option_card_selected);
                holder.tvTime.setTextColor(0xFFD32F2F); // Đỏ nổi bật
                holder.tvRoom.setTextColor(0xFFD32F2F); // Đỏ nổi bật
            } else {
                holder.layoutRoot.setBackgroundResource(R.drawable.bg_option_card_unselected);
                holder.tvTime.setTextColor(0xFF000000); // Đen
                holder.tvRoom.setTextColor(0xFF666666); // Xám
            }
        }

        holder.layoutRoot.setOnClickListener(v -> {
            if (available > 0) {
                int oldPos = selectedPosition;
                selectedPosition = holder.getAdapterPosition();
                if (oldPos != -1) notifyItemChanged(oldPos);
                notifyItemChanged(selectedPosition);

                if (listener != null) {
                    listener.onSlotClick(slot, ShowtimeSlotAdapter.this);
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return slotList != null ? slotList.size() : 0;
    }

    static class SlotViewHolder extends RecyclerView.ViewHolder {
        LinearLayout layoutRoot;
        TextView tvTime, tvRoom;

        SlotViewHolder(@NonNull View itemView) {
            super(itemView);
            layoutRoot = itemView.findViewById(R.id.layout_slot_root);
            tvTime = itemView.findViewById(R.id.tv_slot_time);
            tvRoom = itemView.findViewById(R.id.tv_slot_room);
        }
    }
}
