package com.example.docvault;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import java.util.concurrent.Executor;

public class AppLockActivity extends AppCompatActivity {
    private EditText pin;
    private boolean setup;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state); setContentView(R.layout.activity_app_lock);
        setup = !SecurityManager.hasPin(this);
        TextView title = findViewById(R.id.lockTitle); title.setText(setup ? "Create your DocVault PIN" : "DocVault is locked");
        pin = findViewById(R.id.pinInput); pin.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        Button action = findViewById(R.id.pinAction); action.setText(setup ? "Create PIN" : "Unlock"); action.setOnClickListener(v -> submitPin());
        Button biometric = findViewById(R.id.biometricAction);
        biometric.setVisibility(!setup && SecurityManager.isBiometricEnabled(this) ? Button.VISIBLE : Button.GONE);
        biometric.setOnClickListener(v -> showBiometric());
        if (!setup) showBiometric();
    }
    private void submitPin() {
        String value = pin.getText().toString();
        if (value.length() < 4 || value.length() > 6) { pin.setError("Use 4 to 6 digits"); return; }
        if (setup) { SecurityManager.savePin(this, value); SecurityManager.setLockEnabled(this, true); unlock(); }
        else if (SecurityManager.verifyPin(this, value)) unlock(); else { pin.setText(""); pin.setError("Incorrect PIN"); }
    }
    private void showBiometric() {
        BiometricManager bm = BiometricManager.from(this);
        if (bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) != BiometricManager.BIOMETRIC_SUCCESS) return;
        Executor executor = ContextCompat.getMainExecutor(this);
        BiometricPrompt prompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) { unlock(); }
        });
        prompt.authenticate(new BiometricPrompt.PromptInfo.Builder().setTitle("Unlock DocVault").setSubtitle("Use device biometrics").setNegativeButtonText("Use PIN").build());
    }
    private void unlock() { getSharedPreferences("docvault_session", MODE_PRIVATE).edit().putLong("unlocked_at", System.currentTimeMillis()).apply(); startActivity(new Intent(this, MainActivity.class)); finish(); }
    @Override public void onBackPressed() { if (!setup) return; super.onBackPressed(); }
}
