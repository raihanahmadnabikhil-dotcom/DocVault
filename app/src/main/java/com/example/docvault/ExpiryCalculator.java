package com.example.docvault;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

public final class ExpiryCalculator {
    public enum Status { VALID, EXPIRING_SOON, EXPIRING_TODAY, EXPIRED, NO_EXPIRY }
    private ExpiryCalculator() {}
    public static Status status(String value) {
        if (value == null || value.trim().isEmpty()) return Status.NO_EXPIRY;
        try {
            long days = ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(value));
            if (days < 0) return Status.EXPIRED;
            if (days == 0) return Status.EXPIRING_TODAY;
            if (days <= 30) return Status.EXPIRING_SOON;
            return Status.VALID;
        } catch (DateTimeParseException e) { return Status.NO_EXPIRY; }
    }
    public static long daysRemaining(String value) {
        try { return ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(value)); }
        catch (Exception e) { return Long.MIN_VALUE; }
    }
}
