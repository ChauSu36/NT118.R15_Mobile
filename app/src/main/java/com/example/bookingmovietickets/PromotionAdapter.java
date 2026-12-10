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

public class PromotionAdapter extends RecyclerView.Adapter<PromotionAdapter.PromotionViewHolder> {

    public interface OnPromotionClickListener {
        void onApply(Promotion promotion);
    }

    private final Context context;
    private final List<Promotion> promotionList;
    private final OnPromotionClickListener listener;
    private String appliedCode = "";

    public PromotionAdapter(Context context, List<Promotion> promotionList, String appliedCode, OnPromotionClickListener listener) {
        this.context = context;
        this.promotionList = promotionList;
        this.appliedCode = appliedCode != null ? appliedCode : "";
        this.listener = listener;
    }

    public PromotionAdapter(Context context, List<Promotion> promotionList, OnPromotionClickListener listener) {
        this(context, promotionList, "", listener);
    }

    @NonNull
    @Override
    public PromotionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_promotion, parent, false);
        return new PromotionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PromotionViewHolder holder, int position) {
        Promotion promo = promotionList.get(position);

        holder.tvTitle.setText(promo.getTitle());
        holder.tvCode.setText("Mã: " + promo.getCode());
        holder.tvDesc.setText(promo.getDescription());

        boolean isApplied = promo.getCode() != null && promo.getCode().equalsIgnoreCase(appliedCode);

        if (holder.btnApply instanceof TextView) {
            TextView btn = (TextView) holder.btnApply;
            if (isApplied) {
                btn.setText("HỦY ÁP DỤNG");
                btn.setBackgroundResource(R.drawable.bg_button_outline_red);
                btn.setTextColor(Color.parseColor("#D32F2F"));
            } else {
                btn.setText("ÁP DỤNG");
                btn.setBackgroundResource(R.drawable.bg_btn_book_ticket);
                btn.setTextColor(Color.WHITE);
            }
        }

        if (promo.getImageUrl() != null && !promo.getImageUrl().isEmpty()) {
            Glide.with(context)
                    .load(promo.getImageUrl())
                    .placeholder(R.color.color_poster_placeholder)
                    .error(R.color.color_poster_placeholder)
                    .centerCrop()
                    .into(holder.imgPromo);
        } else {
            holder.imgPromo.setImageResource(R.color.color_poster_placeholder);
        }

        holder.btnApply.setOnClickListener(v -> {
            if (listener != null) {
                listener.onApply(promo);
            }
        });
    }

    @Override
    public int getItemCount() {
        return promotionList != null ? promotionList.size() : 0;
    }

    static class PromotionViewHolder extends RecyclerView.ViewHolder {
        ImageView imgPromo;
        TextView tvTitle, tvCode, tvDesc;
        View btnApply;

        PromotionViewHolder(@NonNull View itemView) {
            super(itemView);
            imgPromo = itemView.findViewById(R.id.img_promotion);
            tvTitle = itemView.findViewById(R.id.tv_promotion_title);
            tvCode = itemView.findViewById(R.id.tv_promotion_code);
            tvDesc = itemView.findViewById(R.id.tv_promotion_desc);
            btnApply = itemView.findViewById(R.id.btn_apply_promotion);
        }
    }
}
