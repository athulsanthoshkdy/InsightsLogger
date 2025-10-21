package team.codeuniq.insightslogger.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import team.codeuniq.insightslogger.R;
import team.codeuniq.insightslogger.utils.PreferenceHelper;

public class ConsentActivity extends AppCompatActivity {

    private TextView consentText;
    private CheckBox consentCheckbox;
    private Button acceptButton;
    private Button declineButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_consent);

        initializeUI();
        setupConsentText();
    }

    private void initializeUI() {
        consentText = findViewById(R.id.consent_text);
        consentCheckbox = findViewById(R.id.consent_checkbox);
        acceptButton = findViewById(R.id.accept_button);
        declineButton = findViewById(R.id.decline_button);

        consentCheckbox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            acceptButton.setEnabled(isChecked);
        });

        acceptButton.setOnClickListener(v -> acceptConsent());
        declineButton.setOnClickListener(v -> declineConsent());

        acceptButton.setEnabled(false);
    }

    private void setupConsentText() {
        String consentMessage = 
            "InsightLogger Data Collection Consent\n\n" +
            "This app collects anonymized behavioral data for research purposes. " +
            "The following data may be collected when you opt-in:\n\n" +
            "📱 APP USAGE PATTERNS\n" +
            "• Which apps you use and for how long\n" +
            "• App launch and exit events\n\n" +
            "🔒 DEVICE INTERACTIONS\n" +
            "• Screen on/off events\n" +
            "• Device unlock patterns\n\n" +
            "🌐 SYSTEM STATUS\n" +
            "• Network connectivity (WiFi/Mobile)\n" +
            "• Battery level and charging status\n\n" +
            "📍 LOCATION DATA (Optional)\n" +
            "• Approximate location only\n" +
            "• No precise GPS coordinates\n\n" +
            "🛡️ PRIVACY PROTECTIONS:\n\n" +
            "✅ No personally identifiable information\n" +
            "✅ Anonymous Firebase ID only\n" +
            "✅ Encrypted data transmission\n" +
            "✅ Stop collection anytime\n" +
            "✅ Research purposes only\n" +
            "✅ No data sharing with third parties\n\n" +
            "By checking the box below, you consent to this data collection. " +
            "You can withdraw consent at any time in the app settings.";

        consentText.setText(consentMessage);
    }

    private void acceptConsent() {
        PreferenceHelper.setUserConsent(this, true);
        startMainActivity();
    }

    private void declineConsent() {
        PreferenceHelper.setUserConsent(this, false);
        finish(); // Close the app
    }

    private void startMainActivity() {
        Intent intent = new Intent(this, MainActivity.class);
        startActivity(intent);
        finish();
    }
}