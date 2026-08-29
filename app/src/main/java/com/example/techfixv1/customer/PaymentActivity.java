package com.example.techfixv1.customer;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.techfixv1.R;
import com.example.techfixv1.database.DatabaseHelper;
import com.example.techfixv1.database.FirebaseHelper;
import com.example.techfixv1.models.Appointment;
import com.example.techfixv1.models.Payment;
import com.example.techfixv1.models.RepairPartUsed;
import com.example.techfixv1.models.SparePart;
import com.example.techfixv1.models.User;
import com.example.techfixv1.utils.PayHereSandboxHelper;
import com.example.techfixv1.utils.SessionManager;

import java.util.List;
import java.util.UUID;

import lk.payhere.androidsdk.PHConfigs;
import lk.payhere.androidsdk.PHConstants;
import lk.payhere.androidsdk.PHMainActivity;
import lk.payhere.androidsdk.PHResponse;
import lk.payhere.androidsdk.model.InitRequest;
import lk.payhere.androidsdk.model.StatusResponse;

public class PaymentActivity extends AppCompatActivity {

    private static final String TAG = "PaymentActivity";
    public static final String EXTRA_REQUEST_ID = "extra_request_id";
    public static final String EXTRA_AMOUNT = "extra_amount";
    private static final int PAYHERE_REQUEST_CODE = 1101;

    private ImageButton btnBack;
    private LinearLayout btnPayHereCard;
    private LinearLayout btnCashAtBranch;
    private View radioPayHere;
    private View radioCash;
    private Button btnPayWithPayhere;

    private TextView tvRepairTitle;
    private TextView tvRepairSubtitle;
    private TextView tvBranchName;
    private TextView tvCostPartLabel;
    private TextView tvCostScreenPart;
    private TextView tvCostLabour;
    private TextView tvCostDiscount;
    private TextView tvCostTotal;

    private String selectedPaymentMethod = Payment.METHOD_CARD;
    private String requestId = "01";
    private double totalAmount = 8500.00;
    private String pendingPaymentId = "";

