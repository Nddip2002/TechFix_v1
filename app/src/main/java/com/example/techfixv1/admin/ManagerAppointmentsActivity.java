package com.example.techfixv1.admin;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.techfixv1.R;
import com.example.techfixv1.database.DatabaseHelper;
import com.example.techfixv1.models.Appointment;

import java.util.ArrayList;
import java.util.List;

public class ManagerAppointmentsActivity extends AppCompatActivity {

    public static final String EXTRA_APPOINTMENT_ID = "EXTRA_APPOINTMENT_ID";

    private ImageButton btnBack;
    private Button btnBranchAll, btnBranchColombo, btnBranchGalle;
    private Button chipStatusAll, chipStatusPending, chipStatusReceived, chipStatusDiagnosing, chipStatusRepairing, chipStatusReady, chipStatusCompleted;
    private TextView tvAppointmentCount, tvEmptyState;
    private RecyclerView rvManagerAppointments;

    private ManagerAppointmentsAdapter adapter;
    private DatabaseHelper dbHelper;

    private String selectedBranch = "ALL";
    private String selectedStatus = "ALL";
    private List<Appointment> rawAppointmentsList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manager_appointments);
        com.example.techfixv1.utils.WindowInsetsHelper.applyEdgeToEdge(this, findViewById(R.id.manager_appointments_root));

        dbHelper = new DatabaseHelper(this);

        initViews();
        setupRecyclerView();
        setupClickListeners();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAppointments();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBack);

        btnBranchAll = findViewById(R.id.btnBranchAll);
        btnBranchColombo = findViewById(R.id.btnBranchColombo);
        btnBranchGalle = findViewById(R.id.btnBranchGalle);

        chipStatusAll = findViewById(R.id.chipStatusAll);
        chipStatusPending = findViewById(R.id.chipStatusPending);
        chipStatusReceived = findViewById(R.id.chipStatusReceived);
        chipStatusDiagnosing = findViewById(R.id.chipStatusDiagnosing);
        chipStatusRepairing = findViewById(R.id.chipStatusRepairing);
        chipStatusReady = findViewById(R.id.chipStatusReady);
        chipStatusCompleted = findViewById(R.id.chipStatusCompleted);

        tvAppointmentCount = findViewById(R.id.tvAppointmentCount);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        rvManagerAppointments = findViewById(R.id.rvManagerAppointments);
    }

    private void setupRecyclerView() {
        rvManagerAppointments.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ManagerAppointmentsAdapter(appointment -> {
            Intent intent = new Intent(ManagerAppointmentsActivity.this, AppointmentDetailActivity.class);
            intent.putExtra(EXTRA_APPOINTMENT_ID, appointment.getAppointmentId());
            startActivity(intent);
        });
        rvManagerAppointments.setAdapter(adapter);
    }

    private void setupClickListeners() {
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        // Branch filter tabs
        btnBranchAll.setOnClickListener(v -> selectBranchTab("ALL", btnBranchAll, btnBranchColombo, btnBranchGalle));
        btnBranchColombo.setOnClickListener(v -> selectBranchTab("colombo_01", btnBranchColombo, btnBranchAll, btnBranchGalle));
        btnBranchGalle.setOnClickListener(v -> selectBranchTab("galle_02", btnBranchGalle, btnBranchAll, btnBranchColombo));

        // Status filter chips
        Button[] statusChips = {
                chipStatusAll, chipStatusPending, chipStatusReceived,
                chipStatusDiagnosing, chipStatusRepairing, chipStatusReady, chipStatusCompleted
        };
        String[] statuses = {
                "ALL", Appointment.STATUS_PENDING, Appointment.STATUS_RECEIVED,
                Appointment.STATUS_DIAGNOSING, Appointment.STATUS_REPAIRING, Appointment.STATUS_FIXED, Appointment.STATUS_COMPLETED
        };

        for (int i = 0; i < statusChips.length; i++) {
            final int index = i;
            if (statusChips[i] != null) {
                statusChips[i].setOnClickListener(v -> selectStatusChip(statuses[index], statusChips[index], statusChips));
            }
        }
    }

    private void selectBranchTab(String branchId, Button activeBtn, Button inactive1, Button inactive2) {
        selectedBranch = branchId;

        activeBtn.setBackgroundResource(R.drawable.bg_button_navy);
        activeBtn.setTextColor(Color.WHITE);

        inactive1.setBackgroundResource(R.drawable.bg_button_white_card);
        inactive1.setTextColor(Color.parseColor("#94A3B8"));

        inactive2.setBackgroundResource(R.drawable.bg_button_white_card);
        inactive2.setTextColor(Color.parseColor("#94A3B8"));

        loadAppointments();
    }

    private void selectStatusChip(String statusKey, Button activeChip, Button[] allChips) {
        selectedStatus = statusKey;

        for (Button chip : allChips) {
            if (chip != null) {
                chip.setBackgroundResource(R.drawable.bg_button_white_card);
                chip.setTextColor(Color.parseColor("#475569"));
            }
        }

        if (activeChip != null) {
            activeChip.setBackgroundResource(R.drawable.bg_button_orange);
            activeChip.setTextColor(Color.WHITE);
        }

        filterAndApplyList();
    }

    private void loadAppointments() {
        rawAppointmentsList = dbHelper.getAppointmentsByBranch(selectedBranch);
        filterAndApplyList();
    }

    private void filterAndApplyList() {
        List<Appointment> filtered = new ArrayList<>();
        if ("ALL".equalsIgnoreCase(selectedStatus)) {
            filtered.addAll(rawAppointmentsList);
        } else {
            for (Appointment appt : rawAppointmentsList) {
                if (appt.getStatus() != null && appt.getStatus().equalsIgnoreCase(selectedStatus)) {
                    filtered.add(appt);
                }
            }
        }

        adapter.setAppointments(filtered);

        if (tvAppointmentCount != null) {
            tvAppointmentCount.setText("Showing " + filtered.size() + " Request" + (filtered.size() == 1 ? "" : "s"));
        }

        if (tvEmptyState != null) {
            tvEmptyState.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }
}
