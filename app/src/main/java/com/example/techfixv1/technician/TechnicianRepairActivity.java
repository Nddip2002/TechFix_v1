package com.example.techfixv1.technician;

import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.techfixv1.R;
import com.example.techfixv1.database.DatabaseHelper;
import com.example.techfixv1.database.FirebaseHelper;
import com.example.techfixv1.models.Appointment;
import com.example.techfixv1.models.RepairPartUsed;
import com.example.techfixv1.models.SparePart;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.provider.MediaStore;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.techfixv1.models.DeviceImage;
import com.example.techfixv1.utils.ImageKitHelper;

import java.util.UUID;

public class TechnicianRepairActivity extends AppCompatActivity {

    private static final int CAMERA_PERMISSION_CODE = 301;
    private static final int CAMERA_REQUEST_CODE = 302;

    private ImageButton btnBackRepair;
    private TextView tvRepairApptId, tvRepairStatusBadge, tvRepairDeviceInfo, tvRepairProblemDesc;
    private Button btnSetDiagnosing, btnSetRepairing, btnAddPart, btnMarkFixed, btnTakePhoto;
    private Spinner spinnerSpareParts;
    private EditText etPartQty, etLaborFee;
    private TextView tvPartsTotal, tvGrandTotal;
    private LinearLayout containerUsedParts, containerPhotoPreview;
    private ImageView ivFixedPhotoPreview;
    private TextView tvImageKitStatus, tvImageKitUrl;

    private DatabaseHelper dbHelper;
    private FirebaseHelper firebaseHelper;
    private Appointment currentAppointment;
    private List<SparePart> availableSpareParts = new ArrayList<>();
    private List<PartUsageItem> addedParts = new ArrayList<>();

    private double laborFee = 1500.00;
    private String uploadedImageKitUrl = null;

    private static class PartUsageItem {
        SparePart part;
        int qty;

        PartUsageItem(SparePart part, int qty) {
            this.part = part;
            this.qty = qty;
        }

        double getSubtotal() {
            return part.getPrice() * qty;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_technician_repair);
        com.example.techfixv1.utils.WindowInsetsHelper.applyEdgeToEdge(this, findViewById(R.id.tech_repair_root));

        dbHelper = new DatabaseHelper(this);
        firebaseHelper = new FirebaseHelper();

        initViews();
        setupClickListeners();
        loadAppointmentAndParts();
    }

