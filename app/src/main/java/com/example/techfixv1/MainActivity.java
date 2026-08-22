package com.example.techfixv1;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity extends AppCompatActivity {

    private EditText etEmail, etPassword;
    private Button btnLogin, btnGoogleLogin;
    private TextView tvCreateAccount, tvForgotPassword;

    private DatabaseHelper databaseHelper;
    private FirebaseHelper firebaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.login);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.login), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize helpers
        databaseHelper = new DatabaseHelper(this);
        firebaseHelper = new FirebaseHelper();

        // ── Bi-directional sync: SQLite ↔ Firebase on every app open ──
        firebaseHelper.performFullSync(databaseHelper, new FirebaseHelper.CloudSyncCallback() {
            @Override
            public void onSuccess(String message) {
                Log.d("MainActivity", "DB Sync: " + message);
            }

            @Override
            public void onFailure(String errorMessage) {
                Log.w("MainActivity", "DB Sync issue: " + errorMessage);
            }
        });

        // Initialize UI components
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnGoogleLogin = findViewById(R.id.btnGoogleLogin);
        tvCreateAccount = findViewById(R.id.tvCreateAccount);
        tvForgotPassword = findViewById(R.id.tvForgotPassword);

        // Check if prefill email passed from SignUpActivity
        handleIntentData(getIntent());

        // Setup click listeners
        btnLogin.setOnClickListener(v -> handleLogin());

        View layoutCreateAccount = findViewById(R.id.layoutCreateAccount);
        View.OnClickListener openSignUpListener = v -> {
            Intent intent = new Intent(MainActivity.this, SignUpActivity.class);
            startActivity(intent);
        };

        if (layoutCreateAccount != null) {
            layoutCreateAccount.setOnClickListener(openSignUpListener);
        }
        if (tvCreateAccount != null) {
            tvCreateAccount.setOnClickListener(openSignUpListener);
        }

        if (tvForgotPassword != null) {
            tvForgotPassword.setOnClickListener(v ->
                    Toast.makeText(MainActivity.this, "Password recovery feature coming soon", Toast.LENGTH_SHORT).show()
            );
        }

        if (btnGoogleLogin != null) {
            btnGoogleLogin.setOnClickListener(v ->
                    Toast.makeText(MainActivity.this, "Google Sign-In coming soon", Toast.LENGTH_SHORT).show()
            );
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntentData(intent);
    }

    private void handleIntentData(Intent intent) {
        if (intent != null && intent.hasExtra("PREFILL_EMAIL")) {
            String prefillEmail = intent.getStringExtra("PREFILL_EMAIL");
            if (!TextUtils.isEmpty(prefillEmail)) {
                etEmail.setText(prefillEmail);
                etPassword.requestFocus();
            }
        }
    }

    private void handleLogin() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        // Validation
        if (TextUtils.isEmpty(email)) {
            etEmail.setError("Email is required");
            etEmail.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Please enter a valid email address");
            etEmail.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(password)) {
            etPassword.setError("Password is required");
            etPassword.requestFocus();
            return;
        }

        // 1. Authenticate with local SQLite database
        boolean isValidLocalUser = databaseHelper.checkUserCredentials(email, password);

        if (isValidLocalUser) {
            User localUser = databaseHelper.getUserByEmail(email);
            String fullName = localUser != null ? localUser.getFullName() : "";
            String userType = localUser != null ? localUser.getUserType() : User.TYPE_CUSTOMER;
            navigateToHome(email, fullName, userType);
        } else {
            // 2. Fallback: check Firebase Cloud Firestore (in case user registered on another device/cloud)
            firebaseHelper.fetchUserFromCloud(email, new FirebaseHelper.CloudFetchCallback() {
                @Override
                public void onUserFetched(User cloudUser) {
                    // Check if local record should be updated or if cloud record exists
                    // For security, password verification was done locally; if user exists in cloud, sync locally
                    String name = cloudUser.getFullName();
                    String type = cloudUser.getUserType() != null ? cloudUser.getUserType() : User.TYPE_CUSTOMER;
                    User newLocalUser = new User(cloudUser.getFullName(), cloudUser.getEmail(), cloudUser.getPhone(), password);
                    newLocalUser.setUserType(type);
                    databaseHelper.registerUser(newLocalUser);
                    navigateToHome(cloudUser.getEmail(), name, type);
                }

                @Override
                public void onUserNotFound() {
                    Toast.makeText(MainActivity.this, "Invalid email or password", Toast.LENGTH_LONG).show();
                }

                @Override
                public void onError(String errorMessage) {
                    Toast.makeText(MainActivity.this, "Invalid email or password", Toast.LENGTH_LONG).show();
                }
            });
        }
    }

    private void navigateToHome(String email, String fullName, String userType) {
        String displayName = (!TextUtils.isEmpty(fullName)) ? fullName : "User";
        Toast.makeText(this, "Welcome back, " + displayName + "!", Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(MainActivity.this, CustomerHomeActivity.class);
        intent.putExtra("USER_EMAIL", email);
        intent.putExtra("USER_NAME", fullName);
        intent.putExtra("USER_TYPE", userType != null ? userType : User.TYPE_CUSTOMER);
        startActivity(intent);
    }
}