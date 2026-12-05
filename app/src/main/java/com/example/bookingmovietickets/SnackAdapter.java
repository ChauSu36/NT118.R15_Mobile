package com.example.bookingmovietickets;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.text.DecimalFormat;
import java.util.List;

public class SnackAdapter extends RecyclerView.Adapter<SnackAdapter.SnackViewHolder> {

    public interface OnSnackQuantityChangeListener {
        void onQuantityChanged();
    }

    private final Context context;
    private final List<Snack> snackList;
    private final OnSnackQuantityChangeListener listener;
    private final DecimalFormat formatter = new DecimalFormat("#,###");

    public SnackAdapter(Context context, List<Snack> snackList, OnSnackQuantityChangeListener listener) {
        this.context = context;
        this.snackList = snackList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public SnackViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_snack, parent, false);
        return new SnackViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SnackViewHolder holder, int position) {
        Snack snack = snackList.get(position);

        holder.tvName.setText(snack.getName());
        holder.tvDesc.setText(snack.getDescription());
        holder.tvPrice.setText(formatter.format(snack.getPrice()) + " đ");
        holder.tvQuantity.setText(String.valueOf(snack.getQuantity()));

        // Tải ảnh bắp nước từ database qua Glide
        if (snack.getImageUrl() != null && !snack.getImageUrl().isEmpty()) {
            Glide.with(context)
                    .load(snack.getImageUrl())
                    .placeholder(R.color.color_poster_placeholder)
                    .error(R.color.color_poster_placeholder)
                    .centerCrop()
                    .into(holder.imgSnack);
        } else {
            holder.imgSnack.setImageResource(R.color.color_poster_placeholder);
        }

        holder.btnPlus.setOnClickListener(v -> {
            snack.setQuantity(snack.getQuantity() + 1);
            holder.tvQuantity.setText(String.valueOf(snack.getQuantity()));
            if (listener != null) listener.onQuantityChanged();
        });

        holder.btnMinus.setOnClickListener(v -> {
            if (snack.getQuantity() > 0) {
                snack.setQuantity(snack.getQuantity() - 1);
                holder.tvQuantity.setText(String.valueOf(snack.getQuantity()));
                if (listener != null) listener.onQuantityChanged();
            }
        });
    }

    @Override
    public int getItemCount() {
        return snackList != null ? snackList.size() : 0;
    }

    static class SnackViewHolder extends RecyclerView.ViewHolder {
        ImageView imgSnack;
        TextView tvName, tvDesc, tvPrice, tvQuantity, btnMinus, btnPlus;

        SnackViewHolder(@NonNull View itemView) {
            super(itemView);
            imgSnack = itemView.findViewById(R.id.img_snack);
            tvName = itemView.findViewById(R.id.tv_snack_name);
            tvDesc = itemView.findViewById(R.id.tv_snack_desc);
            tvPrice = itemView.findViewById(R.id.tv_snack_price);
            tvQuantity = itemView.findViewById(R.id.tv_snack_quantity);
            btnMinus = itemView.findViewById(R.id.btn_minus_snack);
            btnPlus = itemView.findViewById(R.id.btn_plus_snack);
        }
    }
}
