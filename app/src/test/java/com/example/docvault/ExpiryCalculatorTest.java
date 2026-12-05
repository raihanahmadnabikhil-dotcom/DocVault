package com.example.docvault;

import static org.junit.Assert.assertEquals;
import org.junit.Test;
import java.time.LocalDate;

public class ExpiryCalculatorTest {
    @Test public void missingDateIsNoExpiry() { assertEquals(ExpiryCalculator.Status.NO_EXPIRY, ExpiryCalculator.status("")); }
    @Test public void todayIsExpiringToday() { assertEquals(ExpiryCalculator.Status.EXPIRING_TODAY, ExpiryCalculator.status(LocalDate.now().toString())); }
    @Test public void thirtyDaysIsExpiringSoon() { assertEquals(ExpiryCalculator.Status.EXPIRING_SOON, ExpiryCalculator.status(LocalDate.now().plusDays(30).toString())); }
    @Test public void pastDateIsExpired() { assertEquals(ExpiryCalculator.Status.EXPIRED, ExpiryCalculator.status(LocalDate.now().minusDays(1).toString())); }
}
