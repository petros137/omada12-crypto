package gr.ihu.omada12.crypto;

import gr.ihu.omada12.crypto.model.cipher.AesCipher;
import gr.ihu.omada12.crypto.model.cipher.CryptoException;
import gr.ihu.omada12.crypto.model.file.FileCryptoService;
import gr.ihu.omada12.crypto.model.io.ProgressListener;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Υλοποιεί: ENC-01, ENC-02, ENC-03, ENC-05, NFR-01, NFR-05 (τα επίσημα test cases του Παραδοτέου 2)

/**
 * Τα 5 επίσημα test cases του docs/P2/2.4-test-cases.md § 1 (απόφαση #20).
 * Κάθε μέθοδος = μία γραμμή του πίνακα Test Case # · Description · Test Data · Expected Result.
 * Μπαίνουν σταδιακά, μαζί με τον κώδικα που ελέγχουν: TC-02 με το model/file (Ε6),
 * TC-03 με το Secure Vault (Ε7), TC-04/TC-05 με υπογραφή και στεγανογραφία (Ε8).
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
}
