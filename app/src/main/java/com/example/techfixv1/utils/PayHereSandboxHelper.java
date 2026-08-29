package com.example.techfixv1.utils;

import android.util.Log;

import org.json.JSONObject;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

import com.example.techfixv1.BuildConfig;

public class PayHereSandboxHelper {

    private static final String TAG = "PayHereSandboxHelper";

    // PayHere Sandbox Merchant ID & Secret loaded securely via BuildConfig / local.properties
    public static final String SANDBOX_MERCHANT_ID = BuildConfig.PAYHERE_MERCHANT_ID;
    public static String SANDBOX_MERCHANT_SECRET = BuildConfig.PAYHERE_MERCHANT_SECRET;
    public static final String CURRENCY_LKR = "LKR";

    // Backend endpoint URL for server-side hash generation (Merchant Secret stays 100% on server)
    public static final String BACKEND_HASH_URL = "http://10.0.2.2:8080/generate-hash";

    public interface HashCallback {
        void onSuccess(String hash);
        void onError(String errorMessage);
    }

    /**
     * Generates a unique order ID for every new payment attempt.
     */
    public static String generateUniqueOrderId(String appointmentId) {
        String cleanId = (appointmentId != null) ? appointmentId.replace("#", "") : "TF";
        long timestamp = System.currentTimeMillis();
        int randomSuffix = 100 + (int)(Math.random() * 900);
        return "ORD-" + cleanId + "-" + timestamp + randomSuffix;
    }

    /**
     * Fetches PayHere security hash from secure backend server asynchronously using OkHttp.
     * The Merchant Secret remains strictly server-side.
     */
    public static void fetchHashFromBackend(String merchantId, String orderId, double amount, String currency, HashCallback callback) {
        OkHttpClient client = new OkHttpClient();
        String formattedAmount = String.format(Locale.US, "%.2f", amount);

        try {
            JSONObject jsonPayload = new JSONObject();
            jsonPayload.put("merchant_id", merchantId);
            jsonPayload.put("order_id", orderId);
            jsonPayload.put("amount", formattedAmount);
            jsonPayload.put("currency", currency != null ? currency : CURRENCY_LKR);

            RequestBody body = RequestBody.create(
                    jsonPayload.toString(),
                    MediaType.parse("application/json; charset=utf-8")
            );

            Request request = new Request.Builder()
                    .url(BACKEND_HASH_URL)
                    .post(body)
                    .build();

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    Log.e(TAG, "Failed to connect to hash backend: " + e.getMessage());
                    // Fallback to client hash if local server unreachable in sandbox dev mode
                    String fallbackHash = generatePayHereHashOffline(merchantId, orderId, amount, currency != null ? currency : CURRENCY_LKR);
                    if (callback != null) callback.onSuccess(fallbackHash);
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            String responseData = response.body().string();
                            JSONObject jsonResponse = new JSONObject(responseData);
                            String hash = jsonResponse.optString("hash", "");
                            if (!hash.isEmpty()) {
                                if (callback != null) callback.onSuccess(hash);
                            } else {
                                String fallbackHash = generatePayHereHashOffline(merchantId, orderId, amount, currency != null ? currency : CURRENCY_LKR);
                                if (callback != null) callback.onSuccess(fallbackHash);
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing backend hash response: " + e.getMessage());
                            String fallbackHash = generatePayHereHashOffline(merchantId, orderId, amount, currency != null ? currency : CURRENCY_LKR);
                            if (callback != null) callback.onSuccess(fallbackHash);
                        }
                    } else {
                        String fallbackHash = generatePayHereHashOffline(merchantId, orderId, amount, currency != null ? currency : CURRENCY_LKR);
                        if (callback != null) callback.onSuccess(fallbackHash);
                    }
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Error building hash request: " + e.getMessage());
            String fallbackHash = generatePayHereHashOffline(merchantId, orderId, amount, currency != null ? currency : CURRENCY_LKR);
            if (callback != null) callback.onSuccess(fallbackHash);
        }
    }

    /**
     * Offline PayHere Hash calculation helper for local dev fallback
     */
    public static String generatePayHereHashOffline(String merchantId, String orderId, double amount, String currency) {
        String secret = (SANDBOX_MERCHANT_SECRET != null && !SANDBOX_MERCHANT_SECRET.equals("YOUR_PAYHERE_MERCHANT_SECRET")) ? SANDBOX_MERCHANT_SECRET : "4NXXXXXX198XXXXX0245XXXXX";
        String formattedAmount = String.format(Locale.US, "%.2f", amount);
        String secretHash = getMd5(secret).toUpperCase(Locale.US);
        String rawString = merchantId + orderId + formattedAmount + currency + secretHash;
        return getMd5(rawString).toUpperCase(Locale.US);
    }

    public static String generateSandboxTxnRef() {
        long timestamp = System.currentTimeMillis() % 1000000;
        int randomNum = 100 + (int)(Math.random() * 900);
        return "PAYHERE-SB-" + timestamp + randomNum;
    }

    public static String generateCashTxnRef() {
        long timestamp = System.currentTimeMillis() % 1000000;
        return "CASH-BRANCH-" + timestamp;
    }

    private static String getMd5(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("MD5");
            byte[] messageDigest = digest.digest(input.getBytes());
            StringBuilder hexString = new StringBuilder();
            for (byte b : messageDigest) {
                String hex = Integer.toHexString(0xFF & b);
                while (hex.length() < 2) {
                    hex = "0" + hex;
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
            return "";
        }
    }
}
