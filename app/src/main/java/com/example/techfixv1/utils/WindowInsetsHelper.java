package com.example.techfixv1.utils;

import android.view.View;
import android.view.ViewGroup;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class WindowInsetsHelper {

    /**
     * Enables Edge-to-Edge display mode and applies system window insets
     * (status bar top notch padding & 3-button navigation bar bottom padding)
     * to the root content view or specified target view.
     */
    public static void applyEdgeToEdge(AppCompatActivity activity) {
        if (activity == null) return;
        EdgeToEdge.enable(activity);

        View rootView = activity.findViewById(android.R.id.content);
        if (rootView != null) {
            View targetView = rootView;
            if (rootView instanceof ViewGroup && ((ViewGroup) rootView).getChildCount() > 0) {
                targetView = ((ViewGroup) rootView).getChildAt(0);
            }
            applyEdgeToEdge(activity, targetView);
        }
    }

    /**
     * Applies WindowInsets specifically to a target root container or ScrollView.
     */
    public static void applyEdgeToEdge(AppCompatActivity activity, View targetView) {
        if (activity == null || targetView == null) return;
        EdgeToEdge.enable(activity);

        ViewCompat.setOnApplyWindowInsetsListener(targetView, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }
}
