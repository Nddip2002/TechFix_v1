package com.example.techfixv1.customer;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.Manifest;
import android.content.pm.PackageManager;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.techfixv1.R;
import com.example.techfixv1.database.*;
import com.example.techfixv1.models.*;
import com.example.techfixv1.network.*;
import com.example.techfixv1.utils.*;

import org.maplibre.android.MapLibre;
import org.maplibre.android.maps.MapView;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.Style;
import org.maplibre.android.location.LocationComponent;
import org.maplibre.android.location.LocationComponentActivationOptions;
import org.maplibre.android.location.modes.CameraMode;
import org.maplibre.android.location.modes.RenderMode;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.geometry.LatLngBounds;
import org.maplibre.geojson.Feature;
import org.maplibre.geojson.FeatureCollection;
import org.maplibre.geojson.LineString;
import org.maplibre.geojson.Point;
import org.maplibre.android.style.layers.LineLayer;
import org.maplibre.android.style.layers.Property;
import org.maplibre.android.style.layers.PropertyFactory;
import org.maplibre.android.style.layers.SymbolLayer;
import org.maplibre.android.style.expressions.Expression;
import org.maplibre.android.style.sources.GeoJsonSource;
import org.maplibre.android.camera.CameraUpdateFactory;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.location.Location;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import java.util.List;
import java.util.ArrayList;
import java.util.Locale;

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
    private View cardRepair1, cardRepair2, tvSeeAllRepairs;
    private TextView tvRepair1Title, tvRepair1Subtitle, tvRepair1Badge;
    private TextView tvRepair2Title, tvRepair2Subtitle, tvRepair2Badge;
    private View cardNoOngoingRepairs;
    private MapView mapNearestBranch;
    private View navHome, navServices, navBookings, navHistory, navProfile;

    private DatabaseHelper databaseHelper;
    private String userEmail, userName;
    private MapLibreMap mapLibreMap;
    private boolean routeFetched = false;
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_home);
        com.example.techfixv1.utils.WindowInsetsHelper.applyEdgeToEdge(this, findViewById(R.id.cus_home));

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
        tvRepair1Title = findViewById(R.id.tvRepair1Title);
        tvRepair1Subtitle = findViewById(R.id.tvRepair1Subtitle);
        tvRepair1Badge = findViewById(R.id.tvRepair1Badge);
        tvRepair2Title = findViewById(R.id.tvRepair2Title);
        tvRepair2Subtitle = findViewById(R.id.tvRepair2Subtitle);
        tvRepair2Badge = findViewById(R.id.tvRepair2Badge);
        cardNoOngoingRepairs = findViewById(R.id.cardNoOngoingRepairs);
        tvSeeAllRepairs = findViewById(R.id.tvSeeAllRepairs);
        mapNearestBranch = findViewById(R.id.mapNearestBranch);
        if (mapNearestBranch != null) {
            mapNearestBranch.onCreate(savedInstanceState);
            mapNearestBranch.getMapAsync(map -> {
                this.mapLibreMap = map;
                map.setStyle(new Style.Builder().fromUri("https://demotiles.maplibre.org/style.json"), style -> {
                    addBranchFlagsToMap(style);
                    enableLocationComponent(style);
                });
            });
        }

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

        // SessionManager fallback
        if (TextUtils.isEmpty(userEmail)) {
            userEmail = com.example.techfixv1.utils.SessionManager.getUserEmail(this);
        }
        if (TextUtils.isEmpty(userName)) {
            userName = com.example.techfixv1.utils.SessionManager.getUserName(this);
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
            btnBack.setOnClickListener(v -> showExitConfirmationDialog());
        }

        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                showExitConfirmationDialog();
            }
        });

        if (btnNotification != null) {
            btnNotification.setOnClickListener(v ->
                    Toast.makeText(CustomerHomeActivity.this, "No new notifications", Toast.LENGTH_SHORT).show()
            );
        }

        if (btnNewRepairRequest != null) {
            btnNewRepairRequest.setOnClickListener(v -> {
                Intent requestIntent = new Intent(CustomerHomeActivity.this, NewRepairRequestActivity.class);
                startActivity(requestIntent);
            });
        }

        if (cardTrackRepair != null) {
            cardTrackRepair.setOnClickListener(v -> {
                Intent apptIntent = new Intent(CustomerHomeActivity.this, CustomerAppointmentsActivity.class);
                startActivity(apptIntent);
            });
        }

        if (cardMyBookings != null) {
            cardMyBookings.setOnClickListener(v -> {
                Intent apptIntent = new Intent(CustomerHomeActivity.this, CustomerAppointmentsActivity.class);
                startActivity(apptIntent);
            });
        }

        if (cardHistory != null) {
            cardHistory.setOnClickListener(v -> {
                Intent apptIntent = new Intent(CustomerHomeActivity.this, CustomerAppointmentsActivity.class);
                startActivity(apptIntent);
            });
        }

        if (tvSeeAllRepairs != null) {
            tvSeeAllRepairs.setOnClickListener(v -> {
                Intent apptIntent = new Intent(CustomerHomeActivity.this, CustomerAppointmentsActivity.class);
                startActivity(apptIntent);
            });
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
            navBookings.setOnClickListener(v -> {
                Intent apptIntent = new Intent(CustomerHomeActivity.this, CustomerAppointmentsActivity.class);
                startActivity(apptIntent);
            });
        }
        if (navHistory != null) {
            navHistory.setOnClickListener(v ->
                    Toast.makeText(CustomerHomeActivity.this, "History", Toast.LENGTH_SHORT).show()
            );
        }
        if (navProfile != null) {
            navProfile.setOnClickListener(v -> {
                Intent profileIntent = new Intent(CustomerHomeActivity.this, ProfileActivity.class);
                profileIntent.putExtra("USER_EMAIL", userEmail);
                profileIntent.putExtra("USER_NAME", userName);
                startActivity(profileIntent);
            });
        }
    }

    @SuppressWarnings({"MissingPermission"})
    private void enableLocationComponent(@NonNull Style loadedMapStyle) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            LocationComponent locationComponent = mapLibreMap.getLocationComponent();
            locationComponent.activateLocationComponent(
                    LocationComponentActivationOptions.builder(this, loadedMapStyle).build());
            locationComponent.setLocationComponentEnabled(true);
            locationComponent.setCameraMode(CameraMode.TRACKING_GPS);
            locationComponent.setRenderMode(RenderMode.COMPASS);
            
            // Try fetching route periodically until we have a location
            new Handler(Looper.getMainLooper()).post(new Runnable() {
                @Override
                public void run() {
                    if (routeFetched || mapLibreMap == null) return;
                    Location loc = locationComponent.getLastKnownLocation();
                    if (loc != null) {
                        routeFetched = true;
                        fetchAndDrawRoute(loc.getLatitude(), loc.getLongitude());
                    } else {
                        new Handler(Looper.getMainLooper()).postDelayed(this, 1000);
                    }
                }
            });
            
        } else {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION_REQUEST_CODE);
        }
    }
    
    private void fetchAndDrawRoute(double userLat, double userLon) {
        NearestNodeCalculator.Node nearestNode = NearestNodeCalculator.getNearestNode(userLat, userLon);
        Toast.makeText(this, "Nearest Branch: " + nearestNode.name, Toast.LENGTH_SHORT).show();
        
        RouteApiClient routeApiClient = new RouteApiClient();
        routeApiClient.fetchRoute(userLat, userLon, nearestNode.lat, nearestNode.lon, new RouteApiClient.RouteCallback() {
            @Override
            public void onSuccess(List<Point> routePoints) {
                if (mapLibreMap != null && mapLibreMap.getStyle() != null) {
                    Style style = mapLibreMap.getStyle();
                    
                    // Add route line
                    if (style.getSource("route-source") == null) {
                        LineString lineString = LineString.fromLngLats(routePoints);
                        GeoJsonSource routeSource = new GeoJsonSource("route-source", Feature.fromGeometry(lineString));
                        style.addSource(routeSource);
                        
                        LineLayer routeLayer = new LineLayer("route-layer", "route-source");
                        routeLayer.setProperties(
                                PropertyFactory.lineColor(Color.parseColor("#FF5722")),
                                PropertyFactory.lineWidth(5f)
                        );
                        style.addLayer(routeLayer);
                    }
                    
                    // Add/Ensure Branch Flags are rendered over the branch locations
                    addBranchFlagsToMap(style);
                    
                    // Zoom map to show entire route
                    if (routePoints.size() > 0) {
                        LatLngBounds.Builder boundsBuilder = new LatLngBounds.Builder();
                        boundsBuilder.include(new LatLng(userLat, userLon));
                        boundsBuilder.include(new LatLng(nearestNode.lat, nearestNode.lon));
                        for(Point p : routePoints) {
                            boundsBuilder.include(new LatLng(p.latitude(), p.longitude()));
                        }
                        
                        mapLibreMap.animateCamera(CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 100), 2000);
                    }
                }
            }

            @Override
            public void onError(String errorMessage) {
                Toast.makeText(CustomerHomeActivity.this, "Routing failed: " + errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    private Bitmap getBitmapFromVectorDrawable(android.content.Context context, int drawableId) {
        Drawable drawable = ContextCompat.getDrawable(context, drawableId);
        if (drawable == null) return null;
        Bitmap bitmap = Bitmap.createBitmap(
                drawable.getIntrinsicWidth() > 0 ? drawable.getIntrinsicWidth() : 96,
                drawable.getIntrinsicHeight() > 0 ? drawable.getIntrinsicHeight() : 96,
                Bitmap.Config.ARGB_8888
        );
        Canvas canvas = new Canvas(bitmap);
        drawable.setBounds(0, 0, canvas.getWidth(), canvas.getHeight());
        drawable.draw(canvas);
        return bitmap;
    }

    private void addBranchFlagsToMap(Style style) {
        if (style == null) return;

        if (style.getImage("flag-icon-marker") == null) {
            Bitmap flagBitmap = getBitmapFromVectorDrawable(this, R.drawable.ic_flag_marker);
            if (flagBitmap != null) {
                style.addImage("flag-icon-marker", flagBitmap);
            }
        }

        if (style.getSource("nodes-source") == null) {
            List<Feature> nodeFeatures = new ArrayList<>();
            Feature featureA = Feature.fromGeometry(Point.fromLngLat(NearestNodeCalculator.NODE_A_LON, NearestNodeCalculator.NODE_A_LAT));
            featureA.addStringProperty("title", "Galle Branch (Node A)");

            Feature featureB = Feature.fromGeometry(Point.fromLngLat(NearestNodeCalculator.NODE_B_LON, NearestNodeCalculator.NODE_B_LAT));
            featureB.addStringProperty("title", "Colombo Branch (Node B)");

            nodeFeatures.add(featureA);
            nodeFeatures.add(featureB);

            GeoJsonSource nodesSource = new GeoJsonSource("nodes-source", FeatureCollection.fromFeatures(nodeFeatures));
            style.addSource(nodesSource);
        }

        if (style.getLayer("nodes-symbol-layer") == null) {
            if (style.getImage("flag-icon-marker") != null) {
                SymbolLayer nodesSymbolLayer = new SymbolLayer("nodes-symbol-layer", "nodes-source");
                nodesSymbolLayer.setProperties(
                        PropertyFactory.iconImage("flag-icon-marker"),
                        PropertyFactory.iconSize(0.8f),
                        PropertyFactory.iconAllowOverlap(true),
                        PropertyFactory.iconIgnorePlacement(true),
                        PropertyFactory.iconAnchor(Property.ICON_ANCHOR_BOTTOM_LEFT),
                        PropertyFactory.textField(Expression.get("title")),
                        PropertyFactory.textSize(11f),
                        PropertyFactory.textColor(Color.parseColor("#1B2A4A")),
                        PropertyFactory.textHaloColor(Color.WHITE),
                        PropertyFactory.textHaloWidth(2f),
                        PropertyFactory.textOffset(new Float[]{0f, 1.2f}),
                        PropertyFactory.textAnchor(Property.TEXT_ANCHOR_TOP)
                );
                style.addLayer(nodesSymbolLayer);
            } else {
                org.maplibre.android.style.layers.CircleLayer nodesLayer = new org.maplibre.android.style.layers.CircleLayer("nodes-layer", "nodes-source");
                nodesLayer.setProperties(
                        PropertyFactory.circleColor(Color.parseColor("#FF5722")),
                        PropertyFactory.circleRadius(8f)
                );
                style.addLayer(nodesLayer);
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                if (mapLibreMap != null && mapLibreMap.getStyle() != null) {
                    enableLocationComponent(mapLibreMap.getStyle());
                }
            } else {
                Toast.makeText(this, "Location permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }

    // MapLibre lifecycle methods
    @Override
    protected void onStart() {
        super.onStart();
        if (mapNearestBranch != null) mapNearestBranch.onStart();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapNearestBranch != null) mapNearestBranch.onResume();
        loadUserOngoingRepairs();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapNearestBranch != null) mapNearestBranch.onPause();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (mapNearestBranch != null) mapNearestBranch.onStop();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (mapNearestBranch != null) mapNearestBranch.onSaveInstanceState(outState);
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        if (mapNearestBranch != null) mapNearestBranch.onLowMemory();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mapNearestBranch != null) mapNearestBranch.onDestroy();
    }

    private void showExitConfirmationDialog() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Exit Application")
                .setMessage("Are you sure you want to close the app?")
                .setPositiveButton("Yes", (dialog, which) -> finishAffinity())
                .setNegativeButton("No", (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void loadUserOngoingRepairs() {
        if (TextUtils.isEmpty(userEmail)) {
            userEmail = com.example.techfixv1.utils.SessionManager.getUserEmail(this);
        }

        List<Appointment> allUserAppts = databaseHelper.getAppointmentsByUserId(userEmail);
        List<Appointment> ongoingAppts = new ArrayList<>();

        for (Appointment appt : allUserAppts) {
            if (appt == null) continue;
            String status = appt.getStatus() != null ? appt.getStatus() : "";
            if (Appointment.STATUS_PENDING.equalsIgnoreCase(status) ||
                    Appointment.STATUS_CONFIRMED.equalsIgnoreCase(status) ||
                    Appointment.STATUS_RECEIVED.equalsIgnoreCase(status) ||
                    Appointment.STATUS_DIAGNOSING.equalsIgnoreCase(status) ||
                    Appointment.STATUS_REPAIRING.equalsIgnoreCase(status) ||
                    Appointment.STATUS_FIXED.equalsIgnoreCase(status) ||
                    Appointment.STATUS_APPOINTMENT.equalsIgnoreCase(status)) {
                ongoingAppts.add(appt);
            }
        }

        if (ongoingAppts.isEmpty()) {
            if (cardRepair1 != null) cardRepair1.setVisibility(View.GONE);
            if (cardRepair2 != null) cardRepair2.setVisibility(View.GONE);
            if (cardNoOngoingRepairs != null) cardNoOngoingRepairs.setVisibility(View.VISIBLE);
        } else {
            if (cardNoOngoingRepairs != null) cardNoOngoingRepairs.setVisibility(View.GONE);

            // Bind Card 1
            Appointment appt1 = ongoingAppts.get(0);
            if (cardRepair1 != null) {
                cardRepair1.setVisibility(View.VISIBLE);
                bindRepairCard(appt1, tvRepair1Title, tvRepair1Subtitle, tvRepair1Badge);
                cardRepair1.setOnClickListener(v -> {
                    Intent intent = new Intent(CustomerHomeActivity.this, CustomerAppointmentsActivity.class);
                    startActivity(intent);
                });
            }

            // Bind Card 2
            if (ongoingAppts.size() > 1) {
                Appointment appt2 = ongoingAppts.get(1);
                if (cardRepair2 != null) {
                    cardRepair2.setVisibility(View.VISIBLE);
                    bindRepairCard(appt2, tvRepair2Title, tvRepair2Subtitle, tvRepair2Badge);
                    cardRepair2.setOnClickListener(v -> {
                        Intent intent = new Intent(CustomerHomeActivity.this, CustomerAppointmentsActivity.class);
                        startActivity(intent);
                    });
                }
            } else {
                if (cardRepair2 != null) cardRepair2.setVisibility(View.GONE);
            }
        }
    }

    private void bindRepairCard(Appointment appt, TextView tvTitle, TextView tvSubtitle, TextView tvBadge) {
        if (appt == null) return;

        String device = (appt.getDeviceBrand() != null ? appt.getDeviceBrand() : "") + " "
                + (appt.getDeviceModel() != null ? appt.getDeviceModel() : "");
        if (device.trim().isEmpty()) {
            device = appt.getDeviceType() != null ? appt.getDeviceType() : "Device";
        }

        String title = appt.getProblemDescription() != null && !appt.getProblemDescription().isEmpty()
                ? appt.getProblemDescription() : (appt.getDeviceType() != null ? appt.getDeviceType() : "Repair Request");

        if (tvTitle != null) tvTitle.setText(title);
        if (tvSubtitle != null) tvSubtitle.setText(device + " · Ticket #" + appt.getAppointmentId());

        String status = appt.getStatus() != null ? appt.getStatus() : "PENDING";
        if (tvBadge != null) {
            tvBadge.setText("● " + status.toUpperCase(Locale.US));

            if (Appointment.STATUS_FIXED.equalsIgnoreCase(status) || Appointment.STATUS_COMPLETED.equalsIgnoreCase(status)) {
                tvBadge.setTextColor(Color.parseColor("#16A34A"));
                tvBadge.setBackgroundResource(R.drawable.bg_badge_green);
            } else if (Appointment.STATUS_REPAIRING.equalsIgnoreCase(status) || Appointment.STATUS_DIAGNOSING.equalsIgnoreCase(status)) {
                tvBadge.setTextColor(Color.parseColor("#2563EB"));
                tvBadge.setBackgroundResource(R.drawable.bg_badge_in_progress);
            } else {
                tvBadge.setTextColor(Color.parseColor("#DC2626"));
                tvBadge.setBackgroundResource(R.drawable.bg_badge_pending);
            }
        }
    }
}
