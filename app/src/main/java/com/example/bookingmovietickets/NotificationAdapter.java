package com.example.bookingmovietickets;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.List;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.NotificationViewHolder> {

    public interface OnNotificationClickListener {
        void onApplyClick(NotificationItem item);
        void onDeleteClick(NotificationItem item, int position);
    }

    private final Context context;
    private final List<NotificationItem> notificationList;
    private final OnNotificationClickListener listener;

    public NotificationAdapter(Context context, List<NotificationItem> notificationList, OnNotificationClickListener listener) {
        this.context = context;
        this.notificationList = notificationList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public NotificationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_notification, parent, false);
        return new NotificationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NotificationViewHolder holder, int position) {
        NotificationItem item = notificationList.get(position);

        holder.tvTitle.setText(item.getTitle());
        holder.tvMessage.setText(item.getMessage());
        holder.tvApplyNowLink.setText(item.getActionText());

        if (item.isExpiringSoon()) {
            holder.tvTime.setText("🔥 Còn " + item.getDaysLeft() + " ngày");
            holder.tvTime.setTextColor(Color.parseColor("#D32F2F"));
        } else if (item.isReminder()) {
            holder.tvTime.setText(item.getEndDate());
            holder.tvTime.setTextColor(Color.parseColor("#999999"));
        } else {
            holder.tvTime.setText("Hạn: " + item.getEndDate());
            holder.tvTime.setTextColor(Color.parseColor("#999999"));
        }

        // Tải ảnh banner/poster khuyến mãi từ Database MySQL qua Glide
        if (item.getImageUrl() != null && !item.getImageUrl().isEmpty()) {
            Glide.with(context)
                    .load(item.getImageUrl())
                    .placeholder(R.color.color_poster_placeholder)
                    .error(R.color.color_poster_placeholder)
                    .centerCrop()
                    .into(holder.imgIcon);
        } else {
            holder.imgIcon.setImageResource(R.color.color_poster_placeholder);
        }

        // Bấm dòng chữ "Xóa thông báo" ở góc dưới bên phải
        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) {
                int adapterPos = holder.getAdapterPosition();
                if (adapterPos != RecyclerView.NO_POSITION) {
                    listener.onDeleteClick(item, adapterPos);
                }
            }
        });

        // Bấm chữ link hành động
        holder.tvApplyNowLink.setOnClickListener(v -> {
            if (listener != null) {
                listener.onApplyClick(item);
            }
        });

        // Bấm cả thẻ thông báo
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onApplyClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return notificationList != null ? notificationList.size() : 0;
    }

    static class NotificationViewHolder extends RecyclerView.ViewHolder {
        ImageView imgIcon;
        TextView tvTitle, tvTime, tvMessage, tvApplyNowLink, btnDelete;

        NotificationViewHolder(@NonNull View itemView) {
            super(itemView);
            imgIcon = itemView.findViewById(R.id.img_notification_icon);
            btnDelete = itemView.findViewById(R.id.btn_delete_notification);
            tvTitle = itemView.findViewById(R.id.tv_notification_title);
            tvTime = itemView.findViewById(R.id.tv_notification_time);
            tvMessage = itemView.findViewById(R.id.tv_notification_message);
            tvApplyNowLink = itemView.findViewById(R.id.tv_apply_now_link);
        }
    }
}
