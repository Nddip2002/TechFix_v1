package com.example.techfixv1.admin;

import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.techfixv1.R;
import com.example.techfixv1.database.DatabaseHelper;
import com.example.techfixv1.database.FirebaseHelper;
import com.example.techfixv1.models.SparePart;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class InventoryManagementActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private Button btnAddPart;
    private Button btnBranchAll, btnBranchColombo, btnBranchGalle;
    private Button chipCategoryAll, chipCategoryScreen, chipCategoryBattery, chipCategorySSD, chipCategoryKeyboard, chipCategoryMotherboard;
    private TextView tvTotalItemsCount, tvLowStockCount, tvEmptyState;
    private RecyclerView rvInventoryParts;

    private InventoryAdapter adapter;
    private DatabaseHelper dbHelper;
    private FirebaseHelper firebaseHelper;

    private String selectedBranch = "ALL";
    private String selectedCategory = "ALL";
    private List<SparePart> rawSparePartList = new ArrayList<>();

    private final String[] categoriesList = {
            "Screen / Display",
            "Battery",
            "SSD / Hard Drive",
            "Keyboard",
            "Motherboard",
            "General"
    };

    private final String[] branchNamesList = {"Colombo 01 Branch", "Galle 02 Branch"};
    private final String[] branchIdsList = {"colombo_01", "galle_02"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_inventory_management);
        com.example.techfixv1.utils.WindowInsetsHelper.applyEdgeToEdge(this, findViewById(R.id.inventory_management_root));

        dbHelper = new DatabaseHelper(this);
        firebaseHelper = new FirebaseHelper();

        initViews();
        setupRecyclerView();
        setupClickListeners();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadSpareParts();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBack);
        btnAddPart = findViewById(R.id.btnAddPart);

        btnBranchAll = findViewById(R.id.btnBranchAll);
        btnBranchColombo = findViewById(R.id.btnBranchColombo);
        btnBranchGalle = findViewById(R.id.btnBranchGalle);

        chipCategoryAll = findViewById(R.id.chipCategoryAll);
        chipCategoryScreen = findViewById(R.id.chipCategoryScreen);
        chipCategoryBattery = findViewById(R.id.chipCategoryBattery);
        chipCategorySSD = findViewById(R.id.chipCategorySSD);
        chipCategoryKeyboard = findViewById(R.id.chipCategoryKeyboard);
        chipCategoryMotherboard = findViewById(R.id.chipCategoryMotherboard);

        tvTotalItemsCount = findViewById(R.id.tvTotalItemsCount);
        tvLowStockCount = findViewById(R.id.tvLowStockCount);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        rvInventoryParts = findViewById(R.id.rvInventoryParts);
    }

    private void setupRecyclerView() {
        rvInventoryParts.setLayoutManager(new LinearLayoutManager(this));
        adapter = new InventoryAdapter(this::showAddOrEditPartDialog);
        rvInventoryParts.setAdapter(adapter);
    }

    private void setupClickListeners() {
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        if (btnAddPart != null) {
            btnAddPart.setOnClickListener(v -> showAddOrEditPartDialog(null));
        }

        // Branch filter tabs
        btnBranchAll.setOnClickListener(v -> selectBranchTab("ALL", btnBranchAll, btnBranchColombo, btnBranchGalle));
        btnBranchColombo.setOnClickListener(v -> selectBranchTab("colombo_01", btnBranchColombo, btnBranchAll, btnBranchGalle));
        btnBranchGalle.setOnClickListener(v -> selectBranchTab("galle_02", btnBranchGalle, btnBranchAll, btnBranchColombo));

        // Category filter chips
        Button[] categoryChips = {
                chipCategoryAll, chipCategoryScreen, chipCategoryBattery,
                chipCategorySSD, chipCategoryKeyboard, chipCategoryMotherboard
        };
        String[] categories = {
                "ALL", "Screen / Display", "Battery",
                "SSD / Hard Drive", "Keyboard", "Motherboard"
        };

        for (int i = 0; i < categoryChips.length; i++) {
            final int index = i;
            if (categoryChips[i] != null) {
                categoryChips[i].setOnClickListener(v -> selectCategoryChip(categories[index], categoryChips[index], categoryChips));
            }
        }
    }

    private void selectBranchTab(String branchId, Button activeBtn, Button inactive1, Button inactive2) {
        selectedBranch = branchId;

        activeBtn.setBackgroundResource(R.drawable.bg_button_purple);
        activeBtn.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#381E72")));
        activeBtn.setTextColor(Color.WHITE);

        inactive1.setBackgroundResource(R.drawable.bg_button_white_card);
        inactive1.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));
        inactive1.setTextColor(Color.parseColor("#94A3B8"));

        inactive2.setBackgroundResource(R.drawable.bg_button_white_card);
        inactive2.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));
        inactive2.setTextColor(Color.parseColor("#94A3B8"));

        loadSpareParts();
    }

    private void selectCategoryChip(String categoryKey, Button activeChip, Button[] allChips) {
        selectedCategory = categoryKey;

        for (Button chip : allChips) {
            if (chip != null) {
                chip.setBackgroundResource(R.drawable.bg_button_white_card);
                chip.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));
                chip.setTextColor(Color.parseColor("#475569"));
            }
        }

        if (activeChip != null) {
            activeChip.setBackgroundResource(R.drawable.bg_button_purple);
            activeChip.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#381E72")));
            activeChip.setTextColor(Color.WHITE);
        }

        filterAndApplyList();
    }

    private void loadSpareParts() {
        rawSparePartList = dbHelper.getSparePartsByBranch(selectedBranch);
        filterAndApplyList();
    }

    private void filterAndApplyList() {
        List<SparePart> filtered = new ArrayList<>();
        int lowStockCounter = 0;

        for (SparePart part : rawSparePartList) {
            if (part.getQuantity() <= part.getLowStockThreshold()) {
                lowStockCounter++;
            }

            if ("ALL".equalsIgnoreCase(selectedCategory)) {
                filtered.add(part);
            } else if (part.getCategory() != null && part.getCategory().equalsIgnoreCase(selectedCategory)) {
                filtered.add(part);
            }
        }

        adapter.setSpareParts(filtered);

        if (tvTotalItemsCount != null) {
            tvTotalItemsCount.setText(filtered.size() + " Item" + (filtered.size() == 1 ? "" : "s"));
        }

        if (tvLowStockCount != null) {
            tvLowStockCount.setText(lowStockCounter + " Item" + (lowStockCounter == 1 ? "" : "s") + " Low");
        }

        if (tvEmptyState != null) {
            tvEmptyState.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }

    private void showAddOrEditPartDialog(SparePart existingPart) {
        boolean isEdit = existingPart != null;
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(isEdit ? "Edit / Restock Spare Part" : "Add New Spare Part");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 20, 40, 20);

        // Part Name
        final EditText etName = new EditText(this);
        etName.setHint("Part Name (e.g. Samsung A54 OLED Screen)");
        etName.setText(isEdit ? existingPart.getPartName() : "");
        layout.addView(etName);

        // Category selection button
        final Button btnCategorySelect = new Button(this);
        final String[] tempCategory = {isEdit ? existingPart.getCategory() : categoriesList[0]};
        btnCategorySelect.setText("Category: " + tempCategory[0]);
        btnCategorySelect.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Select Category")
                    .setItems(categoriesList, (d, which) -> {
                        tempCategory[0] = categoriesList[which];
                        btnCategorySelect.setText("Category: " + tempCategory[0]);
                    })
                    .show();
        });
        layout.addView(btnCategorySelect);

        // Branch selection button
        final Button btnBranchSelect = new Button(this);
        final String[] tempBranchId = {isEdit ? existingPart.getBranchId() : branchIdsList[0]};
        String initialBranchName = "galle_02".equalsIgnoreCase(tempBranchId[0]) ? "Galle 02 Branch" : "Colombo 01 Branch";
        btnBranchSelect.setText("Branch: " + initialBranchName);
        btnBranchSelect.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Select Branch")
                    .setItems(branchNamesList, (d, which) -> {
                        tempBranchId[0] = branchIdsList[which];
                        btnBranchSelect.setText("Branch: " + branchNamesList[which]);
                    })
                    .show();
        });
        layout.addView(btnBranchSelect);

        // Quantity
        final EditText etQuantity = new EditText(this);
        etQuantity.setHint("Stock Quantity (e.g. 15)");
        etQuantity.setInputType(InputType.TYPE_CLASS_NUMBER);
        etQuantity.setText(isEdit ? String.valueOf(existingPart.getQuantity()) : "10");
        layout.addView(etQuantity);

        // Price
        final EditText etPrice = new EditText(this);
        etPrice.setHint("Unit Price LKR (e.g. 7000.00)");
        etPrice.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        etPrice.setText(isEdit ? String.valueOf(existingPart.getPrice()) : "5000.00");
        layout.addView(etPrice);

        // Low Stock Threshold
        final EditText etThreshold = new EditText(this);
        etThreshold.setHint("Low Stock Alert Threshold (e.g. 3)");
        etThreshold.setInputType(InputType.TYPE_CLASS_NUMBER);
        etThreshold.setText(isEdit ? String.valueOf(existingPart.getLowStockThreshold()) : "3");
        layout.addView(etThreshold);

        builder.setView(layout);

        builder.setPositiveButton(isEdit ? "Update Stock" : "Save Part", (dialog, which) -> {
            String name = etName.getText().toString().trim();
            if (TextUtils.isEmpty(name)) {
                Toast.makeText(this, "Part name is required", Toast.LENGTH_SHORT).show();
                return;
            }

            int qty = 0;
            try { qty = Integer.parseInt(etQuantity.getText().toString().trim()); } catch (Exception ignored) {}

            double price = 0.0;
            try { price = Double.parseDouble(etPrice.getText().toString().trim()); } catch (Exception ignored) {}

            int threshold = 3;
            try { threshold = Integer.parseInt(etThreshold.getText().toString().trim()); } catch (Exception ignored) {}

            String partId = isEdit ? existingPart.getPartId() : dbHelper.getNextPartId();
            long now = System.currentTimeMillis();

            SparePart part = new SparePart(
                    partId,
                    tempBranchId[0],
                    name,
                    tempCategory[0],
                    qty,
                    price,
                    threshold,
                    now
            );

            // 1. Save locally in SQLite
            dbHelper.insertOrUpdateSparePart(part);

            // 2. Sync to Cloud Firestore
            firebaseHelper.saveSparePartToCloud(part, null);

            Toast.makeText(this, isEdit ? "Spare Part Updated!" : "New Spare Part Added!", Toast.LENGTH_SHORT).show();
            loadSpareParts();
        });

        if (isEdit) {
            builder.setNegativeButton("Delete Part", (dialog, which) -> {
                new AlertDialog.Builder(this)
                        .setTitle("Confirm Delete")
                        .setMessage("Are you sure you want to delete " + existingPart.getPartName() + "?")
                        .setPositiveButton("Delete", (d, w) -> {
                            dbHelper.deleteSparePart(existingPart.getPartId());
                            firebaseHelper.deleteSparePartFromCloud(existingPart.getPartId(), null);
                            Toast.makeText(this, "Spare part deleted", Toast.LENGTH_SHORT).show();
                            loadSpareParts();
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            });
        }

        builder.setNeutralButton("Cancel", null);
        builder.show();
    }
}
