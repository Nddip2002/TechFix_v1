package com.example.techfixv1.admin;

import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.techfixv1.R;
import com.example.techfixv1.database.DatabaseHelper;
import com.example.techfixv1.database.FirebaseHelper;
import com.example.techfixv1.models.Appointment;
import com.example.techfixv1.models.Technician;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AppointmentDetailActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private TextView tvDetailTitle, tvDetailSubtitle;
    private TextView tvDetailAppointmentId, tvDetailStatusBadge, tvDetailCreatedDate;
    private TextView tvDetailDeviceType, tvDetailDeviceBrand, tvDetailDeviceModel;
    private TextView tvDetailUserId, tvDetailBranch, tvDetailSchedule;
    private TextView tvDetailProblemDesc;

    private LinearLayout btnSelectTechnician, btnSelectStatus;
    private TextView tvSelectedTechnician, tvSelectedStatus;
    private Button btnSaveAppointment;

    private DatabaseHelper dbHelper;
    private FirebaseHelper firebaseHelper;
    private Appointment currentAppointment;
    private List<com.example.techfixv1.models.User> technicianUserList;

    private String selectedTechId = null;
    private String selectedTechName = "Unassigned";
    private String selectedStatus = Appointment.STATUS_PENDING;

    private final String[] availableStatuses = {
            Appointment.STATUS_PENDING,
            Appointment.STATUS_CONFIRMED,
            Appointment.STATUS_RECEIVED,
            Appointment.STATUS_DIAGNOSING,
            Appointment.STATUS_REPAIRING,
            Appointment.STATUS_FIXED,
            Appointment.STATUS_PAID,
            Appointment.STATUS_COMPLETED
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_appointment_detail);
        com.example.techfixv1.utils.WindowInsetsHelper.applyEdgeToEdge(this, findViewById(R.id.appointment_detail_root));

        dbHelper = new DatabaseHelper(this);
        firebaseHelper = new FirebaseHelper();

        initViews();
        setupClickListeners();
        loadAppointmentDetails();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBack);
        tvDetailTitle = findViewById(R.id.tvDetailTitle);
        tvDetailSubtitle = findViewById(R.id.tvDetailSubtitle);

        tvDetailAppointmentId = findViewById(R.id.tvDetailAppointmentId);
        tvDetailStatusBadge = findViewById(R.id.tvDetailStatusBadge);
        tvDetailCreatedDate = findViewById(R.id.tvDetailCreatedDate);

        tvDetailDeviceType = findViewById(R.id.tvDetailDeviceType);
        tvDetailDeviceBrand = findViewById(R.id.tvDetailDeviceBrand);
        tvDetailDeviceModel = findViewById(R.id.tvDetailDeviceModel);

        tvDetailUserId = findViewById(R.id.tvDetailUserId);
        tvDetailBranch = findViewById(R.id.tvDetailBranch);
        tvDetailSchedule = findViewById(R.id.tvDetailSchedule);

        tvDetailProblemDesc = findViewById(R.id.tvDetailProblemDesc);

        btnSelectTechnician = findViewById(R.id.btnSelectTechnician);
        btnSelectStatus = findViewById(R.id.btnSelectStatus);
        tvSelectedTechnician = findViewById(R.id.tvSelectedTechnician);
        tvSelectedStatus = findViewById(R.id.tvSelectedStatus);

        btnSaveAppointment = findViewById(R.id.btnSaveAppointment);
    }

    private void setupClickListeners() {
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        if (btnSelectTechnician != null) {
            btnSelectTechnician.setOnClickListener(v -> showTechnicianSelectionDialog());
        }

        if (btnSelectStatus != null) {
            btnSelectStatus.setOnClickListener(v -> showStatusSelectionDialog());
        }

        if (btnSaveAppointment != null) {
            btnSaveAppointment.setOnClickListener(v -> saveAppointmentChanges());
        }
    }

    private void loadAppointmentDetails() {
        String appointmentId = getIntent().getStringExtra(ManagerAppointmentsActivity.EXTRA_APPOINTMENT_ID);
        if (TextUtils.isEmpty(appointmentId)) {
            Toast.makeText(this, "Invalid Appointment ID", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        currentAppointment = dbHelper.getAppointmentById(appointmentId);
        if (currentAppointment == null) {
            Toast.makeText(this, "Appointment not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Populate Views
        tvDetailAppointmentId.setText("APPOINTMENT #" + currentAppointment.getAppointmentId());
        selectedStatus = currentAppointment.getStatus() != null ? currentAppointment.getStatus() : Appointment.STATUS_APPOINTMENT;
        tvDetailStatusBadge.setText(selectedStatus);
        tvSelectedStatus.setText(selectedStatus);

        // Style status badge
        if (Appointment.STATUS_APPOINTMENT.equalsIgnoreCase(selectedStatus)) {
            tvDetailStatusBadge.setTextColor(Color.parseColor("#D97706"));
            tvDetailStatusBadge.setBackgroundColor(Color.parseColor("#FEF3C7"));
        } else if (Appointment.STATUS_COMPLETED.equalsIgnoreCase(selectedStatus) || Appointment.STATUS_FIXED.equalsIgnoreCase(selectedStatus) || Appointment.STATUS_PAID.equalsIgnoreCase(selectedStatus)) {
            tvDetailStatusBadge.setTextColor(Color.parseColor("#16A34A"));
            tvDetailStatusBadge.setBackgroundColor(Color.parseColor("#DCFCE7"));
        } else if (Appointment.STATUS_REPAIRING.equalsIgnoreCase(selectedStatus) || Appointment.STATUS_DIAGNOSING.equalsIgnoreCase(selectedStatus)) {
            tvDetailStatusBadge.setTextColor(Color.parseColor("#2563EB"));
            tvDetailStatusBadge.setBackgroundColor(Color.parseColor("#DBEAFE"));
        } else {
            tvDetailStatusBadge.setTextColor(Color.parseColor("#475569"));
            tvDetailStatusBadge.setBackgroundColor(Color.parseColor("#F1F5F9"));
        }

        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US);
        tvDetailCreatedDate.setText("Created on: " + sdf.format(new Date(currentAppointment.getCreatedAt())));

        tvDetailDeviceType.setText(currentAppointment.getDeviceType() != null ? currentAppointment.getDeviceType() : "Mobile Phone");
        tvDetailDeviceBrand.setText(currentAppointment.getDeviceBrand() != null ? currentAppointment.getDeviceBrand() : "Brand");
        tvDetailDeviceModel.setText(currentAppointment.getDeviceModel() != null ? currentAppointment.getDeviceModel() : "Standard Model");

        tvDetailUserId.setText(currentAppointment.getUserId() != null ? currentAppointment.getUserId() : "usr_kasun_01");

        String branchName = "Colombo 01 Branch";
        if ("galle_02".equalsIgnoreCase(currentAppointment.getBranchId())) {
            branchName = "Galle 02 Branch";
        }
        tvDetailBranch.setText(branchName);

        String date = currentAppointment.getPreferredDate() != null ? currentAppointment.getPreferredDate() : "Date TBD";
        String time = currentAppointment.getPreferredTime() != null ? currentAppointment.getPreferredTime() : "Time TBD";
        tvDetailSchedule.setText(date + " at " + time);

        tvDetailProblemDesc.setText(currentAppointment.getProblemDescription() != null ? currentAppointment.getProblemDescription() : "No additional description provided.");

        // Load Technicians from Users Table
        technicianUserList = dbHelper.getTechniciansFromUsersTable();
        selectedTechId = currentAppointment.getTechnicianId();
        if (!TextUtils.isEmpty(selectedTechId) && technicianUserList != null) {
            for (com.example.techfixv1.models.User techUser : technicianUserList) {
                if (selectedTechId.equalsIgnoreCase(techUser.getUserId()) || selectedTechId.equalsIgnoreCase(techUser.getEmail())) {
                    selectedTechName = techUser.getFullName() != null && !techUser.getFullName().isEmpty() ? techUser.getFullName() : techUser.getEmail();
                    break;
                }
            }
        }
        tvSelectedTechnician.setText(selectedTechName != null ? selectedTechName : "Unassigned");
    }

    private void showTechnicianSelectionDialog() {
        if (technicianUserList == null || technicianUserList.isEmpty()) {
            Toast.makeText(this, "No technicians available in Users database", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] techNames = new String[technicianUserList.size() + 1];
        techNames[0] = "Unassigned (None)";
        for (int i = 0; i < technicianUserList.size(); i++) {
            com.example.techfixv1.models.User u = technicianUserList.get(i);
            String name = u.getFullName() != null && !u.getFullName().isEmpty() ? u.getFullName() : u.getEmail();
            techNames[i + 1] = name + " (" + u.getEmail() + ")";
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Assign Technician (From Users Table)");
        builder.setItems(techNames, (dialog, which) -> {
            if (which == 0) {
                selectedTechId = null;
                selectedTechName = "Unassigned";
            } else {
                com.example.techfixv1.models.User selected = technicianUserList.get(which - 1);
                selectedTechId = selected.getUserId() != null && !selected.getUserId().isEmpty() ? selected.getUserId() : selected.getEmail();
                selectedTechName = selected.getFullName() != null && !selected.getFullName().isEmpty() ? selected.getFullName() : selected.getEmail();
            }
            tvSelectedTechnician.setText(selectedTechName);
        });
        builder.show();
    }

    private void showStatusSelectionDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Update Repair Status");
        builder.setItems(availableStatuses, (dialog, which) -> {
            selectedStatus = availableStatuses[which];
            tvSelectedStatus.setText(selectedStatus);
            tvDetailStatusBadge.setText(selectedStatus);

            // Update badge color immediately for visual feedback
            if (Appointment.STATUS_APPOINTMENT.equalsIgnoreCase(selectedStatus)) {
                tvDetailStatusBadge.setTextColor(Color.parseColor("#D97706"));
                tvDetailStatusBadge.setBackgroundColor(Color.parseColor("#FEF3C7"));
            } else if (Appointment.STATUS_COMPLETED.equalsIgnoreCase(selectedStatus) || Appointment.STATUS_FIXED.equalsIgnoreCase(selectedStatus) || Appointment.STATUS_PAID.equalsIgnoreCase(selectedStatus)) {
                tvDetailStatusBadge.setTextColor(Color.parseColor("#16A34A"));
                tvDetailStatusBadge.setBackgroundColor(Color.parseColor("#DCFCE7"));
            } else if (Appointment.STATUS_REPAIRING.equalsIgnoreCase(selectedStatus) || Appointment.STATUS_DIAGNOSING.equalsIgnoreCase(selectedStatus)) {
                tvDetailStatusBadge.setTextColor(Color.parseColor("#2563EB"));
                tvDetailStatusBadge.setBackgroundColor(Color.parseColor("#DBEAFE"));
            } else {
                tvDetailStatusBadge.setTextColor(Color.parseColor("#475569"));
                tvDetailStatusBadge.setBackgroundColor(Color.parseColor("#F1F5F9"));
            }
        });
        builder.show();
    }

    private void saveAppointmentChanges() {
        if (currentAppointment == null) return;

        currentAppointment.setTechnicianId(selectedTechId);
        currentAppointment.setStatus(selectedStatus);
        currentAppointment.setLastModified(System.currentTimeMillis());

        // 1. Save to local SQLite
        boolean sqLiteSuccess = dbHelper.updateAppointmentDetails(currentAppointment);

        // 2. Sync to Cloud Firestore
        firebaseHelper.saveAppointmentToCloud(currentAppointment, null);

        if (sqLiteSuccess) {
            Toast.makeText(this, "Appointment #" + currentAppointment.getAppointmentId() + " updated to " + selectedStatus, Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this, "Failed to update appointment", Toast.LENGTH_SHORT).show();
        }
    }
}
