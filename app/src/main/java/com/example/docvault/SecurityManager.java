package com.example.docvault;

import android.content.Context;
import android.content.SharedPreferences;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class SecurityManager {
    private static final String PREFS = "docvault_security";
    private static final int ITERATIONS = 120_000;
    private static final int KEY_BITS = 256;
    private SecurityManager() {}

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean isLockEnabled(Context context) { return prefs(context).getBoolean("lock_enabled", false); }
    public static boolean hasPin(Context context) { return prefs(context).contains("pin_hash"); }
    public static boolean isBiometricEnabled(Context context) { return prefs(context).getBoolean("biometric", false); }
    public static void setBiometricEnabled(Context context, boolean enabled) { prefs(context).edit().putBoolean("biometric", enabled).apply(); }
    public static void setLockEnabled(Context context, boolean enabled) { prefs(context).edit().putBoolean("lock_enabled", enabled).apply(); }
    public static long lockDelayMs(Context context) { return prefs(context).getLong("lock_delay", 60_000L); }
    public static void setLockDelayMs(Context context, long delay) { prefs(context).edit().putLong("lock_delay", delay).apply(); }

    public static void savePin(Context context, String pin) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        byte[] hash = derive(pin, salt);
        prefs(context).edit().putString("pin_salt", b64(salt)).putString("pin_hash", b64(hash)).apply();
    }

    public static boolean verifyPin(Context context, String pin) {
        String salt = prefs(context).getString("pin_salt", null);
        String hash = prefs(context).getString("pin_hash", null);
        if (salt == null || hash == null) return false;
        return MessageDigest.isEqual(derive(pin, fromB64(salt)), fromB64(hash));
    }

    private static byte[] derive(String pin, byte[] salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_BITS);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (Exception e) { throw new IllegalStateException("Unable to protect PIN", e); }
    }
    private static String b64(byte[] value) { return Base64.getEncoder().encodeToString(value); }
    private static byte[] fromB64(String value) { return Base64.getDecoder().decode(value.getBytes(StandardCharsets.UTF_8)); }
}
