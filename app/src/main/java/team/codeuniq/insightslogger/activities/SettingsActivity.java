package team.codeuniq.insightslogger.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import team.codeuniq.insightslogger.R;
import team.codeuniq.insightslogger.utils.PreferenceHelper;

public class SettingsActivity extends AppCompatActivity {

    private Switch locationSwitch;
    private Button withdrawConsentButton;
    private Button viewDataButton;
    private Button deleteDataButton;
    private TextView userIdText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        // Enable back button
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Settings");
        }

        initializeUI();
        setupClickListeners();
    }

    private void initializeUI() {
        locationSwitch = findViewById(R.id.location_switch);
        withdrawConsentButton = findViewById(R.id.withdraw_consent_button);
        viewDataButton = findViewById(R.id.view_data_button);
        deleteDataButton = findViewById(R.id.delete_data_button);
        userIdText = findViewById(R.id.user_id_text);

        // Show anonymous user ID
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() != null) {
            String userId = auth.getCurrentUser().getUid();
            userIdText.setText("Anonymous ID: " + userId.substring(0, 8) + "...");
        }
    }

    private void setupClickListeners() {
        withdrawConsentButton.setOnClickListener(v -> showWithdrawConsentDialog());
        viewDataButton.setOnClickListener(v -> showViewDataDialog());
        deleteDataButton.setOnClickListener(v -> showDeleteDataDialog());
    }

    private void showWithdrawConsentDialog() {
        new AlertDialog.Builder(this)
            .setTitle("Withdraw Consent")
            .setMessage("Are you sure you want to withdraw your consent?\n\n" +
                       "This will:\n" +
                       "• Stop all data collection immediately\n" +
                       "• Close the application\n" +
                       "• Require consent again if you want to use the app")
            .setPositiveButton("Withdraw", (dialog, which) -> withdrawConsent())
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void showViewDataDialog() {
        new AlertDialog.Builder(this)
            .setTitle("View Your Data")
            .setMessage("Your data is stored in Firebase Realtime Database.\n\n" +
                       "To view your data:\n" +
                       "1. Contact the research administrator\n" +
                       "2. Provide your anonymous ID: " + 
                       FirebaseAuth.getInstance().getCurrentUser().getUid().substring(0, 12) + "...\n\n" +
                       "All data is anonymized and cannot be traced back to you personally.")
            .setPositiveButton("OK", null)
            .show();
    }

    private void showDeleteDataDialog() {
        new AlertDialog.Builder(this)
            .setTitle("Delete All Data")
            .setMessage("Are you sure you want to delete all your collected data?\n\n" +
                       "This action cannot be undone.")
            .setPositiveButton("Delete", (dialog, which) -> deleteAllData())
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void withdrawConsent() {
        // Update local preferences
        PreferenceHelper.setUserConsent(this, false);

        // Update Firebase
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() != null) {
            String userId = auth.getCurrentUser().getUid();
            DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("users").child(userId);
            userRef.child("consent").setValue(false);
            userRef.child("logging_active").setValue(false);
        }

        // Sign out and close app
        auth.signOut();
        finishAffinity();
    }

    private void deleteAllData() {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() != null) {
            String userId = auth.getCurrentUser().getUid();
            DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("users").child(userId);
            userRef.removeValue()
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "All data deleted successfully", Toast.LENGTH_LONG).show();
                    withdrawConsent();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to delete data: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}