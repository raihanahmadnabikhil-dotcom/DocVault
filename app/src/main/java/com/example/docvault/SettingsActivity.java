package com.example.docvault;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;

public class SettingsActivity extends AppCompatActivity {
    private LinearLayout root;
    @Override protected void onCreate(Bundle b) { super.onCreate(b); root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(32,32,32,32); setContentView(root); render(); }
    private void render() {
        root.removeAllViews(); TextView title = new TextView(this); title.setText("DocVault Settings"); title.setTextSize(26); title.setTextColor(0xff172b4d); root.addView(title);
        Button lock = new Button(this); lock.setText(SecurityManager.isLockEnabled(this) ? "Change PIN / Disable App Lock" : "Enable App Lock"); root.addView(lock); lock.setOnClickListener(v -> configureLock());
        Button bio = new Button(this); boolean available = BiometricManager.from(this).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS; bio.setText(available ? (SecurityManager.isBiometricEnabled(this) ? "Disable biometric unlock" : "Enable biometric unlock") : "Biometrics unavailable"); bio.setEnabled(available && SecurityManager.hasPin(this)); root.addView(bio); bio.setOnClickListener(v -> { SecurityManager.setBiometricEnabled(this, !SecurityManager.isBiometricEnabled(this)); render(); });
        TextView info = new TextView(this); info.setText("Notifications are checked daily. Documents remain stored locally on this device."); info.setPadding(0,24,0,0); root.addView(info);
    }
    private void configureLock() {
        if (SecurityManager.isLockEnabled(this)) { askCurrentPin(); return; }
        final EditText input = pinField(); new AlertDialog.Builder(this).setTitle("Create PIN").setView(input).setPositiveButton("Save", (d,w) -> { String p=input.getText().toString(); if(p.length()>=4&&p.length()<=6){SecurityManager.savePin(this,p);SecurityManager.setLockEnabled(this,true);render();} }).setNegativeButton("Cancel",null).show();
    }
    private void askCurrentPin() { final EditText input=pinField(); new AlertDialog.Builder(this).setTitle("Enter current PIN").setView(input).setPositiveButton("Continue",(d,w)->{if(SecurityManager.verifyPin(this,input.getText().toString())) showActions(); else Toast.makeText(this,"Incorrect PIN",Toast.LENGTH_SHORT).show();}).setNegativeButton("Cancel",null).show(); }
    private void showActions() { new AlertDialog.Builder(this).setTitle("App Lock").setItems(new String[]{"Change PIN","Disable App Lock"},(d,which)->{if(which==0) changePin(); else {SecurityManager.setLockEnabled(this,false);SecurityManager.setBiometricEnabled(this,false);render();}}).show(); }
    private void changePin() { final EditText input=pinField(); new AlertDialog.Builder(this).setTitle("Create new PIN").setView(input).setPositiveButton("Save",(d,w)->{String p=input.getText().toString(); if(p.length()>=4&&p.length()<=6){SecurityManager.savePin(this,p);Toast.makeText(this,"PIN changed",Toast.LENGTH_SHORT).show();}}).setNegativeButton("Cancel",null).show(); }
    private EditText pinField(){ EditText e=new EditText(this); e.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_VARIATION_PASSWORD); e.setHint("4–6 digits"); return e; }
}
