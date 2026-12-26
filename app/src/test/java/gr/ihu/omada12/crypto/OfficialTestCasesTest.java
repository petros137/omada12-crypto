package gr.ihu.omada12.crypto;

import gr.ihu.omada12.crypto.model.cipher.AesCipher;
import gr.ihu.omada12.crypto.model.cipher.CryptoException;
import gr.ihu.omada12.crypto.model.file.FileCryptoService;
import gr.ihu.omada12.crypto.model.io.ProgressListener;
import gr.ihu.omada12.crypto.model.signature.FileSigner;
import gr.ihu.omada12.crypto.model.signature.SignatureAlgorithm;
import gr.ihu.omada12.crypto.model.signature.SignatureRecord;
import gr.ihu.omada12.crypto.model.signature.SignatureVerifier;
import gr.ihu.omada12.crypto.model.signature.VerificationResult;
import gr.ihu.omada12.crypto.model.stego.StegoService;
import gr.ihu.omada12.crypto.model.vault.LoginThrottle;
import gr.ihu.omada12.crypto.model.vault.MutableClock;
import gr.ihu.omada12.crypto.model.vault.VaultManager;
import gr.ihu.omada12.crypto.model.vault.VaultStore;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Υλοποιεί: ENC-01, ENC-02, ENC-03, ENC-05, VLT-02, VLT-12, SIG-02, SIG-03, SIG-06, NFR-01, NFR-05 (τα επίσημα test cases του Παραδοτέου 2)

/**
 * Τα 5 επίσημα test cases του docs/P2/2.4-test-cases.md § 1 (απόφαση #20).
 * Κάθε μέθοδος = μία γραμμή του πίνακα Test Case # · Description · Test Data · Expected Result.
 * Μπαίνουν σταδιακά, μαζί με τον κώδικα που ελέγχουν: TC-02 με το model/file (Ε6),
 * TC-03 με το Secure Vault (Ε7), TC-04 με την υπογραφή (PR #23, 13/12), TC-05 με τη στεγανογραφία (PR #26).
 */
class OfficialTestCasesTest {

    @TempDir
    Path dir;

    @Test
    @DisplayName("TC-01 · UC-01/UC-02 · Κρυπτογράφηση και αποκρυπτογράφηση κειμένου με κωδικό (AES-256)")
    void tc01TextRoundTrip() throws CryptoException {
        AesCipher aes = new AesCipher();
        String cipherText = aes.encrypt("Καλημέρα κόσμε", "Κωδικός-2026");
        assertNotEquals("Καλημέρα κόσμε", cipherText);
        assertEquals("Καλημέρα κόσμε", aes.decrypt(cipherText, "Κωδικός-2026"));
    }

    @Test
    @DisplayName("TC-02 · UC-04 εναλλακτική ροή 8a1 · Λάθος κωδικός σε αρχείο .enc: μήνυμα και κανένα αρχείο εξόδου")
    void tc02WrongPasswordCreatesNoFile() throws Exception {
        FileCryptoService service = new FileCryptoService();
        Path pdf = Files.write(dir.resolve("report.pdf"), new byte[50_000]);
        Path enc = dir.resolve("report.pdf.enc");
        service.encrypt(pdf, enc, "Σωστός-1".toCharArray(), ProgressListener.NONE);
        byte[] encBefore = Files.readAllBytes(enc);
        Path out = dir.resolve("out.pdf");

        CryptoException e = assertThrows(CryptoException.class,
                () -> service.decrypt(enc, out, "Λάθος-2".toCharArray(), ProgressListener.NONE));
        assertEquals("error.wrongKeyOrCorrupted", e.getMessageKey());
        assertFalse(Files.exists(out));
        // το .enc μένει ανέπαφο (Expected του TC-02)
        assertArrayEquals(encBefore, Files.readAllBytes(enc));
    }

