package com.example.techfixv1.technician;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.techfixv1.R;
import com.example.techfixv1.database.DatabaseHelper;
import com.example.techfixv1.models.Appointment;

import android.text.TextUtils;

import java.util.ArrayList;
import java.util.List;

public class TechnicianDashboardActivity extends AppCompatActivity {

    public static final String EXTRA_APPOINTMENT_ID = "EXTRA_APPOINTMENT_ID";
    public static final String EXTRA_TECHNICIAN_ID = "EXTRA_TECHNICIAN_ID";

    private ImageButton btnBackTech;
    private TextView tvTechJobCount, tvTechEmptyState;
    private RecyclerView rvTechJobs;
    private Button chipTechAll, chipTechConfirmed, chipTechReceived, chipTechDiagnosing, chipTechRepairing, chipTechFixed;
    private View navTechJobs, navTechProfile, navTechLogout;

    private DatabaseHelper dbHelper;
    private TechJobsAdapter adapter;
    private String currentTechId = null;
    private String selectedStatusFilter = "ALL";
    private List<Appointment> rawJobs = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_technician_dashboard);
        com.example.techfixv1.utils.WindowInsetsHelper.applyEdgeToEdge(this, findViewById(R.id.tech_dashboard_root));

        dbHelper = new DatabaseHelper(this);

        if (getIntent() != null) {
            if (getIntent().hasExtra(EXTRA_TECHNICIAN_ID)) {
                currentTechId = getIntent().getStringExtra(EXTRA_TECHNICIAN_ID);
            } else if (getIntent().hasExtra("USER_EMAIL")) {
                currentTechId = getIntent().getStringExtra("USER_EMAIL");
            }
        }

        if (TextUtils.isEmpty(currentTechId)) {
            com.example.techfixv1.models.User loggedUser = com.example.techfixv1.utils.SessionManager.getCurrentUser(this);
            if (loggedUser != null) {
                currentTechId = loggedUser.getUserId() != null && !loggedUser.getUserId().isEmpty() ? loggedUser.getUserId() : loggedUser.getEmail();
            }
        }

        initViews();
        setupRecyclerView();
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
        loadAssignedJobs();
    }

    private void initViews() {
        btnBackTech = findViewById(R.id.btnBackTech);
        tvTechJobCount = findViewById(R.id.tvTechJobCount);
        tvTechEmptyState = findViewById(R.id.tvTechEmptyState);
        rvTechJobs = findViewById(R.id.rvTechJobs);

        chipTechAll = findViewById(R.id.chipTechAll);
        chipTechConfirmed = findViewById(R.id.chipTechConfirmed);
        chipTechReceived = findViewById(R.id.chipTechReceived);
        chipTechDiagnosing = findViewById(R.id.chipTechDiagnosing);
        chipTechRepairing = findViewById(R.id.chipTechRepairing);
        chipTechFixed = findViewById(R.id.chipTechFixed);

        navTechJobs = findViewById(R.id.navTechJobs);
        navTechProfile = findViewById(R.id.navTechProfile);
        navTechLogout = findViewById(R.id.navTechLogout);
    }

    private void setupRecyclerView() {
        rvTechJobs.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TechJobsAdapter(appointment -> {
            Intent intent = new Intent(TechnicianDashboardActivity.this, TechnicianRepairActivity.class);
            intent.putExtra(EXTRA_APPOINTMENT_ID, appointment.getAppointmentId());
            startActivity(intent);
        });
        rvTechJobs.setAdapter(adapter);
    }

    private void setupClickListeners() {
        if (btnBackTech != null) {
            btnBackTech.setOnClickListener(v -> showExitConfirmationDialog());
        }

        if (navTechJobs != null) {
            navTechJobs.setOnClickListener(v -> loadAssignedJobs());
        }

        if (navTechProfile != null) {
            navTechProfile.setOnClickListener(v ->
                    startActivity(new Intent(TechnicianDashboardActivity.this, com.example.techfixv1.customer.ProfileActivity.class))
            );
        }

        if (navTechLogout != null) {
            navTechLogout.setOnClickListener(v -> showLogoutConfirmationDialog());
        }

        Button[] chips = {chipTechAll, chipTechConfirmed, chipTechReceived, chipTechDiagnosing, chipTechRepairing, chipTechFixed};
        String[] statuses = {"ALL", Appointment.STATUS_CONFIRMED, Appointment.STATUS_RECEIVED, Appointment.STATUS_DIAGNOSING, Appointment.STATUS_REPAIRING, Appointment.STATUS_FIXED};

        for (int i = 0; i < chips.length; i++) {
            final int index = i;
            if (chips[i] != null) {
                chips[i].setOnClickListener(v -> selectFilterChip(statuses[index], chips[index], chips));
            }
        }
    }

    private void selectFilterChip(String statusKey, Button activeChip, Button[] allChips) {
        selectedStatusFilter = statusKey;
        for (Button b : allChips) {
            if (b != null) {
                b.setBackgroundResource(R.drawable.bg_button_white_card);
                b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));
                b.setTextColor(Color.parseColor("#475569"));
            }
        }
        if (activeChip != null) {
            activeChip.setBackgroundResource(R.drawable.bg_button_purple);
            activeChip.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#381E72")));
            activeChip.setTextColor(Color.WHITE);
        }
        filterAndApply();
    }

    private void loadAssignedJobs() {
        if (!TextUtils.isEmpty(currentTechId)) {
            rawJobs = dbHelper.getAppointmentsByTechnicianId(currentTechId);
        } else {
            rawJobs = new ArrayList<>();
        }
        filterAndApply();
    }

    private void filterAndApply() {
        List<Appointment> filtered = new ArrayList<>();
        if ("ALL".equalsIgnoreCase(selectedStatusFilter)) {
            filtered.addAll(rawJobs);
        } else {
            for (Appointment appt : rawJobs) {
                if (appt.getStatus() != null && appt.getStatus().equalsIgnoreCase(selectedStatusFilter)) {
                    filtered.add(appt);
                }
            }
        }

        adapter.setAppointments(filtered);
        if (tvTechJobCount != null) {
            tvTechJobCount.setText("Showing " + filtered.size() + " Repair Job" + (filtered.size() == 1 ? "" : "s"));
        }
        if (tvTechEmptyState != null) {
            tvTechEmptyState.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }

    private void showLogoutConfirmationDialog() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Logout", (dialog, which) -> {
                    com.example.techfixv1.utils.SessionManager.clearSession(TechnicianDashboardActivity.this);
                    Intent intent = new Intent(TechnicianDashboardActivity.this, com.example.techfixv1.activities.MainActivity.class);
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

    // Inner Adapter Class
    private static class TechJobsAdapter extends RecyclerView.Adapter<TechJobsAdapter.ViewHolder> {

        interface OnJobClickListener {
            void onJobClick(Appointment appointment);
        }

        private List<Appointment> list = new ArrayList<>();
        private final OnJobClickListener listener;

        TechJobsAdapter(OnJobClickListener listener) {
            this.listener = listener;
        }

        void setAppointments(List<Appointment> list) {
            this.list = list != null ? list : new ArrayList<>();
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_technician_job, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Appointment appt = list.get(position);
            holder.tvJobApptId.setText("APPOINTMENT #" + appt.getAppointmentId());
            holder.tvJobDeviceInfo.setText((appt.getDeviceBrand() != null ? appt.getDeviceBrand() : "") + " "
                    + (appt.getDeviceModel() != null ? appt.getDeviceModel() : "")
                    + " (" + appt.getDeviceType() + ")");
            holder.tvJobProblem.setText("Issue: " + (appt.getProblemDescription() != null ? appt.getProblemDescription() : "No details"));
            holder.tvJobStatusBadge.setText(appt.getStatus() != null ? appt.getStatus() : "Pending");
            holder.tvJobSchedule.setText("Scheduled: " + appt.getPreferredDate() + " (" + appt.getPreferredTime() + ")");

            holder.btnManageRepair.setOnClickListener(v -> {
                if (listener != null) listener.onJobClick(appt);
            });
            holder.itemView.setOnClickListener(v -> {
                if (listener != null) listener.onJobClick(appt);
            });
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvJobApptId, tvJobStatusBadge, tvJobDeviceInfo, tvJobProblem, tvJobSchedule;
            Button btnManageRepair;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvJobApptId = itemView.findViewById(R.id.tvJobApptId);
                tvJobStatusBadge = itemView.findViewById(R.id.tvJobStatusBadge);
                tvJobDeviceInfo = itemView.findViewById(R.id.tvJobDeviceInfo);
                tvJobProblem = itemView.findViewById(R.id.tvJobProblem);
                tvJobSchedule = itemView.findViewById(R.id.tvJobSchedule);
                btnManageRepair = itemView.findViewById(R.id.btnManageRepair);
            }
        }
    }
}
