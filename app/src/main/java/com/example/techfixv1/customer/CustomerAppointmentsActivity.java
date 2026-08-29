package com.example.techfixv1.customer;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.techfixv1.R;
import com.example.techfixv1.database.DatabaseHelper;
import com.example.techfixv1.models.Appointment;
import com.example.techfixv1.models.DeviceImage;
import com.example.techfixv1.utils.SessionManager;
import com.example.techfixv1.utils.UrlImageLoader;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CustomerAppointmentsActivity extends AppCompatActivity {

    private ImageButton btnBackCusAppts;
    private TextView tvCusApptCount, tvCusEmptyState;
    private RecyclerView rvCustomerAppointments;

    private DatabaseHelper dbHelper;
    private CustomerAppointmentsAdapter adapter;
    private String userEmail;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_appointments);
        com.example.techfixv1.utils.WindowInsetsHelper.applyEdgeToEdge(this, findViewById(R.id.cus_appointments_root));

        dbHelper = new DatabaseHelper(this);
        userEmail = SessionManager.getUserEmail(this);

        initViews();
        setupRecyclerView();
        setupClickListeners();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadCustomerAppointments();
    }

    private void initViews() {
        btnBackCusAppts = findViewById(R.id.btnBackCusAppts);
        tvCusApptCount = findViewById(R.id.tvCusApptCount);
        tvCusEmptyState = findViewById(R.id.tvCusEmptyState);
        rvCustomerAppointments = findViewById(R.id.rvCustomerAppointments);
    }

    private void setupRecyclerView() {
        rvCustomerAppointments.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CustomerAppointmentsAdapter(this, dbHelper, new CustomerAppointmentsAdapter.OnAppointmentActionListener() {
            @Override
            public void onPayClick(Appointment appointment) {
                Intent payIntent = new Intent(CustomerAppointmentsActivity.this, PaymentActivity.class);
                payIntent.putExtra(PaymentActivity.EXTRA_REQUEST_ID, appointment.getAppointmentId());
                payIntent.putExtra(PaymentActivity.EXTRA_AMOUNT, appointment.getRepairCost());
                startActivity(payIntent);
            }

            @Override
            public void onViewReceiptClick(Appointment appointment) {
                Intent receiptIntent = new Intent(CustomerAppointmentsActivity.this, ReceiptActivity.class);
                receiptIntent.putExtra(ReceiptActivity.EXTRA_REQUEST_ID, appointment.getAppointmentId());
                receiptIntent.putExtra(ReceiptActivity.EXTRA_AMOUNT, appointment.getRepairCost());
                startActivity(receiptIntent);
            }
        });
        rvCustomerAppointments.setAdapter(adapter);
    }

    private void setupClickListeners() {
        if (btnBackCusAppts != null) {
            btnBackCusAppts.setOnClickListener(v -> finish());
        }
    }

    private void loadCustomerAppointments() {
        String userId = SessionManager.getUserId(this);
        String userEmail = SessionManager.getUserEmail(this);

        List<Appointment> list = new ArrayList<>();
        if (!TextUtils.isEmpty(userId)) {
            list = dbHelper.getAppointmentsByUserId(userId);
        }
        if (list.isEmpty() && !TextUtils.isEmpty(userEmail)) {
            list = dbHelper.getAppointmentsByUserId(userEmail);
        }

        // Strictly show only appointments belonging to the logged in user
        adapter.setAppointments(list);

        if (tvCusApptCount != null) {
            tvCusApptCount.setText("Showing " + list.size() + " Appointment" + (list.size() == 1 ? "" : "s"));
        }
        if (tvCusEmptyState != null) {
            tvCusEmptyState.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }

    public static class CustomerAppointmentsAdapter extends RecyclerView.Adapter<CustomerAppointmentsAdapter.ViewHolder> {

        public interface OnAppointmentActionListener {
            void onPayClick(Appointment appointment);
            void onViewReceiptClick(Appointment appointment);
        }

        private final android.content.Context context;
        private final DatabaseHelper dbHelper;
        private List<Appointment> list = new ArrayList<>();
        private final OnAppointmentActionListener listener;

        public CustomerAppointmentsAdapter(android.content.Context context, DatabaseHelper dbHelper, OnAppointmentActionListener listener) {
            this.context = context;
            this.dbHelper = dbHelper;
            this.listener = listener;
        }

        public void setAppointments(List<Appointment> list) {
            this.list = list != null ? list : new ArrayList<>();
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_customer_appointment, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Appointment appt = list.get(position);
            String status = appt.getStatus() != null ? appt.getStatus() : Appointment.STATUS_PENDING;

            holder.tvCusApptId.setText("APPOINTMENT #" + appt.getAppointmentId());
            holder.tvCusDeviceInfo.setText((appt.getDeviceBrand() != null ? appt.getDeviceBrand() : "") + " "
                    + (appt.getDeviceModel() != null ? appt.getDeviceModel() : "")
                    + " (" + appt.getDeviceType() + ")");
            holder.tvCusProblemDesc.setText("Problem: " + (appt.getProblemDescription() != null ? appt.getProblemDescription() : "N/A"));
            holder.tvCusStatusBadge.setText(status);

            // Fixed Device Proof Image (ImageKit.io)
            List<DeviceImage> images = dbHelper.getImagesByAppointmentId(appt.getAppointmentId());
            String imageUrl = null;
            if (images != null && !images.isEmpty()) {
                for (DeviceImage img : images) {
                    if (DeviceImage.TYPE_AFTER.equalsIgnoreCase(img.getImageType()) || "fixed".equalsIgnoreCase(img.getImageType())) {
                        imageUrl = img.getImagePath();
                        break;
                    }
                }
                if (imageUrl == null && !images.isEmpty()) {
                    imageUrl = images.get(images.size() - 1).getImagePath();
                }
            }

            if (!TextUtils.isEmpty(imageUrl)) {
                holder.containerFixedPhotoProof.setVisibility(View.VISIBLE);
                holder.ivCusFixedPhoto.setVisibility(View.VISIBLE);
                holder.tvNoFixedPhotoNotice.setVisibility(View.GONE);
                UrlImageLoader.loadImageInto(imageUrl, holder.ivCusFixedPhoto);
            } else {
                holder.containerFixedPhotoProof.setVisibility(View.VISIBLE);
                holder.ivCusFixedPhoto.setVisibility(View.GONE);
                holder.tvNoFixedPhotoNotice.setVisibility(View.VISIBLE);
            }

            // Price Estimation & Payment Button Logic
            if (Appointment.STATUS_FIXED.equalsIgnoreCase(status)) {
                double cost = appt.getRepairCost() > 0 ? appt.getRepairCost() : 8500.00;
                holder.tvCusPriceEstimate.setText("Bill Amount: Rs. " + String.format(Locale.US, "%,.2f", cost));
                holder.tvCusPriceEstimate.setTextColor(Color.parseColor("#16A34A"));

                holder.btnCusPayNow.setEnabled(true);
                holder.btnCusPayNow.setAlpha(1.0f);
                holder.btnCusPayNow.setText("PROCEED TO PAY ➔");
                holder.btnCusPayNow.setBackgroundResource(R.drawable.bg_button_orange);
                holder.btnCusPayNow.setOnClickListener(v -> {
                    if (listener != null) listener.onPayClick(appt);
                });
            } else if (Appointment.STATUS_PAID.equalsIgnoreCase(status) || Appointment.STATUS_COMPLETED.equalsIgnoreCase(status)) {
                double cost = appt.getRepairCost() > 0 ? appt.getRepairCost() : 8500.00;
                holder.tvCusPriceEstimate.setText("Paid Total: Rs. " + String.format(Locale.US, "%,.2f", cost));
                holder.tvCusPriceEstimate.setTextColor(Color.parseColor("#2563EB"));

                holder.btnCusPayNow.setEnabled(true);
                holder.btnCusPayNow.setAlpha(1.0f);
                holder.btnCusPayNow.setText("VIEW RECEIPT");
                holder.btnCusPayNow.setBackgroundResource(R.drawable.bg_button_navy);
                holder.btnCusPayNow.setOnClickListener(v -> {
                    if (listener != null) listener.onViewReceiptClick(appt);
                });
            } else {
                holder.tvCusPriceEstimate.setText("Bill Amount: Payment Pending Repair");
                holder.tvCusPriceEstimate.setTextColor(Color.parseColor("#64748B"));

                holder.btnCusPayNow.setEnabled(false);
                holder.btnCusPayNow.setAlpha(0.4f);
                holder.btnCusPayNow.setText("PAYMENT PENDING REPAIR");
                holder.btnCusPayNow.setBackgroundResource(R.drawable.bg_button_white_card);
                holder.btnCusPayNow.setOnClickListener(null);
            }
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        public static class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvCusApptId, tvCusStatusBadge, tvCusDeviceInfo, tvCusProblemDesc, tvNoFixedPhotoNotice, tvCusPriceEstimate;
            LinearLayout containerFixedPhotoProof;
            ImageView ivCusFixedPhoto;
            Button btnCusPayNow;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvCusApptId = itemView.findViewById(R.id.tvCusApptId);
                tvCusStatusBadge = itemView.findViewById(R.id.tvCusStatusBadge);
                tvCusDeviceInfo = itemView.findViewById(R.id.tvCusDeviceInfo);
                tvCusProblemDesc = itemView.findViewById(R.id.tvCusProblemDesc);
                containerFixedPhotoProof = itemView.findViewById(R.id.containerFixedPhotoProof);
                ivCusFixedPhoto = itemView.findViewById(R.id.ivCusFixedPhoto);
                tvNoFixedPhotoNotice = itemView.findViewById(R.id.tvNoFixedPhotoNotice);
                tvCusPriceEstimate = itemView.findViewById(R.id.tvCusPriceEstimate);
                btnCusPayNow = itemView.findViewById(R.id.btnCusPayNow);
            }
        }
    }
}
