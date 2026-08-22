package com.example.techfixv1;

import android.util.Log;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.SetOptions;

import java.util.List;

public class FirebaseHelper {

    private static final String TAG = "FirebaseHelper";
    public static final String COLLECTION_USERS = "users";

    private final FirebaseFirestore firestore;

    public interface CloudSyncCallback {
        void onSuccess(String message);
        void onFailure(String errorMessage);
    }

    public FirebaseHelper() {
        firestore = FirebaseFirestore.getInstance();
    }

    /**
     * Save/Sync user profile data to Firebase Firestore under the "users" collection
     */
    public void saveUserToCloud(User user, CloudSyncCallback callback) {
        if (user == null || user.getEmail() == null || user.getEmail().isEmpty()) {
            if (callback != null) callback.onFailure("Invalid user data for cloud sync");
            return;
        }

        String docId = user.getEmail().trim().toLowerCase();

        firestore.collection(COLLECTION_USERS)
                .document(docId)
                .set(user.toMap(), SetOptions.merge())
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "User synced to Firebase Firestore successfully: " + docId);
                    if (callback != null) {
                        callback.onSuccess("Synced with Cloud Database");
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to sync user to Firebase Firestore: " + e.getMessage(), e);
                    if (callback != null) {
                        callback.onFailure(e.getMessage());
                    }
                });
    }

    /**
     * Fetch user profile from Firebase Firestore by email
     */
    public void fetchUserFromCloud(String email, CloudFetchCallback callback) {
        if (email == null || email.trim().isEmpty()) {
            if (callback != null) callback.onError("Invalid email");
            return;
        }

        String docId = email.trim().toLowerCase();

        firestore.collection(COLLECTION_USERS)
                .document(docId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot != null && documentSnapshot.exists()) {
                        User user = documentToUser(documentSnapshot);
                        if (callback != null) {
                            callback.onUserFetched(user);
                        }
                    } else {
                        if (callback != null) {
                            callback.onUserNotFound();
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    if (callback != null) {
                        callback.onError(e.getMessage());
                    }
                });
    }

    /**
     * CLOUD → LOCAL: Pull all users from Firebase Firestore and upsert into local SQLite.
     * This ensures any users created on other devices or via console are available locally.
     */
    public void syncAllFromCloud(DatabaseHelper dbHelper, CloudSyncCallback callback) {
        firestore.collection(COLLECTION_USERS)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    int count = 0;
                    if (querySnapshot != null && !querySnapshot.isEmpty()) {
                        for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                            User cloudUser = documentToUser(doc);
                            if (cloudUser.getEmail() != null && !cloudUser.getEmail().isEmpty()) {
                                dbHelper.upsertUser(cloudUser);
                                count++;
                            }
                        }
                    }
                    Log.d(TAG, "Cloud → Local sync complete. " + count + " users synced.");
                    if (callback != null) {
                        callback.onSuccess("Synced " + count + " users from cloud");
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Cloud → Local sync failed: " + e.getMessage(), e);
                    if (callback != null) {
                        callback.onFailure(e.getMessage());
                    }
                });
    }

    /**
     * LOCAL → CLOUD: Push all local SQLite users to Firebase Firestore.
     * Uses merge mode so existing cloud data is not overwritten destructively.
     */
    public void pushAllToCloud(DatabaseHelper dbHelper, CloudSyncCallback callback) {
        List<User> localUsers = dbHelper.getAllUsers();
        if (localUsers.isEmpty()) {
            Log.d(TAG, "Local → Cloud: No local users to push.");
            if (callback != null) callback.onSuccess("No local users to push");
            return;
        }

        final int[] successCount = {0};
        final int[] failCount = {0};
        final int total = localUsers.size();

        for (User user : localUsers) {
            String docId = user.getEmail().trim().toLowerCase();
            firestore.collection(COLLECTION_USERS)
                    .document(docId)
                    .set(user.toMap(), SetOptions.merge())
                    .addOnSuccessListener(aVoid -> {
                        successCount[0]++;
                        checkPushComplete(successCount[0], failCount[0], total, callback);
                    })
                    .addOnFailureListener(e -> {
                        failCount[0]++;
                        Log.e(TAG, "Failed to push user " + docId + ": " + e.getMessage());
                        checkPushComplete(successCount[0], failCount[0], total, callback);
                    });
        }
    }

    /**
     * FULL BI-DIRECTIONAL SYNC: First push local → cloud, then pull cloud → local.
     * Called on every app open to keep both databases in sync.
     */
    public void performFullSync(DatabaseHelper dbHelper, CloudSyncCallback callback) {
        Log.d(TAG, "Starting full bi-directional sync...");

        // Step 1: Push local users to cloud first (so local data isn't lost)
        pushAllToCloud(dbHelper, new CloudSyncCallback() {
            @Override
            public void onSuccess(String message) {
                Log.d(TAG, "Local → Cloud done: " + message);

                // Step 2: Pull cloud users to local (picks up users from other devices)
                syncAllFromCloud(dbHelper, new CloudSyncCallback() {
                    @Override
                    public void onSuccess(String syncMessage) {
                        Log.d(TAG, "Cloud → Local done: " + syncMessage);
                        if (callback != null) {
                            callback.onSuccess("Full sync complete");
                        }
                    }

                    @Override
                    public void onFailure(String errorMessage) {
                        Log.e(TAG, "Cloud → Local failed: " + errorMessage);
                        if (callback != null) {
                            callback.onFailure("Cloud pull failed: " + errorMessage);
                        }
                    }
                });
            }

            @Override
            public void onFailure(String errorMessage) {
                Log.e(TAG, "Local → Cloud failed: " + errorMessage);
                // Still try to pull from cloud even if push failed
                syncAllFromCloud(dbHelper, callback);
            }
        });
    }

    /**
     * Helper: Convert a Firestore DocumentSnapshot to a User object
     */
    private User documentToUser(DocumentSnapshot doc) {
        String userId = doc.getString("userId");
        String fullName = doc.getString("fullName");
        String email = doc.getString("email");
        String phone = doc.getString("phone");
        String password = doc.getString("password");
        String userType = doc.getString("userType");
        Long createdAt = doc.getLong("createdAt");
        Long lastModified = doc.getLong("lastModified");

        User user = new User();
        user.setUserId(userId != null ? userId : java.util.UUID.randomUUID().toString());
        user.setFullName(fullName != null ? fullName : "");
        user.setEmail(email != null ? email : doc.getId());
        user.setPhone(phone != null ? phone : "");
        user.setPassword(password != null ? password : "");
        user.setUserType(userType != null ? userType : User.TYPE_CUSTOMER);
        user.setCreatedAt(createdAt != null ? createdAt : 0);
        user.setLastModified(lastModified != null ? lastModified : (createdAt != null ? createdAt : 0));
        return user;
    }

    /**
     * Helper: Check if all push operations are complete
     */
    private void checkPushComplete(int success, int fail, int total, CloudSyncCallback callback) {
        if (success + fail >= total) {
            Log.d(TAG, "Local → Cloud sync complete. Success: " + success + ", Failed: " + fail);
            if (callback != null) {
                if (fail == 0) {
                    callback.onSuccess("Pushed " + success + " users to cloud");
                } else {
                    callback.onFailure("Pushed " + success + "/" + total + " users. " + fail + " failed.");
                }
            }
        }
    }

    public interface CloudFetchCallback {
        void onUserFetched(User user);
        void onUserNotFound();
        void onError(String errorMessage);
    }
}

