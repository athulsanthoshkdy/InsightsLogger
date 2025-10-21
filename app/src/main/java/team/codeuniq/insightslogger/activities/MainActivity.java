package team.codeuniq.insightslogger.activities;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import team.codeuniq.insightslogger.R;
import team.codeuniq.insightslogger.services.LoggingService;
import team.codeuniq.insightslogger.utils.PermissionHelper;
import team.codeuniq.insightslogger.utils.PreferenceHelper;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MainActivity";

    private FirebaseAuth mAuth;
    private DatabaseReference mUserRef;
    private TextView statusText;
    private TextView permissionStatus;
    private Button actionButton;
    private Button setupPermissionsButton;
    private CardView statusCard;

    private boolean isLoggingActive = false;
    private boolean hasAllPermissions = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize Firebase Auth
        mAuth = FirebaseAuth.getInstance();

        // Initialize UI
        initializeUI();

        // Check if user has given consent
        if (!PreferenceHelper.hasUserConsented(this)) {
            startConsentFlow();
        } else {
            authenticateUser();
        }
    }

    private void initializeUI() {
        statusText = findViewById(R.id.status_text);
        permissionStatus = findViewById(R.id.permission_status);
        actionButton = findViewById(R.id.action_button);
        setupPermissionsButton = findViewById(R.id.setup_permissions_button);
        statusCard = findViewById(R.id.status_card);

        actionButton.setOnClickListener(v -> toggleLogging());
        setupPermissionsButton.setOnClickListener(v -> openPermissionSetup());

        updateUI();
    }

    private void startConsentFlow() {
        Intent intent = new Intent(this, ConsentActivity.class);
        startActivity(intent);
        finish();
    }

    private void openPermissionSetup() {
        Intent intent = new Intent(this, PermissionSetupActivity.class);
        startActivityForResult(intent, 100);
    }

    private void authenticateUser() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            // Sign in anonymously
            mAuth.signInAnonymously()
                    .addOnCompleteListener(this, task -> {
                        if (task.isSuccessful()) {
                            Log.d(TAG, "signInAnonymously:success");
                            setupUserReference();
                        } else {
                            Log.w(TAG, "signInAnonymously:failure", task.getException());
                            Toast.makeText(this, "Authentication failed.", Toast.LENGTH_SHORT).show();
                        }
                    });
        } else {
            setupUserReference();
        }
    }

    private void setupUserReference() {
        String userId = mAuth.getCurrentUser().getUid();
        mUserRef = FirebaseDatabase.getInstance().getReference("users").child(userId);

        // Listen for remote logging control
        mUserRef.child("logging_active").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Boolean active = snapshot.getValue(Boolean.class);
                if (active != null) {
                    isLoggingActive = active;
                    updateUI();

                    if (active && hasAllPermissions) {
                        startLoggingService();
                    } else {
                        stopLoggingService();
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.w(TAG, "Failed to read logging_active", error.toException());
            }
        });

        // Initialize user data if not exists
        mUserRef.child("consent").setValue(true);
        mUserRef.child("logging_active").setValue(false);
    }

    private void toggleLogging() {
        if (!hasAllPermissions) {
            openPermissionSetup();
            return;
        }

        boolean newState = !isLoggingActive;
        mUserRef.child("logging_active").setValue(newState);
    }

    private void startLoggingService() {
        Intent serviceIntent = new Intent(this, LoggingService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }
    }

    private void stopLoggingService() {
        Intent serviceIntent = new Intent(this, LoggingService.class);
        stopService(serviceIntent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        checkPermissions();
        updateUI();
    }

    private void checkPermissions() {
        boolean usageAccess = PermissionHelper.hasUsageStatsPermission(this);
        boolean location = PermissionHelper.hasLocationPermission(this);

        hasAllPermissions = usageAccess; // Location is optional

        String permissionText = "";
        if (usageAccess) {
            permissionText += "✅ Usage Access Granted\n";
        } else {
            permissionText += "❌ Usage Access Required\n";
        }

        if (location) {
            permissionText += "✅ Location Access Granted";
        } else {
            permissionText += "ℹ️ Location Access Optional";
        }

        permissionStatus.setText(permissionText);
    }

    private void updateUI() {
        if (!hasAllPermissions) {
            statusText.setText("Permissions Required");
            actionButton.setEnabled(false);
            actionButton.setText("Setup Required");
            setupPermissionsButton.setVisibility(View.VISIBLE);
            statusCard.setCardBackgroundColor(getResources().getColor(R.color.warning_orange, null));
        } else if (isLoggingActive) {
            statusText.setText("Data Collection ACTIVE");
            actionButton.setText("Stop Logging");
            actionButton.setEnabled(true);
            setupPermissionsButton.setVisibility(View.GONE);
            statusCard.setCardBackgroundColor(getResources().getColor(R.color.success_green, null));
        } else {
            statusText.setText("Ready to Start");
            actionButton.setText("Start Logging");
            actionButton.setEnabled(true);
            setupPermissionsButton.setVisibility(View.GONE);
            statusCard.setCardBackgroundColor(getResources().getColor(R.color.colorPrimary, null));
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.menu_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
