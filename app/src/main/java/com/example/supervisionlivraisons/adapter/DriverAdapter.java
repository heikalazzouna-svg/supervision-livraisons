package com.example.supervisionlivraisons.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.supervisionlivraisons.R;
import com.example.supervisionlivraisons.models.Driver;

import java.util.List;

public class DriverAdapter extends RecyclerView.Adapter<DriverAdapter.ViewHolder> {

    public interface OnDriverClick {
        void onClick(Driver driver);
    }

    private List<Driver> drivers;
    private final OnDriverClick listener;

    public DriverAdapter(List<Driver> drivers, OnDriverClick listener) {
        this.drivers = drivers;
        this.listener = listener;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvDriverName;
        TextView tvDriverStatus;

        public ViewHolder(View itemView) {
            super(itemView);
            tvDriverName = itemView.findViewById(R.id.tvDriverName);
            tvDriverStatus = itemView.findViewById(R.id.tvDriverStatus);
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_driver, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Driver driver = drivers.get(position);

        holder.tvDriverName.setText(driver.getFullName());
        holder.tvDriverStatus.setText("Livreur");

        holder.itemView.setOnClickListener(v -> listener.onClick(driver));
    }

    @Override
    public int getItemCount() {
        return drivers != null ? drivers.size() : 0;
    }

    public void updateData(List<Driver> newDrivers) {
        if (newDrivers != null) {
            this.drivers = newDrivers;
            notifyDataSetChanged();
        }
    }
}
