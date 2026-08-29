package com.example.techfixv1.utils;

import android.graphics.Bitmap;
import android.util.Base64;
import android.util.Log;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.example.techfixv1.BuildConfig;

public class ImageKitHelper {

    private static final String TAG = "ImageKitHelper";

    public static final String PUBLIC_KEY = BuildConfig.IMAGEKIT_PUBLIC_KEY;
    public static final String PRIVATE_KEY = BuildConfig.IMAGEKIT_PRIVATE_KEY;
    public static final String URL_ENDPOINT = "https://ik.imagekit.io/dlwfqwdtj";
    public static final String UPLOAD_API_URL = "https://upload.imagekit.io/api/v1/files/upload";

    public interface UploadCallback {
        void onSuccess(String imageUrl, String fileId);
        void onError(String errorMessage);
    }

    private static final ExecutorService executor = Executors.newSingleThreadExecutor();

    public static void uploadImage(Bitmap bitmap, String fileName, UploadCallback callback) {
        executor.execute(() -> {
            try {
                if (bitmap == null) {
                    if (callback != null) callback.onError("Invalid photo bitmap");
                    return;
                }

                // Compress bitmap to JPEG byte array
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, baos);
                byte[] imageBytes = baos.toByteArray();
                String base64Image = Base64.encodeToString(imageBytes, Base64.NO_WRAP);

                // Prepare Basic Auth Header using Private Key
                String authString = PRIVATE_KEY + ":";
                String authHeader = "Basic " + Base64.encodeToString(authString.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);

                // Construct Form Data
                String sanitizedFileName = (fileName != null && !fileName.isEmpty()) ? fileName : "repaired_device_" + System.currentTimeMillis() + ".jpg";
                if (!sanitizedFileName.endsWith(".jpg") && !sanitizedFileName.endsWith(".png")) {
                    sanitizedFileName += ".jpg";
                }

                StringBuilder postData = new StringBuilder();
                postData.append("file=").append(URLEncoder.encode(base64Image, "UTF-8"));
                postData.append("&fileName=").append(URLEncoder.encode(sanitizedFileName, "UTF-8"));
                postData.append("&useUniqueFileName=").append(URLEncoder.encode("true", "UTF-8"));
                postData.append("&folder=").append(URLEncoder.encode("/techfix_repairs/", "UTF-8"));
                postData.append("&publicKey=").append(URLEncoder.encode(PUBLIC_KEY, "UTF-8"));

                byte[] postDataBytes = postData.toString().getBytes(StandardCharsets.UTF_8);

                URL url = new URL(UPLOAD_API_URL);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Authorization", authHeader);
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
                conn.setRequestProperty("Content-Length", String.valueOf(postDataBytes.length));
                conn.setDoOutput(true);
                conn.setConnectTimeout(20000);
                conn.setReadTimeout(20000);

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(postDataBytes);
                    os.flush();
                }

                int responseCode = conn.getResponseCode();
                InputStream is = (responseCode >= 200 && responseCode < 300) ? conn.getInputStream() : conn.getErrorStream();

                ByteArrayOutputStream resultOs = new ByteArrayOutputStream();
                byte[] buffer = new byte[1024];
                int length;
                while ((length = is.read(buffer)) != -1) {
                    resultOs.write(buffer, 0, length);
                }
                String responseString = resultOs.toString("UTF-8");

                if (responseCode >= 200 && responseCode < 300) {
                    JSONObject jsonResponse = new JSONObject(responseString);
                    String imageUrl = jsonResponse.optString("url", "");
                    String fileId = jsonResponse.optString("fileId", "");
                    Log.d(TAG, "ImageKit Upload Successful: " + imageUrl);
                    if (callback != null) {
                        callback.onSuccess(imageUrl, fileId);
                    }
                } else {
                    Log.e(TAG, "ImageKit Upload Failed code: " + responseCode + " response: " + responseString);
                    if (callback != null) {
                        callback.onError("Upload failed (HTTP " + responseCode + ")");
                    }
                }

            } catch (Exception e) {
                Log.e(TAG, "ImageKit Upload Exception: " + e.getMessage(), e);
                if (callback != null) {
                    callback.onError("Error uploading image: " + e.getMessage());
                }
            }
        });
    }
}