    private void initViews() {
        btnBackRepair = findViewById(R.id.btnBackRepair);
        tvRepairApptId = findViewById(R.id.tvRepairApptId);
        tvRepairStatusBadge = findViewById(R.id.tvRepairStatusBadge);
        tvRepairDeviceInfo = findViewById(R.id.tvRepairDeviceInfo);
        tvRepairProblemDesc = findViewById(R.id.tvRepairProblemDesc);

        btnSetDiagnosing = findViewById(R.id.btnSetDiagnosing);
        btnSetRepairing = findViewById(R.id.btnSetRepairing);

        spinnerSpareParts = findViewById(R.id.spinnerSpareParts);
        etPartQty = findViewById(R.id.etPartQty);
        btnAddPart = findViewById(R.id.btnAddPart);
        containerUsedParts = findViewById(R.id.containerUsedParts);

        btnTakePhoto = findViewById(R.id.btnTakePhoto);
        containerPhotoPreview = findViewById(R.id.containerPhotoPreview);
        ivFixedPhotoPreview = findViewById(R.id.ivFixedPhotoPreview);
        tvImageKitStatus = findViewById(R.id.tvImageKitStatus);
        tvImageKitUrl = findViewById(R.id.tvImageKitUrl);

        etLaborFee = findViewById(R.id.etLaborFee);
        tvPartsTotal = findViewById(R.id.tvPartsTotal);
        tvGrandTotal = findViewById(R.id.tvGrandTotal);
        btnMarkFixed = findViewById(R.id.btnMarkFixed);

        etLaborFee.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                try {
                    laborFee = Double.parseDouble(s.toString().trim());
                } catch (Exception e) {
                    laborFee = 0.0;
                }
                recalculateTotals();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void setupClickListeners() {
        if (btnBackRepair != null) {
            btnBackRepair.setOnClickListener(v -> finish());
        }

        if (btnSetDiagnosing != null) {
            btnSetDiagnosing.setOnClickListener(v -> updateStatus(Appointment.STATUS_DIAGNOSING));
        }

        if (btnSetRepairing != null) {
            btnSetRepairing.setOnClickListener(v -> updateStatus(Appointment.STATUS_REPAIRING));
        }

        if (btnAddPart != null) {
            btnAddPart.setOnClickListener(v -> addSelectedPartToBill());
        }

        if (btnTakePhoto != null) {
            btnTakePhoto.setOnClickListener(v -> checkCameraPermissionAndLaunch());
        }

        if (btnMarkFixed != null) {
            btnMarkFixed.setOnClickListener(v -> finishRepairAndMarkFixed());
        }
    }

    private void checkCameraPermissionAndLaunch() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            launchCamera();
        } else {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION_CODE);
        }
    }

    private void launchCamera() {
        Intent cameraIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        try {
            startActivityForResult(cameraIntent, CAMERA_REQUEST_CODE);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No camera app available on this device", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Error launching camera: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                launchCamera();
            } else {
                Toast.makeText(this, "Camera permission required to capture repaired device photos", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == CAMERA_REQUEST_CODE && resultCode == RESULT_OK && data != null) {
            Bitmap photoBitmap = (Bitmap) data.getExtras().get("data");
            if (photoBitmap != null) {
                uploadPhotoToImageKit(photoBitmap);
            }
        }
    }

    private void uploadPhotoToImageKit(Bitmap photoBitmap) {
        if (containerPhotoPreview != null) {
            containerPhotoPreview.setVisibility(View.VISIBLE);
        }
        if (ivFixedPhotoPreview != null) {
            ivFixedPhotoPreview.setImageBitmap(photoBitmap);
        }
        if (tvImageKitStatus != null) {
            tvImageKitStatus.setText("Uploading to ImageKit.io...");
            tvImageKitStatus.setTextColor(Color.parseColor("#0284C7"));
        }
        if (tvImageKitUrl != null) {
            tvImageKitUrl.setText("Connecting to https://ik.imagekit.io/dlwfqwdtj...");
        }

        String apptId = (currentAppointment != null && currentAppointment.getAppointmentId() != null)
                ? currentAppointment.getAppointmentId() : "01";
        String fileName = "repaired_fixed_" + apptId + "_" + System.currentTimeMillis() + ".jpg";

        ImageKitHelper.uploadImage(photoBitmap, fileName, new ImageKitHelper.UploadCallback() {
            @Override
            public void onSuccess(String imageUrl, String fileId) {
                runOnUiThread(() -> {
                    uploadedImageKitUrl = imageUrl;
                    if (tvImageKitStatus != null) {
                        tvImageKitStatus.setText("Uploaded to ImageKit.io ✓");
                        tvImageKitStatus.setTextColor(Color.parseColor("#16A34A"));
                    }
                    if (tvImageKitUrl != null) {
                        tvImageKitUrl.setText(imageUrl);
                    }
                    Toast.makeText(TechnicianRepairActivity.this, "Repaired device photo uploaded to ImageKit!", Toast.LENGTH_SHORT).show();

                    // Save DeviceImage record
                    if (currentAppointment != null) {
                        DeviceImage deviceImage = new DeviceImage(
                                UUID.randomUUID().toString(),
                                currentAppointment.getAppointmentId(),
                                imageUrl,
                                DeviceImage.TYPE_AFTER,
                                System.currentTimeMillis(),
                                System.currentTimeMillis()
                        );
                        dbHelper.insertDeviceImage(deviceImage);
                        firebaseHelper.saveDeviceImageToCloud(deviceImage, null);
                    }
                });
            }

            @Override
            public void onError(String errorMessage) {
                runOnUiThread(() -> {
                    if (tvImageKitStatus != null) {
                        tvImageKitStatus.setText("ImageKit Upload Failed");
                        tvImageKitStatus.setTextColor(Color.parseColor("#DC2626"));
                    }
                    if (tvImageKitUrl != null) {
                        tvImageKitUrl.setText(errorMessage);
                    }
                    Toast.makeText(TechnicianRepairActivity.this, "Upload failed: " + errorMessage, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void loadAppointmentAndParts() {
        String appointmentId = getIntent().getStringExtra(TechnicianDashboardActivity.EXTRA_APPOINTMENT_ID);
        if (TextUtils.isEmpty(appointmentId)) {
            Toast.makeText(this, "Invalid appointment ID", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        currentAppointment = dbHelper.getAppointmentById(appointmentId);
        if (currentAppointment == null) {
            Toast.makeText(this, "Appointment not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Render Appointment Info
        tvRepairApptId.setText("Appointment #" + currentAppointment.getAppointmentId());
        tvRepairStatusBadge.setText(currentAppointment.getStatus() != null ? currentAppointment.getStatus() : "Received");
        tvRepairDeviceInfo.setText((currentAppointment.getDeviceBrand() != null ? currentAppointment.getDeviceBrand() : "") + " "
                + (currentAppointment.getDeviceModel() != null ? currentAppointment.getDeviceModel() : "")
                + " (" + currentAppointment.getDeviceType() + ")");
        tvRepairProblemDesc.setText("Problem: " + (currentAppointment.getProblemDescription() != null ? currentAppointment.getProblemDescription() : "N/A"));

        // Populate Spinner with Spare Parts
        availableSpareParts = dbHelper.getAllSpareParts();
        if (availableSpareParts.isEmpty()) {
            // Pre-seed some default parts if empty
            availableSpareParts.add(new SparePart("part_sc_a54", "colombo_01", "Samsung A54 OLED Screen", "Screen", 10, 7500.0, 3, System.currentTimeMillis()));
            availableSpareParts.add(new SparePart("part_bat_iphone", "colombo_01", "iPhone 13 Battery (Original)", "Battery", 8, 5500.0, 2, System.currentTimeMillis()));
            availableSpareParts.add(new SparePart("part_charging_port", "colombo_01", "Type-C Charging Port Board", "Port", 15, 2500.0, 4, System.currentTimeMillis()));
        }

        List<String> partOptions = new ArrayList<>();
        for (SparePart p : availableSpareParts) {
            partOptions.add(p.getPartName() + " - Rs." + String.format(Locale.US, "%,.2f", p.getPrice()) + " (Stock: " + p.getQuantity() + ")");
        }
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, partOptions);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSpareParts.setAdapter(spinnerAdapter);

        // Check existing used parts
        List<RepairPartUsed> existingParts = dbHelper.getPartsUsedByAppointmentId(appointmentId);
        for (RepairPartUsed rpu : existingParts) {
            SparePart sp = dbHelper.getSparePartById(rpu.getPartId());
            if (sp != null) {
                addedParts.add(new PartUsageItem(sp, rpu.getQuantityUsed()));
            }
        }
        renderUsedPartsContainer();
        recalculateTotals();
    }

    private void updateStatus(String newStatus) {
        if (currentAppointment == null) return;
        currentAppointment.setStatus(newStatus);
        dbHelper.updateAppointmentStatus(currentAppointment.getAppointmentId(), newStatus);
        firebaseHelper.saveAppointmentToCloud(currentAppointment, null);

        tvRepairStatusBadge.setText(newStatus);
        Toast.makeText(this, "Status updated to " + newStatus, Toast.LENGTH_SHORT).show();
    }

    private void addSelectedPartToBill() {
        int selectedPos = spinnerSpareParts.getSelectedItemPosition();
        if (selectedPos < 0 || selectedPos >= availableSpareParts.size()) {
            Toast.makeText(this, "Select a valid part", Toast.LENGTH_SHORT).show();
            return;
        }

        SparePart selectedPart = availableSpareParts.get(selectedPos);
        int qty = 1;
        try {
            qty = Integer.parseInt(etPartQty.getText().toString().trim());
        } catch (Exception e) {
            qty = 1;
        }

        if (qty <= 0) {
            Toast.makeText(this, "Quantity must be at least 1", Toast.LENGTH_SHORT).show();
            return;
        }

        addedParts.add(new PartUsageItem(selectedPart, qty));
        renderUsedPartsContainer();
        recalculateTotals();
        Toast.makeText(this, selectedPart.getPartName() + " added", Toast.LENGTH_SHORT).show();
    }

    private void renderUsedPartsContainer() {
        containerUsedParts.removeAllViews();
        if (addedParts.isEmpty()) {
            TextView tvEmpty = new TextView(this);
            tvEmpty.setText("No parts added yet.");
            tvEmpty.setTextColor(Color.parseColor("#94A3B8"));
            tvEmpty.setTextSize(12);
            containerUsedParts.addView(tvEmpty);
            return;
        }

        for (int i = 0; i < addedParts.size(); i++) {
            PartUsageItem item = addedParts.get(i);
            final int index = i;

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, 8, 0, 8);

            TextView tvInfo = new TextView(this);
            tvInfo.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));
            tvInfo.setText(item.part.getPartName() + " x" + item.qty + " (Rs. " + String.format(Locale.US, "%,.2f", item.getSubtotal()) + ")");
            tvInfo.setTextColor(Color.parseColor("#1E293B"));
            tvInfo.setTextSize(12);

            TextView tvRemove = new TextView(this);
            tvRemove.setText("✕ Remove");
            tvRemove.setTextColor(Color.parseColor("#EF4444"));
            tvRemove.setTextSize(12);
            tvRemove.setPadding(12, 0, 0, 0);
            tvRemove.setOnClickListener(v -> {
                addedParts.remove(index);
                renderUsedPartsContainer();
                recalculateTotals();
            });

            row.addView(tvInfo);
            row.addView(tvRemove);
            containerUsedParts.addView(row);
        }
    }

    private void recalculateTotals() {
        double partsTotal = 0.0;
        for (PartUsageItem item : addedParts) {
            partsTotal += item.getSubtotal();
        }

        tvPartsTotal.setText(String.format(Locale.US, "Rs. %,.2f", partsTotal));

        double grandTotal = partsTotal + laborFee;
        tvGrandTotal.setText(String.format(Locale.US, "Rs. %,.2f", grandTotal));
    }

    private void finishRepairAndMarkFixed() {
        if (currentAppointment == null) return;

        double partsTotal = 0.0;
        long now = System.currentTimeMillis();

        // Save RepairPartUsed records and deduct stock
        for (PartUsageItem item : addedParts) {
            partsTotal += item.getSubtotal();

            RepairPartUsed rpu = new RepairPartUsed(
                    UUID.randomUUID().toString(),
                    currentAppointment.getAppointmentId(),
                    item.part.getPartId(),
                    item.qty,
                    now
            );
            dbHelper.insertRepairPartUsed(rpu);
            dbHelper.deductSparePartStock(item.part.getPartId(), item.qty);
        }

        double grandTotal = partsTotal + laborFee;

        // Update Appointment status to Fixed and set final cost
        currentAppointment.setStatus(Appointment.STATUS_FIXED);
        currentAppointment.setRepairCost(grandTotal);
        currentAppointment.setLastModified(now);

        dbHelper.updateAppointmentStatusAndCost(currentAppointment.getAppointmentId(), Appointment.STATUS_FIXED, grandTotal);
        firebaseHelper.saveAppointmentToCloud(currentAppointment, null);

        tvRepairStatusBadge.setText(Appointment.STATUS_FIXED);
        Toast.makeText(this, "Repair completed! Appointment marked as FIXED with total Rs. " + String.format(Locale.US, "%,.2f", grandTotal), Toast.LENGTH_LONG).show();

        finish();
    }
}
