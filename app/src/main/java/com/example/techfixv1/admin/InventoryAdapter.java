package com.example.techfixv1.admin;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.techfixv1.R;
import com.example.techfixv1.models.SparePart;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class InventoryAdapter extends RecyclerView.Adapter<InventoryAdapter.PartViewHolder> {

    public interface OnPartClickListener {
        void onPartClick(SparePart part);
    }

    private List<SparePart> sparePartList = new ArrayList<>();
    private OnPartClickListener listener;

    public InventoryAdapter(OnPartClickListener listener) {
        this.listener = listener;
    }

    public void setSpareParts(List<SparePart> list) {
        this.sparePartList = list != null ? list : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public PartViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_inventory_part, parent, false);
        return new PartViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PartViewHolder holder, int position) {
        SparePart part = sparePartList.get(position);
        holder.bind(part, listener);
    }

    @Override
    public int getItemCount() {
        return sparePartList.size();
    }

    static class PartViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvPartId;
        private final TextView tvBranchBadge;
        private final TextView tvLowStockBadge;
        private final TextView tvPartName;
        private final TextView tvCategory;
        private final TextView tvUnitPrice;
        private final TextView tvStockQty;

        public PartViewHolder(@NonNull View itemView) {
            super(itemView);
            tvPartId = itemView.findViewById(R.id.tvPartId);
            tvBranchBadge = itemView.findViewById(R.id.tvBranchBadge);
            tvLowStockBadge = itemView.findViewById(R.id.tvLowStockBadge);
            tvPartName = itemView.findViewById(R.id.tvPartName);
            tvCategory = itemView.findViewById(R.id.tvCategory);
            tvUnitPrice = itemView.findViewById(R.id.tvUnitPrice);
            tvStockQty = itemView.findViewById(R.id.tvStockQty);
        }

        public void bind(SparePart part, OnPartClickListener listener) {
            if (part == null) return;

            tvPartId.setText("#" + (part.getPartId() != null ? part.getPartId() : "--"));

            String branchText = "Colombo 01";
            if ("galle_02".equalsIgnoreCase(part.getBranchId())) {
                branchText = "Galle 02";
            }
            tvBranchBadge.setText(branchText);

            boolean isLowStock = part.getQuantity() <= part.getLowStockThreshold();
            if (isLowStock) {
                tvLowStockBadge.setText("⚠️ LOW STOCK (" + part.getQuantity() + " LEFT)");
                tvLowStockBadge.setVisibility(View.VISIBLE);
            } else {
                tvLowStockBadge.setVisibility(View.GONE);
            }

            tvPartName.setText(part.getPartName() != null ? part.getPartName() : "General Part");
            tvCategory.setText(part.getCategory() != null ? part.getCategory() : "General");
            tvUnitPrice.setText(String.format(Locale.US, "Rs. %,.2f", part.getPrice()));
            tvStockQty.setText("Stock: " + part.getQuantity() + " units available");

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onPartClick(part);
                }
            });
        }
    }
}
