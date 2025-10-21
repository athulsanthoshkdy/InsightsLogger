package team.codeuniq.insightslogger.activities;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import team.codeuniq.insightslogger.R;
import team.codeuniq.insightslogger.utils.PermissionHelper;

public class PermissionSetupActivity extends AppCompatActivity {
    private static final int LOCATION_PERMISSION_REQUEST = 200;

    private CardView step1Layout, step2Layout, step3Layout;
    private ImageView step1Icon, step2Icon, step3Icon;
    private Button usageAccessButton, locationPermissionButton, finishButton;
    private TextView step1Status, step2Status, step3Status;

    private boolean hasUsageAccess = false;
    private boolean hasLocationAccess = false;

    private static final int NOTIFICATION_PERMISSION_REQUEST_CODE = 1001;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_permission_setup);

        initializeUI();
        checkCurrentPermissions();
        updateUI();
    }

    private void initializeUI() {
        // Step layouts
        step1Layout = findViewById(R.id.step1_layout);
        step2Layout = findViewById(R.id.step2_layout);
        step3Layout = findViewById(R.id.step3_layout);

        // Step icons
        step1Icon = findViewById(R.id.step1_icon);
        step2Icon = findViewById(R.id.step2_icon);
        step3Icon = findViewById(R.id.step3_icon);

        // Status texts
        step1Status = findViewById(R.id.step1_status);
        step2Status = findViewById(R.id.step2_status);
        step3Status = findViewById(R.id.step3_status);

        // Buttons
        usageAccessButton = findViewById(R.id.usage_access_button);
        locationPermissionButton = findViewById(R.id.location_permission_button);
        finishButton = findViewById(R.id.finish_button);

        // Set click listeners
        usageAccessButton.setOnClickListener(v -> openUsageAccessSettings());
        locationPermissionButton.setOnClickListener(v -> requestLocationPermission());
        finishButton.setOnClickListener(v -> finishSetup());

        // Back button
        findViewById(R.id.back_button).setOnClickListener(v -> onBackPressed());
    }

    private void checkCurrentPermissions() {
        hasUsageAccess = PermissionHelper.hasUsageStatsPermission(this);
        hasLocationAccess = PermissionHelper.hasLocationPermission(this);
    }

    private void updateUI() {
        // Step 1: Usage Access (Required)
        if (hasUsageAccess) {
            step1Icon.setImageResource(R.drawable.ic_check_circle);
            step1Icon.setColorFilter(ContextCompat.getColor(this, R.color.success_green));
            step1Status.setText("✅ Granted");
            step1Status.setTextColor(ContextCompat.getColor(this, R.color.success_green));
            usageAccessButton.setText("Usage Access Granted");
            usageAccessButton.setEnabled(false);
        } else {
            step1Icon.setImageResource(R.drawable.ic_warning);
            step1Icon.setColorFilter(ContextCompat.getColor(this, R.color.warning_orange));
            step1Status.setText("❌ Required");
            step1Status.setTextColor(ContextCompat.getColor(this, R.color.warning_orange));
            usageAccessButton.setText("Grant Usage Access");
            usageAccessButton.setEnabled(true);
        }

        // Step 2: Location Permission (Optional)
        if (hasLocationAccess) {
            step2Icon.setImageResource(R.drawable.ic_check_circle);
            step2Icon.setColorFilter(ContextCompat.getColor(this, R.color.success_green));
            step2Status.setText("✅ Granted");
            step2Status.setTextColor(ContextCompat.getColor(this, R.color.success_green));
            locationPermissionButton.setText("Location Access Granted");
            locationPermissionButton.setEnabled(false);
        } else {
            step2Icon.setImageResource(R.drawable.ic_location);
            step2Icon.setColorFilter(ContextCompat.getColor(this, R.color.colorPrimary));
            step2Status.setText("ℹ️ Optional");
            step2Status.setTextColor(ContextCompat.getColor(this, R.color.colorPrimary));
            locationPermissionButton.setText("Grant Location Access");
            locationPermissionButton.setEnabled(true);
        }

        // Step 3: Completion
        if (hasUsageAccess) {
            step3Icon.setImageResource(R.drawable.ic_check_circle);
            step3Icon.setColorFilter(ContextCompat.getColor(this, R.color.success_green));
            step3Status.setText("✅ Ready to Start");
            step3Status.setTextColor(ContextCompat.getColor(this, R.color.success_green));
            finishButton.setEnabled(true);
            finishButton.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.success_green));
        } else {
            step3Icon.setImageResource(R.drawable.ic_pending);
            step3Icon.setColorFilter(ContextCompat.getColor(this, R.color.text_secondary));
            step3Status.setText("⏳ Complete Step 1");
            step3Status.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            finishButton.setEnabled(false);
            finishButton.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.text_secondary));
        }

        // Show/hide steps based on progress
        step2Layout.setVisibility(hasUsageAccess ? View.VISIBLE : View.GONE);
        step3Layout.setVisibility(hasUsageAccess ? View.VISIBLE : View.GONE);
    }

    private void openUsageAccessSettings() {
        Intent intent = new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS);
        startActivity(intent);
    }

    private void requestLocationPermission() {
        if (!hasLocationAccess) {
            ActivityCompat.requestPermissions(this,
                    new String[]{android.Manifest.permission.ACCESS_COARSE_LOCATION},
                    LOCATION_PERMISSION_REQUEST);
        }
    }

    private void finishSetup() {
        setResult(RESULT_OK);
        finish();
    }

    @Override
    protected void onResume() {
        super.onResume();
        checkCurrentPermissions();
        updateUI();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST) {
            checkCurrentPermissions();
            updateUI();
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) { // API 33
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{android.Manifest.permission.POST_NOTIFICATIONS},
                        NOTIFICATION_PERMISSION_REQUEST_CODE);
            }
        }
    }
}