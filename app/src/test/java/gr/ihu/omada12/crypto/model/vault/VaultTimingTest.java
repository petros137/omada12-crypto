package gr.ihu.omada12.crypto.model.vault;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Υλοποιεί: VLT-08, VLT-12 (TC-34, TC-37 του docs/P2/2.4-test-cases.md)

/** Αυτόματο κλείδωμα λόγω αδράνειας και καθυστέρηση μετά από λάθη, με «ψεύτικο» ρολόι (MutableClock). */
class VaultTimingTest {

    @Test // TC-37: καμία αναμονή μέχρι το 2ο λάθος, 30 s μετά το 3ο, 60 s μετά το 4ο, 0 μετά το σωστό (απόφαση #13)
    void throttleDoublesDelayAfterEachExtraFailure() {
        MutableClock clock = new MutableClock();
        LoginThrottle throttle = new LoginThrottle(clock);
        throttle.recordFailure("v");
        throttle.recordFailure("v");
        assertEquals(0, throttle.remainingSeconds("v"));
        throttle.recordFailure("v");
        assertEquals(30, throttle.remainingSeconds("v"));
        throttle.recordFailure("v");
        assertEquals(60, throttle.remainingSeconds("v"));
        throttle.recordSuccess("v");
        assertEquals(0, throttle.remainingSeconds("v"));
    }

    @Test // TC-34: δεν κλειδώνει στα 4 λεπτά μετά την ενέργεια, κλειδώνει στα 5 (απόφαση #14)
    void sessionLocksAfterIdleTimeout(@TempDir Path dir) throws Exception {
        MutableClock clock = new MutableClock();
        VaultSession session = new VaultSession(new InactivityTimer(clock, Duration.ofMinutes(5)));
        Vault vault = new VaultStore().create(dir.resolve("t" + Vault.EXTENSION), VaultTest.MASTER);
        session.open(vault);

        clock.advance(Duration.ofMinutes(4));
        session.touch();
        clock.advance(Duration.ofMinutes(4));
        assertFalse(session.lockIfIdle());

        clock.advance(Duration.ofMinutes(1));
        assertTrue(session.lockIfIdle());
        assertTrue(vault.isLocked());
        assertFalse(session.isOpen());
    }

    @Test // TC-34: με χρόνο 0 δεν κλειδώνει ποτέ
    void zeroTimeoutNeverExpires() {
        MutableClock clock = new MutableClock();
        InactivityTimer timer = new InactivityTimer(clock, Duration.ZERO);
        clock.advance(Duration.ofHours(10));
        assertFalse(timer.isExpired());
    }
}
