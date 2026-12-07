package gr.ihu.omada12.crypto.model.vault;

import gr.ihu.omada12.crypto.model.cipher.CryptoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Duration;

import static gr.ihu.omada12.crypto.model.vault.VaultTest.MASTER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Υλοποιεί: VLT-01, VLT-11, VLT-12 (TC-27, TC-28, TC-36 του docs/P2/2.4-test-cases.md)

/** Δημιουργία, διαχείριση και ξεκλείδωμα θησαυροφυλακίων (UC-07, UC-08, UC-15). */
class VaultManagerTest {
    @TempDir
    Path dir;

    private MutableClock clock;
    private VaultManager manager;

    @BeforeEach
    void setUp() {
        clock = new MutableClock();
        manager = new VaultManager(dir, new VaultStore(), new LoginThrottle(clock));
    }

    @Test // TC-27 (ροές 7a1, 7a3, 7a4): επιβεβαίωση κωδικού, ελάχιστη ισχύς, μη έγκυρο όνομα
    void createValidatesConfirmationAndStrength() throws Exception {
        CryptoException mismatch = assertThrows(CryptoException.class,
                () -> manager.create("a", MASTER, "άλλος".toCharArray()));
        assertEquals("error.passwordMismatch", mismatch.getMessageKey());

        CryptoException weak = assertThrows(CryptoException.class,
                () -> manager.create("a", "123456".toCharArray(), "123456".toCharArray()));
        assertEquals("error.passwordTooWeak", weak.getMessageKey());

        assertThrows(CryptoException.class, () -> manager.create("../κακό", MASTER, MASTER));
        // σε καμία περίπτωση δεν δημιουργήθηκε θησαυροφυλάκιο
        assertTrue(manager.list().isEmpty());
    }

    @Test // TC-28 (ροή 7a2): διπλό όνομα
    void duplicateNameIsRejected() throws Exception {
        manager.create("Εργασία", MASTER, MASTER).lock();
        CryptoException e = assertThrows(CryptoException.class, () -> manager.create("Εργασία", MASTER, MASTER));
        assertEquals("error.vaultExists", e.getMessageKey());
        assertEquals(1, manager.list().size());
    }

    @Test // TC-36: λίστα, μετονομασία, διαγραφή
    void listRenameDelete() throws Exception {
        manager.create("Εργασία", MASTER, MASTER).lock();
        manager.create("Σπίτι", MASTER, MASTER).lock();
        assertEquals(2, manager.list().size());

        manager.rename("Σπίτι", "Οικογένεια");
        assertTrue(manager.list().stream().anyMatch(v -> v.getName().equals("Οικογένεια")));
        assertThrows(CryptoException.class, () -> manager.rename("Εργασία", "Οικογένεια"));

        manager.delete("Εργασία");
        assertEquals(1, manager.list().size());
    }

    @Test // TC-03/TC-37 (VLT-12): μετά από 3 λάθη, αναμονή 30 s (απόφαση #13)
    void threeWrongPasswordsTriggerDelay() throws Exception {
        manager.create("v", MASTER, MASTER).lock();
        for (int i = 0; i < 3; i++) {
            assertThrows(CryptoException.class, () -> manager.unlock("v", "λάθος".toCharArray()));
        }
        CryptoException blocked = assertThrows(CryptoException.class, () -> manager.unlock("v", MASTER));
        assertEquals("error.vaultThrottled", blocked.getMessageKey());
        assertEquals(30L, blocked.getArgs()[0]);

        clock.advance(Duration.ofSeconds(31));
        assertTrue(manager.unlock("v", MASTER).getEntries().isEmpty());
    }
}