    @Test
    @DisplayName("TC-03 · UC-08 ροές 7a1/5a1 · 3 λάθος κύριοι κωδικοί → αναμονή 30 s, μετά ξεκλείδωμα με τον σωστό")
    void tc03VaultThrottling() throws Exception {
        // «ψεύτικο» ρολόι: το test δεν περιμένει πραγματικά 30 δευτερόλεπτα
        MutableClock clock = new MutableClock();
        VaultManager vaults = new VaultManager(dir, new VaultStore(), new LoginThrottle(clock));
        char[] master = "Θησαυρός-2026-Ασφαλής!".toCharArray();
        vaults.create("Προσωπικά", master, master).lock();

        for (int i = 0; i < 3; i++) {
            CryptoException wrong = assertThrows(CryptoException.class,
                    () -> vaults.unlock("Προσωπικά", "λάθος".toCharArray()));
            assertEquals("error.wrongMasterPassword", wrong.getMessageKey());
        }
        // 4η προσπάθεια αμέσως, ακόμη και με τον σωστό κωδικό: αναμονή 30 s (απόφαση #13)
        CryptoException e = assertThrows(CryptoException.class, () -> vaults.unlock("Προσωπικά", master));
        assertEquals("error.vaultThrottled", e.getMessageKey());
        assertEquals(30L, e.getArgs()[0]);

        clock.advance(Duration.ofSeconds(31));
        assertTrue(vaults.unlock("Προσωπικά", master).getEntries().isEmpty());
    }

    @Test
    @DisplayName("TC-04 · UC-18 ροή 8a1 · Αλλαγή «100» → «900» μετά την υπογραφή → «Μη έγκυρη»")
    void tc04TamperedFileFailsVerification() throws Exception {
        Path doc = Files.writeString(dir.resolve("symvasi.txt"), "Ο Α πληρώνει στον Β 100 ευρώ.");
        KeyPair keys = SignatureAlgorithm.generateKeyPair();
        SignatureRecord record = new FileSigner().sign(doc, keys);

        // πριν από την αλλαγή: έγκυρη, με το αποτύπωμα του κλειδιού που υπέγραψε
        VerificationResult before = new SignatureVerifier().verify(doc, record, keys.getPublic());
        assertTrue(before.isValid());
        assertEquals("sig.result.valid", before.getMessageKey());
        assertEquals(SignatureAlgorithm.fingerprint(keys.getPublic()), before.getRecord().getKeyFingerprint());

        // ένα ψηφίο αλλάζει → αλλάζει όλο το SHA-256 → η υπογραφή δεν ταιριάζει
        Files.writeString(doc, "Ο Α πληρώνει στον Β 900 ευρώ.");
        VerificationResult after = new SignatureVerifier().verify(doc, record, keys.getPublic());
        assertFalse(after.isValid());
        assertEquals("sig.result.invalid", after.getMessageKey());
    }

    @Test
    @DisplayName("TC-05 · UC-20/UC-21 · Απόκρυψη και ανάκτηση μηνύματος σε PNG· μήνυμα που δεν χωράει απορρίπτεται")
    void tc05StegoHideRevealAndCapacity() throws Exception {
        Path cover = dir.resolve("cover.png");
        ImageIO.write(new BufferedImage(64, 64, BufferedImage.TYPE_INT_RGB), "png", cover.toFile());
        StegoService stego = new StegoService();

        // η έξοδος είναι πάντα PNG, ακόμη κι αν ζητηθεί .jpg (απόφαση 16)
        Path out = stego.hideText(cover, "Συνάντηση στις 8", null, dir.resolve("out.jpg"));
        assertTrue(out.toString().endsWith(".png"));
        assertEquals("Συνάντηση στις 8", stego.reveal(out, null).getText());

        // 64×64×3 bit = 1536 bytes χωρητικότητα· ένα μήνυμα τόσο μεγάλο δεν χωράει μαζί με την κεφαλίδα
        String tooLong = "x".repeat(64 * 64 * 3 / 8);
        CryptoException e = assertThrows(CryptoException.class, () -> stego.hideText(cover, tooLong, null, out));
        assertEquals("error.stegoTooLarge", e.getMessageKey());
    }
}