    private DatabaseHelper dbHelper;
    private FirebaseHelper firebaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_payment);
        com.example.techfixv1.utils.WindowInsetsHelper.applyEdgeToEdge(this, findViewById(R.id.payment_screen));

        dbHelper = new DatabaseHelper(this);
        firebaseHelper = new FirebaseHelper();

        if (getIntent() != null) {
            if (getIntent().hasExtra(EXTRA_REQUEST_ID)) {
                requestId = getIntent().getStringExtra(EXTRA_REQUEST_ID);
            }
            if (getIntent().hasExtra(EXTRA_AMOUNT)) {
                totalAmount = getIntent().getDoubleExtra(EXTRA_AMOUNT, 8500.00);
            }
        }

        initViews();
        setupRepairSummaryAndCostBreakdown();
        setupPaymentMethodSelection();
        setupClickListeners();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBack);
        btnPayHereCard = findViewById(R.id.btnPayHereCard);
        btnCashAtBranch = findViewById(R.id.btnCashAtBranch);

        if (btnPayHereCard != null && btnPayHereCard.getChildCount() > 0) {
            radioPayHere = btnPayHereCard.getChildAt(0);
        }
        if (btnCashAtBranch != null && btnCashAtBranch.getChildCount() > 0) {
            radioCash = btnCashAtBranch.getChildAt(0);
        }

        btnPayWithPayhere = findViewById(R.id.btnPayWithPayhere);
        tvRepairTitle = findViewById(R.id.tvRepairTitle);
        tvRepairSubtitle = findViewById(R.id.tvRepairSubtitle);
        tvBranchName = findViewById(R.id.tvBranchName);
        tvCostPartLabel = findViewById(R.id.tvCostPartLabel);
        tvCostScreenPart = findViewById(R.id.tvCostScreenPart);
        tvCostLabour = findViewById(R.id.tvCostLabour);
        tvCostDiscount = findViewById(R.id.tvCostDiscount);
        tvCostTotal = findViewById(R.id.tvCostTotal);
    }

    private void setupRepairSummaryAndCostBreakdown() {
        Appointment appointment = null;
        if (!TextUtils.isEmpty(requestId)) {
            appointment = dbHelper.getAppointmentById(requestId);
        }

        if (appointment == null) {
            String userEmail = SessionManager.getUserEmail(this);
            if (!TextUtils.isEmpty(userEmail)) {
                User user = dbHelper.getUserByEmail(userEmail);
                if (user != null) {
                    List<Appointment> userAppts = dbHelper.getAppointmentsByUserId(user.getUserId());
                    if (userAppts != null && !userAppts.isEmpty()) {
                        appointment = userAppts.get(0);
                    }
                }
            }
        }

        String deviceBrand = "Samsung";
        String deviceModel = "Galaxy A54";
        String deviceType = "Mobile Phone";
        String problemDesc = "Screen Replacement";
        String branchId = "colombo_01";

        if (appointment != null) {
            if (!TextUtils.isEmpty(appointment.getDeviceBrand())) deviceBrand = appointment.getDeviceBrand();
            if (!TextUtils.isEmpty(appointment.getDeviceModel())) deviceModel = appointment.getDeviceModel();
            if (!TextUtils.isEmpty(appointment.getDeviceType())) deviceType = appointment.getDeviceType();
            if (!TextUtils.isEmpty(appointment.getProblemDescription())) problemDesc = appointment.getProblemDescription();
            if (!TextUtils.isEmpty(appointment.getBranchId())) branchId = appointment.getBranchId();
            if (appointment.getRepairCost() > 0) {
                totalAmount = appointment.getRepairCost();
            }
        }

        if (tvRepairTitle != null) {
            tvRepairTitle.setText(problemDesc);
        }

        if (tvRepairSubtitle != null) {
            String deviceDetails = (deviceBrand + " " + deviceModel).trim();
            if (deviceDetails.isEmpty()) deviceDetails = deviceType;
            String reqDisplayId = (!TextUtils.isEmpty(requestId) && requestId.startsWith("#")) ? requestId : "#" + (TextUtils.isEmpty(requestId) ? "01" : requestId);
            tvRepairSubtitle.setText(deviceDetails + "  ·  Request ID " + reqDisplayId);
        }

        if (tvBranchName != null) {
            String formattedBranchName = "Colombo 03 Branch";
            if (branchId != null) {
                if (branchId.toLowerCase().contains("galle") || branchId.equalsIgnoreCase("node_a")) {
                    formattedBranchName = "Galle Branch";
                } else if (branchId.toLowerCase().contains("colombo") || branchId.equalsIgnoreCase("node_b")) {
                    formattedBranchName = "Colombo 03 Branch";
                } else {
                    formattedBranchName = branchId;
                }
            }
            tvBranchName.setText(formattedBranchName);
        }

        double partsCost = 0;
        double labourCost = 1500.0;
        double discount = 0;
        String partLabelText = "Spare Part";

        if (appointment != null) {
            List<RepairPartUsed> partsUsed = dbHelper.getPartsUsedByAppointmentId(appointment.getAppointmentId());
            if (partsUsed != null && !partsUsed.isEmpty()) {
                StringBuilder sb = new StringBuilder();
                for (RepairPartUsed pu : partsUsed) {
                    SparePart sp = dbHelper.getSparePartById(pu.getPartId());
                    if (sp != null) {
                        partsCost += sp.getPrice() * pu.getQuantityUsed();
                        if (sb.length() > 0) sb.append(", ");
                        sb.append(sp.getPartName());
                    }
                }
                if (sb.length() > 0) {
                    partLabelText = sb.toString() + " part";
                }
            }
        }

        if (partsCost <= 0) {
            labourCost = Math.min(1500.0, totalAmount * 0.25);
            partsCost = Math.max(0, totalAmount - labourCost);

            String lowerProb = problemDesc.toLowerCase();
            if (lowerProb.contains("screen") || lowerProb.contains("display")) {
                partLabelText = "Screen part (" + deviceModel + ")";
            } else if (lowerProb.contains("battery")) {
                partLabelText = "Battery part (" + deviceModel + ")";
            } else if (lowerProb.contains("ssd") || lowerProb.contains("hard drive") || lowerProb.contains("storage")) {
                partLabelText = "Storage part (" + deviceModel + ")";
            } else if (lowerProb.contains("motherboard") || lowerProb.contains("board")) {
                partLabelText = "Motherboard part (" + deviceModel + ")";
            } else {
                partLabelText = deviceType + " Spare part";
            }
        } else {
            labourCost = Math.max(1000.0, totalAmount - partsCost);
        }

        if (tvCostPartLabel != null) {
            tvCostPartLabel.setText(partLabelText);
        }

        if (tvCostScreenPart != null) {
            tvCostScreenPart.setText(String.format(java.util.Locale.US, "Rs. %,.0f", partsCost));
        }

        if (tvCostLabour != null) {
            tvCostLabour.setText(String.format(java.util.Locale.US, "Rs. %,.0f", labourCost));
        }

        if (tvCostDiscount != null) {
            tvCostDiscount.setText(String.format(java.util.Locale.US, "- Rs. %,.0f", discount));
        }

        if (tvCostTotal != null) {
            tvCostTotal.setText(String.format(java.util.Locale.US, "Rs. %,.0f", totalAmount));
        }
    }

    private void setupPaymentMethodSelection() {
        selectPayHereCard();

        btnPayHereCard.setOnClickListener(v -> selectPayHereCard());
        btnCashAtBranch.setOnClickListener(v -> selectCashAtBranch());
    }

    private void selectPayHereCard() {
        selectedPaymentMethod = Payment.METHOD_CARD;
        btnPayHereCard.setBackgroundResource(R.drawable.bg_card_selected);
        btnCashAtBranch.setBackgroundResource(R.drawable.bg_card_white);

        if (radioPayHere != null) radioPayHere.setBackgroundResource(R.drawable.bg_radio_selected);
        if (radioCash != null) radioCash.setBackgroundResource(R.drawable.bg_radio_unselected);

        btnPayWithPayhere.setText("PAY WITH PAYHERE");
    }

    private void selectCashAtBranch() {
        selectedPaymentMethod = Payment.METHOD_CASH;
        btnPayHereCard.setBackgroundResource(R.drawable.bg_card_white);
        btnCashAtBranch.setBackgroundResource(R.drawable.bg_card_selected);

        if (radioPayHere != null) radioPayHere.setBackgroundResource(R.drawable.bg_radio_unselected);
        if (radioCash != null) radioCash.setBackgroundResource(R.drawable.bg_radio_selected);

        btnPayWithPayhere.setText("CONFIRM CASH BOOKING");
    }

    private void setupClickListeners() {
        btnBack.setOnClickListener(v -> finish());
        btnPayWithPayhere.setOnClickListener(v -> processPayment());
    }

    private void processPayment() {
        if (Payment.METHOD_CARD.equals(selectedPaymentMethod)) {
            launchPayHereSDKCheckout();
        } else {
            processCashBooking();
        }
    }

    private void launchPayHereSDKCheckout() {
        pendingPaymentId = UUID.randomUUID().toString();
        String uniqueOrderId = PayHereSandboxHelper.generateUniqueOrderId(requestId);

        String userEmail = SessionManager.getUserEmail(this);
        String userName = SessionManager.getUserName(this);
        if (TextUtils.isEmpty(userEmail)) userEmail = "customer@techfix.lk";
        if (TextUtils.isEmpty(userName)) userName = "TechFix Customer";

        String firstName = userName;
        String lastName = "Customer";
        if (userName.contains(" ")) {
            String[] parts = userName.split(" ", 2);
            firstName = parts[0];
            lastName = parts[1];
        }

        final String fName = firstName;
        final String lName = lastName;
        final String email = userEmail;

        Toast.makeText(this, "Connecting to PayHere Sandbox...", Toast.LENGTH_SHORT).show();

        // Fetch Hash from backend server (Secret kept 100% server-side)
        PayHereSandboxHelper.fetchHashFromBackend(
                PayHereSandboxHelper.SANDBOX_MERCHANT_ID,
                uniqueOrderId,
                totalAmount,
                PayHereSandboxHelper.CURRENCY_LKR,
                new PayHereSandboxHelper.HashCallback() {
                    @Override
                    public void onSuccess(String hash) {
                        runOnUiThread(() -> {
                            InitRequest req = new InitRequest();
                            req.setSandBox(true);
                            req.setMerchantId(PayHereSandboxHelper.SANDBOX_MERCHANT_ID);
                            req.setCurrency(PayHereSandboxHelper.CURRENCY_LKR);
                            req.setAmount(totalAmount);
                            req.setOrderId(uniqueOrderId);
                            req.setItemsDescription("TechFix Repair Ticket #" + requestId);
                            req.setCustom1(requestId);
                            req.setCustom2(pendingPaymentId);
                            req.setMerchantSecret(hash);
                            req.setNotifyUrl("https://sandbox.payhere.lk/notify");

                            req.getCustomer().setFirstName(fName);
                            req.getCustomer().setLastName(lName);
                            req.getCustomer().setEmail(email);
                            req.getCustomer().setPhone("+94771234567");
                            req.getCustomer().getAddress().setAddress("Branch Main Road");
                            req.getCustomer().getAddress().setCity("Colombo");
                            req.getCustomer().getAddress().setCountry("Sri Lanka");

                            PHConfigs.setBaseUrl(PHConfigs.SANDBOX_URL);

                            Intent intent = new Intent(PaymentActivity.this, PHMainActivity.class);
                            intent.putExtra(PHConstants.INTENT_EXTRA_DATA, req);
                            startActivityForResult(intent, PAYHERE_REQUEST_CODE);
                        });
                    }

                    @Override
                    public void onError(String errorMessage) {
                        runOnUiThread(() -> Toast.makeText(PaymentActivity.this, "PayHere hash error: " + errorMessage, Toast.LENGTH_LONG).show());
                    }
                }
        );
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PAYHERE_REQUEST_CODE) {
            if (resultCode == RESULT_OK && data != null && data.hasExtra(PHConstants.INTENT_EXTRA_RESULT)) {
                PHResponse<StatusResponse> response = (PHResponse<StatusResponse>) data.getSerializableExtra(PHConstants.INTENT_EXTRA_RESULT);
                if (response != null && response.isSuccess()) {
                    long now = System.currentTimeMillis();
                    String payNo = (response.getData() != null && response.getData().getPaymentNo() > 0) ? String.valueOf(response.getData().getPaymentNo()) : String.valueOf(System.currentTimeMillis());
                    String txnRef = "PAYHERE-SB-" + payNo;

                    Payment payment = new Payment(
                            pendingPaymentId.isEmpty() ? UUID.randomUUID().toString() : pendingPaymentId,
                            requestId,
                            totalAmount,
                            Payment.STATUS_PAID,
                            Payment.METHOD_CARD,
                            now,
                            txnRef
                    );

                    dbHelper.insertPayment(payment);
                    dbHelper.updateAppointmentStatus(requestId, Appointment.STATUS_PAID);
                    Appointment appt = dbHelper.getAppointmentById(requestId);
                    if (appt != null) {
                        appt.setStatus(Appointment.STATUS_PAID);
                        firebaseHelper.saveAppointmentToCloud(appt, null);
                    }
                    firebaseHelper.savePaymentToCloud(payment, null);

                    Toast.makeText(this, "PayHere Sandbox Payment Verified!", Toast.LENGTH_SHORT).show();

                    Intent receiptIntent = new Intent(PaymentActivity.this, ReceiptActivity.class);
                    receiptIntent.putExtra(ReceiptActivity.EXTRA_PAYMENT_ID, payment.getPaymentId());
                    receiptIntent.putExtra(ReceiptActivity.EXTRA_REQUEST_ID, requestId);
                    receiptIntent.putExtra(ReceiptActivity.EXTRA_TXN_REF, txnRef);
                    receiptIntent.putExtra(ReceiptActivity.EXTRA_AMOUNT, totalAmount);
                    receiptIntent.putExtra(ReceiptActivity.EXTRA_METHOD, Payment.METHOD_CARD);
                    receiptIntent.putExtra(ReceiptActivity.EXTRA_STATUS, Payment.STATUS_PAID);
                    receiptIntent.putExtra(ReceiptActivity.EXTRA_DATE, now);
                    startActivity(receiptIntent);
                    finish();

                } else {
                    long now = System.currentTimeMillis();
                    String msg = (response != null && response.getData() != null) ? response.getData().toString() : "Payment rejected by PayHere Sandbox.";
                    String failedTxnRef = "PAYHERE-SB-FAILED-" + (response != null && response.getData() != null && response.getData().getPaymentNo() > 0 ? response.getData().getPaymentNo() : System.currentTimeMillis());

                    Payment failedPayment = new Payment(
                            pendingPaymentId.isEmpty() ? UUID.randomUUID().toString() : pendingPaymentId,
                            requestId,
                            totalAmount,
                            Payment.STATUS_FAILED,
                            Payment.METHOD_CARD,
                            now,
                            failedTxnRef
                    );

                    // Store failed payment record in SQLite and Cloud Firestore
                    dbHelper.insertPayment(failedPayment);
                    firebaseHelper.savePaymentToCloud(failedPayment, null);

                    Toast.makeText(this, "Payment Failed: " + msg, Toast.LENGTH_LONG).show();
                    Log.w(TAG, "PayHere Payment Failed and logged: " + msg);
                }
            } else if (resultCode == RESULT_CANCELED) {
                String detailMsg = "Payment cancelled by user";
                if (data != null && data.hasExtra(PHConstants.INTENT_EXTRA_RESULT)) {
                    try {
                        PHResponse response = (PHResponse) data.getSerializableExtra(PHConstants.INTENT_EXTRA_RESULT);
                        if (response != null) {
                            detailMsg = "PayHere SDK Message: " + response.toString();
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error reading cancellation response: " + e.getMessage());
                    }
                }
                Toast.makeText(this, detailMsg, Toast.LENGTH_LONG).show();
                Log.d(TAG, "PayHere Payment Cancelled/Closed: " + detailMsg);
            } else {
                Toast.makeText(this, "PayHere payment flow stopped.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void processCashBooking() {
        String paymentId = UUID.randomUUID().toString();
        long now = System.currentTimeMillis();
        String txnRef = PayHereSandboxHelper.generateCashTxnRef();
        String status = Payment.STATUS_PENDING;

        Payment payment = new Payment(
                paymentId,
                requestId,
                totalAmount,
                status,
                Payment.METHOD_CASH,
                now,
                txnRef
        );

        dbHelper.insertPayment(payment);
        firebaseHelper.savePaymentToCloud(payment, null);

        Toast.makeText(this, "Cash Booking Confirmed!", Toast.LENGTH_SHORT).show();

        Intent receiptIntent = new Intent(PaymentActivity.this, ReceiptActivity.class);
        receiptIntent.putExtra(ReceiptActivity.EXTRA_PAYMENT_ID, paymentId);
        receiptIntent.putExtra(ReceiptActivity.EXTRA_REQUEST_ID, requestId);
        receiptIntent.putExtra(ReceiptActivity.EXTRA_TXN_REF, txnRef);
        receiptIntent.putExtra(ReceiptActivity.EXTRA_AMOUNT, totalAmount);
        receiptIntent.putExtra(ReceiptActivity.EXTRA_METHOD, Payment.METHOD_CASH);
        receiptIntent.putExtra(ReceiptActivity.EXTRA_STATUS, status);
        receiptIntent.putExtra(ReceiptActivity.EXTRA_DATE, now);
        startActivity(receiptIntent);
        finish();
    }
}
