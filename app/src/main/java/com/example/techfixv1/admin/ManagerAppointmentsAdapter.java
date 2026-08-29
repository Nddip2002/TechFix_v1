package com.example.techfixv1.admin;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.techfixv1.R;
import com.example.techfixv1.models.Appointment;

import java.util.ArrayList;
import java.util.List;

public class ManagerAppointmentsAdapter extends RecyclerView.Adapter<ManagerAppointmentsAdapter.AppointmentViewHolder> {

    public interface OnAppointmentClickListener {
        void onAppointmentClick(Appointment appointment);
    }

    private List<Appointment> appointmentList = new ArrayList<>();
    private OnAppointmentClickListener listener;

    public ManagerAppointmentsAdapter(OnAppointmentClickListener listener) {
        this.listener = listener;
    }

    public void setAppointments(List<Appointment> list) {
        this.appointmentList = list != null ? list : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AppointmentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_manager_appointment, parent, false);
        return new AppointmentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AppointmentViewHolder holder, int position) {
        Appointment appt = appointmentList.get(position);
        holder.bind(appt, listener);
    }

    @Override
    public int getItemCount() {
        return appointmentList.size();
    }

    static class AppointmentViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvAppointmentId;
        private final TextView tvBranchBadge;
        private final TextView tvStatusBadge;
        private final TextView tvDeviceTitle;
        private final TextView tvServiceDesc;
        private final TextView tvScheduleInfo;
        private final TextView tvUserInfo;

        public AppointmentViewHolder(@NonNull View itemView) {
            super(itemView);
            tvAppointmentId = itemView.findViewById(R.id.tvAppointmentId);
            tvBranchBadge = itemView.findViewById(R.id.tvBranchBadge);
            tvStatusBadge = itemView.findViewById(R.id.tvStatusBadge);
            tvDeviceTitle = itemView.findViewById(R.id.tvDeviceTitle);
            tvServiceDesc = itemView.findViewById(R.id.tvServiceDesc);
            tvScheduleInfo = itemView.findViewById(R.id.tvScheduleInfo);
            tvUserInfo = itemView.findViewById(R.id.tvUserInfo);
        }

        public void bind(Appointment appt, OnAppointmentClickListener listener) {
            if (appt == null) return;

            tvAppointmentId.setText("#" + (appt.getAppointmentId() != null ? appt.getAppointmentId() : "--"));

            String branchText = "Colombo 01";
            if ("galle_02".equalsIgnoreCase(appt.getBranchId())) {
                branchText = "Galle 02";
            }
            tvBranchBadge.setText(branchText);

            String status = appt.getStatus() != null ? appt.getStatus() : Appointment.STATUS_APPOINTMENT;
            tvStatusBadge.setText(status);

            // Style status badge colors
            if (Appointment.STATUS_APPOINTMENT.equalsIgnoreCase(status)) {
                tvStatusBadge.setTextColor(Color.parseColor("#D97706"));
                tvStatusBadge.setBackgroundColor(Color.parseColor("#FEF3C7"));
            } else if (Appointment.STATUS_COMPLETED.equalsIgnoreCase(status) || Appointment.STATUS_FIXED.equalsIgnoreCase(status) || Appointment.STATUS_PAID.equalsIgnoreCase(status)) {
                tvStatusBadge.setTextColor(Color.parseColor("#16A34A"));
                tvStatusBadge.setBackgroundColor(Color.parseColor("#DCFCE7"));
            } else if (Appointment.STATUS_REPAIRING.equalsIgnoreCase(status) || Appointment.STATUS_DIAGNOSING.equalsIgnoreCase(status)) {
                tvStatusBadge.setTextColor(Color.parseColor("#2563EB"));
                tvStatusBadge.setBackgroundColor(Color.parseColor("#DBEAFE"));
            } else {
                tvStatusBadge.setTextColor(Color.parseColor("#475569"));
                tvStatusBadge.setBackgroundColor(Color.parseColor("#F1F5F9"));
            }

            String type = appt.getDeviceType() != null ? appt.getDeviceType() : "Device";
            String brand = appt.getDeviceBrand() != null ? appt.getDeviceBrand() : "";
            String model = appt.getDeviceModel() != null ? appt.getDeviceModel() : "";
            tvDeviceTitle.setText(type + " — " + brand + " " + model);

            String desc = appt.getProblemDescription() != null ? appt.getProblemDescription() : "No detailed notes";
            tvServiceDesc.setText(desc);

            String date = appt.getPreferredDate() != null ? appt.getPreferredDate() : "Date TBD";
            String time = appt.getPreferredTime() != null ? appt.getPreferredTime() : "Time TBD";
            tvScheduleInfo.setText("🗓 " + date + " · " + time);

            String user = appt.getUserId() != null ? appt.getUserId() : "Unknown User";
            tvUserInfo.setText("User: " + user);

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onAppointmentClick(appt);
                }
            });
        }
    }
}
