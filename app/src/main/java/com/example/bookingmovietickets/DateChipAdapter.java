package com.example.bookingmovietickets;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class DateChipAdapter extends RecyclerView.Adapter<DateChipAdapter.DateViewHolder> {

    public interface OnDateSelectedListener {
        void onDateSelected(String dateString, int position);
    }

    private final List<String> dateList; // "YYYY-MM-DD"
    private final List<String> displayList; // "30/09"
    private final List<String> dayNameList; // "Hôm nay", "Thứ 5"...
    private final OnDateSelectedListener listener;
    private int selectedPosition = 0;

    public DateChipAdapter(List<String> dateList, List<String> displayList, List<String> dayNameList, OnDateSelectedListener listener) {
        this.dateList = dateList;
        this.displayList = displayList;
        this.dayNameList = dayNameList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public DateViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_date_chip, parent, false);
        return new DateViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DateViewHolder holder, int position) {
        holder.tvDayName.setText(dayNameList.get(position));
        holder.tvDateValue.setText(displayList.get(position));

        if (position == selectedPosition) {
            holder.layoutRoot.setBackgroundResource(R.drawable.bg_button_primary);
            holder.tvDayName.setTextColor(0xFFFFFFFF);
            holder.tvDateValue.setTextColor(0xFFFFFFFF);
        } else {
            holder.layoutRoot.setBackgroundResource(R.drawable.bg_button_outline);
            holder.tvDayName.setTextColor(0xFF666666);
            holder.tvDateValue.setTextColor(0xFF000000);
        }

        holder.layoutRoot.setOnClickListener(v -> {
            int oldPos = selectedPosition;
            selectedPosition = holder.getAdapterPosition();
            if (oldPos != -1) notifyItemChanged(oldPos);
            notifyItemChanged(selectedPosition);

            if (listener != null) {
                listener.onDateSelected(dateList.get(selectedPosition), selectedPosition);
            }
        });
    }

    @Override
    public int getItemCount() {
        return dateList != null ? dateList.size() : 0;
    }

    static class DateViewHolder extends RecyclerView.ViewHolder {
        LinearLayout layoutRoot;
        TextView tvDayName, tvDateValue;

        DateViewHolder(@NonNull View itemView) {
            super(itemView);
            layoutRoot = itemView.findViewById(R.id.layout_date_root);
            tvDayName = itemView.findViewById(R.id.tv_day_name);
            tvDateValue = itemView.findViewById(R.id.tv_date_value);
        }
    }
}
