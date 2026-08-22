package com.example.techfixv1;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Calendar;

public class CustomerHomeActivity extends AppCompatActivity {

    private ImageButton btnBack, btnNotification;
    private TextView tvGreeting, tvUserName;
    private Button btnNewRepairRequest;
    private View cardTrackRepair, cardMyBookings, cardHistory;
    private View cardRepair1, cardRepair2, tvSeeAllRepairs, tvChangeBranch;
    private View navHome, navServices, navBookings, navHistory, navProfile;

    private DatabaseHelper databaseHelper;
    private String userEmail, userName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.home_cus);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.cus_home), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        databaseHelper = new DatabaseHelper(this);

        // Bind Views
        btnBack = findViewById(R.id.btnBack);
        btnNotification = findViewById(R.id.btnNotification);
        tvGreeting = findViewById(R.id.tvGreeting);
        tvUserName = findViewById(R.id.tvUserName);
        btnNewRepairRequest = findViewById(R.id.btnNewRepairRequest);
        cardTrackRepair = findViewById(R.id.cardTrackRepair);
        cardMyBookings = findViewById(R.id.cardMyBookings);
        cardHistory = findViewById(R.id.cardHistory);
        cardRepair1 = findViewById(R.id.cardRepair1);
        cardRepair2 = findViewById(R.id.cardRepair2);
        tvSeeAllRepairs = findViewById(R.id.tvSeeAllRepairs);
        tvChangeBranch = findViewById(R.id.tvChangeBranch);

        navHome = findViewById(R.id.navHome);
        navServices = findViewById(R.id.navServices);
        navBookings = findViewById(R.id.navBookings);
        navHistory = findViewById(R.id.navHistory);
        navProfile = findViewById(R.id.navProfile);

        // Get passed user details
        Intent intent = getIntent();
        if (intent != null) {
            userEmail = intent.getStringExtra("USER_EMAIL");
            userName = intent.getStringExtra("USER_NAME");
        }

        // If userName is empty but userEmail exists, query SQLite database
        if (TextUtils.isEmpty(userName) && !TextUtils.isEmpty(userEmail)) {
            userName = databaseHelper.getUserFullName(userEmail);
        }

        // Display user's name
        if (!TextUtils.isEmpty(userName)) {
            tvUserName.setText(userName.toUpperCase());
        } else {
            tvUserName.setText("KASUN PERERA");
        }

        // Dynamic time-of-day greeting
        tvGreeting.setText(getTimeOfDayGreeting());

        // Click Listeners
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        if (btnNotification != null) {
            btnNotification.setOnClickListener(v ->
                    Toast.makeText(CustomerHomeActivity.this, "No new notifications", Toast.LENGTH_SHORT).show()
            );
        }

        if (btnNewRepairRequest != null) {
            btnNewRepairRequest.setOnClickListener(v ->
                    Toast.makeText(CustomerHomeActivity.this, "New Repair Request", Toast.LENGTH_SHORT).show()
            );
        }

        if (cardTrackRepair != null) {
            cardTrackRepair.setOnClickListener(v ->
                    Toast.makeText(CustomerHomeActivity.this, "Track Repair: iPhone 13 (#TF-2201)", Toast.LENGTH_SHORT).show()
            );
        }

        if (cardMyBookings != null) {
            cardMyBookings.setOnClickListener(v ->
                    Toast.makeText(CustomerHomeActivity.this, "Opening My Bookings", Toast.LENGTH_SHORT).show()
            );
        }

        if (cardHistory != null) {
            cardHistory.setOnClickListener(v ->
                    Toast.makeText(CustomerHomeActivity.this, "Opening Repair History", Toast.LENGTH_SHORT).show()
            );
        }

        if (tvChangeBranch != null) {
            tvChangeBranch.setOnClickListener(v ->
                    Toast.makeText(CustomerHomeActivity.this, "Select Nearest Branch", Toast.LENGTH_SHORT).show()
            );
        }

        if (tvSeeAllRepairs != null) {
            tvSeeAllRepairs.setOnClickListener(v ->
                    Toast.makeText(CustomerHomeActivity.this, "All Ongoing Repairs", Toast.LENGTH_SHORT).show()
            );
        }

        // Bottom navigation listeners
        setupBottomNav();
    }

    private String getTimeOfDayGreeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour >= 4 && hour < 12) {
            return "GOOD MORNING";
        } else if (hour >= 12 && hour < 17) {
            return "GOOD AFTERNOON";
        } else {
            return "GOOD EVENING";
        }
    }

    private void setupBottomNav() {
        if (navHome != null) {
            navHome.setOnClickListener(v ->
                    Toast.makeText(CustomerHomeActivity.this, "Home", Toast.LENGTH_SHORT).show()
            );
        }
        if (navServices != null) {
            navServices.setOnClickListener(v ->
                    Toast.makeText(CustomerHomeActivity.this, "Services", Toast.LENGTH_SHORT).show()
            );
        }
        if (navBookings != null) {
            navBookings.setOnClickListener(v ->
                    Toast.makeText(CustomerHomeActivity.this, "Bookings", Toast.LENGTH_SHORT).show()
            );
        }
        if (navHistory != null) {
            navHistory.setOnClickListener(v ->
                    Toast.makeText(CustomerHomeActivity.this, "History", Toast.LENGTH_SHORT).show()
            );
        }
        if (navProfile != null) {
            navProfile.setOnClickListener(v ->
                    Toast.makeText(CustomerHomeActivity.this, "User Profile: " + tvUserName.getText(), Toast.LENGTH_SHORT).show()
            );
        }
    }
}
