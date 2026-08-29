package com.example.techfixv1.admin;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.techfixv1.R;
import com.example.techfixv1.database.DatabaseHelper;
import com.example.techfixv1.models.Appointment;
import com.example.techfixv1.models.SparePart;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AdminDashboardActivity extends AppCompatActivity {

    private ImageButton btnSettings;
    private TextView tvHeaderSubtitle;
    private TextView tvRevenueValue, tvTotalRepairsValue, tvPendingApptsValue;
    private TextView tvStockItem1Name, tvStockItem1Badge, tvStockItem2Name, tvStockItem2Badge;
    private LinearLayout cardInventoryManagement;
    private LinearLayout navAdminHome, navAdminRepairs, navAdminStaff, navAdminMore;

    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);
        com.example.techfixv1.utils.WindowInsetsHelper.applyEdgeToEdge(this, findViewById(R.id.admin_dashboard));

        dbHelper = new DatabaseHelper(this);

        initViews();
        setupClickListeners();

        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                showExitConfirmationDialog();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (dbHelper != null) {
            dbHelper.purgeInvalidLegacyAppointments();
        }
        setupDashboardData();
    }

    private void initViews() {
        btnSettings = findViewById(R.id.btnSettings);
        tvHeaderSubtitle = findViewById(R.id.tvHeaderSubtitle);

        tvRevenueValue = findViewById(R.id.tvRevenueValue);
        tvTotalRepairsValue = findViewById(R.id.tvTotalRepairsValue);
        tvPendingApptsValue = findViewById(R.id.tvPendingApptsValue);
        cardInventoryManagement = findViewById(R.id.cardInventoryManagement);

        tvStockItem1Name = findViewById(R.id.tvStockItem1Name);
        tvStockItem1Badge = findViewById(R.id.tvStockItem1Badge);
        tvStockItem2Name = findViewById(R.id.tvStockItem2Name);
        tvStockItem2Badge = findViewById(R.id.tvStockItem2Badge);

        navAdminHome = findViewById(R.id.navAdminHome);
        navAdminRepairs = findViewById(R.id.navAdminRepairs);
        navAdminStaff = findViewById(R.id.navAdminStaff);
        navAdminMore = findViewById(R.id.navAdminMore);
    }

    private void setupDashboardData() {
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.US);
        String todayStr = sdf.format(new Date());
        if (tvHeaderSubtitle != null) {
            tvHeaderSubtitle.setText("Colombo & Galle • Today, " + todayStr);
        }

        // 1. Fetch appointments & calculate dynamic Revenue, Total Repairs, and Pending Repairs
        List<Appointment> allAppointments = dbHelper.getAllAppointments();

        double totalRevenue = 0.0;
        int totalRepairsCount = allAppointments.size();
        int pendingRepairsCount = 0;

        for (Appointment appt : allAppointments) {
            String status = appt.getStatus() != null ? appt.getStatus() : "";

            if (Appointment.STATUS_PAID.equalsIgnoreCase(status) || Appointment.STATUS_COMPLETED.equalsIgnoreCase(status)) {
                double cost = appt.getRepairCost() > 0 ? appt.getRepairCost() : 8500.0;
                totalRevenue += cost;
            }

            if (Appointment.STATUS_PENDING.equalsIgnoreCase(status) ||
                    Appointment.STATUS_CONFIRMED.equalsIgnoreCase(status) ||
                    Appointment.STATUS_RECEIVED.equalsIgnoreCase(status) ||
                    Appointment.STATUS_DIAGNOSING.equalsIgnoreCase(status) ||
                    Appointment.STATUS_REPAIRING.equalsIgnoreCase(status)) {
                pendingRepairsCount++;
            }
        }

        // Display Revenue
        if (tvRevenueValue != null) {
            if (totalRevenue >= 1000) {
                double inThousands = totalRevenue / 1000.0;
                if (inThousands == (long) inThousands) {
                    tvRevenueValue.setText(String.format(Locale.US, "Rs. %dK", (long) inThousands));
                } else {
                    tvRevenueValue.setText(String.format(Locale.US, "Rs. %.1fK", inThousands));
                }
            } else {
                tvRevenueValue.setText(String.format(Locale.US, "Rs. %,.0f", totalRevenue));
            }
        }

        // Display Total Repairs
        if (tvTotalRepairsValue != null) {
            tvTotalRepairsValue.setText(String.valueOf(totalRepairsCount));
        }

        // Display Pending Appointments
        if (tvPendingApptsValue != null) {
            tvPendingApptsValue.setText(String.valueOf(pendingRepairsCount));
        }

        // 2. Fetch inventory & calculate Low Stock Alerts dynamically
        List<SparePart> allSpareParts = dbHelper.getAllSpareParts();
        List<SparePart> lowStockParts = new ArrayList<>();

        for (SparePart part : allSpareParts) {
            if (part.getQuantity() <= part.getLowStockThreshold()) {
                lowStockParts.add(part);
            }
        }

        // Fallback: If no items are strictly below threshold, sort by quantity ascending
        if (lowStockParts.isEmpty() && !allSpareParts.isEmpty()) {
            lowStockParts = new ArrayList<>(allSpareParts);
            Collections.sort(lowStockParts, (p1, p2) -> Integer.compare(p1.getQuantity(), p2.getQuantity()));
        }

        // Bind Low Stock Item 1
        if (lowStockParts.size() > 0) {
            SparePart p1 = lowStockParts.get(0);
            if (tvStockItem1Name != null) tvStockItem1Name.setText(p1.getPartName());
            if (tvStockItem1Badge != null) {
                tvStockItem1Badge.setText(p1.getQuantity() + " LEFT");
                tvStockItem1Badge.setTextColor(Color.parseColor("#DC2626"));
                tvStockItem1Badge.setBackgroundResource(R.drawable.bg_badge_red);
            }
        } else {
            if (tvStockItem1Name != null) tvStockItem1Name.setText("All Spare Parts In Stock");
            if (tvStockItem1Badge != null) {
                tvStockItem1Badge.setText("OK");
                tvStockItem1Badge.setTextColor(Color.parseColor("#16A34A"));
                tvStockItem1Badge.setBackgroundResource(R.drawable.bg_badge_green);
            }
        }

        // Bind Low Stock Item 2
        if (lowStockParts.size() > 1) {
            SparePart p2 = lowStockParts.get(1);
            if (tvStockItem2Name != null) tvStockItem2Name.setText(p2.getPartName());
            if (tvStockItem2Badge != null) {
                tvStockItem2Badge.setText(p2.getQuantity() + " LEFT");
                tvStockItem2Badge.setTextColor(Color.parseColor("#DC2626"));
                tvStockItem2Badge.setBackgroundResource(R.drawable.bg_badge_red);
            }
        } else {
            if (tvStockItem2Name != null) tvStockItem2Name.setText("Inventory Healthy");
            if (tvStockItem2Badge != null) {
                tvStockItem2Badge.setText("GOOD");
                tvStockItem2Badge.setTextColor(Color.parseColor("#16A34A"));
                tvStockItem2Badge.setBackgroundResource(R.drawable.bg_badge_green);
            }
        }
    }

    private void setupClickListeners() {
        if (btnSettings != null) {
            btnSettings.setOnClickListener(v -> showLogoutConfirmationDialog());
        }

        if (navAdminHome != null) {
            navAdminHome.setOnClickListener(v ->
                    Toast.makeText(AdminDashboardActivity.this, "Admin Dashboard Home", Toast.LENGTH_SHORT).show()
            );
        }

        if (navAdminRepairs != null) {
            navAdminRepairs.setOnClickListener(v ->
                    startActivity(new Intent(AdminDashboardActivity.this, InventoryManagementActivity.class))
            );
        }

        if (tvStockItem1Name != null && tvStockItem1Name.getParent() instanceof View) {
            ((View) tvStockItem1Name.getParent()).setOnClickListener(v ->
                    startActivity(new Intent(AdminDashboardActivity.this, InventoryManagementActivity.class))
            );
        }

        if (tvPendingApptsValue != null && tvPendingApptsValue.getParent() instanceof View) {
            ((View) tvPendingApptsValue.getParent()).setOnClickListener(v ->
                    startActivity(new Intent(AdminDashboardActivity.this, ManagerAppointmentsActivity.class))
            );
        }

        if (cardInventoryManagement != null) {
            cardInventoryManagement.setOnClickListener(v ->
                    startActivity(new Intent(AdminDashboardActivity.this, InventoryManagementActivity.class))
            );
        }

        if (navAdminStaff != null) {
            navAdminStaff.setOnClickListener(v ->
                    startActivity(new Intent(AdminDashboardActivity.this, com.example.techfixv1.technician.TechnicianDashboardActivity.class))
            );
        }

        if (navAdminMore != null) {
            navAdminMore.setOnClickListener(v -> showLogoutConfirmationDialog());
        }
    }

    private void showLogoutConfirmationDialog() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Logout", (dialog, which) -> {
                    com.example.techfixv1.utils.SessionManager.clearSession(AdminDashboardActivity.this);
                    Intent intent = new Intent(AdminDashboardActivity.this, com.example.techfixv1.activities.MainActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void showExitConfirmationDialog() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Exit Application")
                .setMessage("Are you sure you want to close the app?")
                .setPositiveButton("Yes", (dialog, which) -> finishAffinity())
                .setNegativeButton("No", (dialog, which) -> dialog.dismiss())
                .show();
    }
}
