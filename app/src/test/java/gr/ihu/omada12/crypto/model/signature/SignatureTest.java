package gr.ihu.omada12.crypto.model.signature;

import gr.ihu.omada12.crypto.model.cipher.CryptoException;
import gr.ihu.omada12.crypto.model.crypto.Hex;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.PublicKey;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Υλοποιεί: SIG-01, SIG-02, SIG-03, SIG-04, SIG-05, SIG-06 (TC-38 … TC-42 του docs/P2/2.4-test-cases.md)

/** Ψηφιακή υπογραφή αρχείων με Ed25519 (UC-16, UC-17, UC-18, UC-19). */
class SignatureTest {
    private static final char[] KEY_PW = "Κωδικός-Κλειδιού-7".toCharArray();

    @TempDir
    Path dir;

    private Path document;
    private KeyPair keys;

    @BeforeEach
    void setUp() throws Exception {
        document = Files.writeString(dir.resolve("σύμβαση.txt"), "Ο Α πληρώνει τον Β 100 ευρώ.");
        keys = SignatureAlgorithm.generateKeyPair();
    }

    @Test // TC-38: το ιδιωτικό κλειδί ανοίγει μόνο με τον σωστό κωδικό
    void privateKeyIsProtectedByPassword() throws Exception {
        Path keyFile = dir.resolve("me" + PrivateKeyStore.EXTENSION);
        PrivateKeyStore store = new PrivateKeyStore();
        store.save(keys, keyFile, KEY_PW);

        assertEquals(keys.getPublic(), store.load(keyFile, KEY_PW).getPublic());
        CryptoException e = assertThrows(CryptoException.class, () -> store.load(keyFile, "λάθος".toCharArray()));
        assertEquals("error.wrongKeyPassword", e.getMessageKey());
    }

    @Test // TC-40: υπογραφή σε .sig δίπλα στο αρχείο, επαλήθευση με στοιχεία (όνομα, ημερομηνία, αποτύπωμα)
    void signedFileVerifiesAndShowsDetails() throws Exception {
        Path sig = SignatureFileCodec.signatureFileFor(document);
        assertEquals("σύμβαση.txt.sig", sig.getFileName().toString());
        SignatureFileCodec codec = new SignatureFileCodec();
        codec.write(new FileSigner().sign(document, keys), sig);

        VerificationResult result = new SignatureVerifier().verify(document, codec.read(sig), keys.getPublic());
        assertTrue(result.isValid());
        assertEquals("sig.result.valid", result.getMessageKey());
        assertEquals("σύμβαση.txt", result.getRecord().getFileName());
        assertEquals(LocalDate.now(), result.getRecord().getSignedAt().toLocalDate());
        assertEquals(SignatureAlgorithm.fingerprint(keys.getPublic()), result.getRecord().getKeyFingerprint());
    }

    @Test // UC-18 ροή 8a1: αλλαγή ενός byte → «Μη έγκυρη» (το κλειδί ταιριάζει, το αρχείο όχι)
    void oneChangedByteInvalidatesSignature() throws Exception {
        SignatureRecord record = new FileSigner().sign(document, keys);
        byte[] bytes = Files.readAllBytes(document);
        bytes[0] ^= 1;
        Files.write(document, bytes);

        VerificationResult result = new SignatureVerifier().verify(document, record, keys.getPublic());
        assertFalse(result.isValid());
        assertTrue(result.isKeyMatching());
        assertEquals("sig.result.invalid", result.getMessageKey());
    }

    @Test // TC-41 (ροή 8a2): υπογραφή που δεν αντιστοιχεί στο δημόσιο κλειδί
    void otherPublicKeyIsRejected() throws Exception {
        SignatureRecord record = new FileSigner().sign(document, keys);
        VerificationResult result = new SignatureVerifier()
                .verify(document, record, SignatureAlgorithm.generateKeyPair().getPublic());
        assertFalse(result.isValid());
        assertFalse(result.isKeyMatching());
    }

    @Test // TC-39 (ροή 6a1): εξαγωγή/εισαγωγή δημόσιου κλειδιού σε PEM
    void exportedPublicKeyVerifiesSignatures() throws Exception {
        Path pub = dir.resolve("me" + PublicKeyPem.EXTENSION);
        PublicKeyPem pem = new PublicKeyPem();
        pem.export(keys.getPublic(), pub);
        assertTrue(Files.readString(pub).startsWith("-----BEGIN PUBLIC KEY-----"));

        PublicKey imported = pem.importFrom(pub);
        assertTrue(new SignatureVerifier().verify(document, new FileSigner().sign(document, keys), imported).isValid());
        CryptoException e = assertThrows(CryptoException.class, () -> pem.decode("όχι κλειδί"));
        assertEquals("error.notPublicKey", e.getMessageKey());
    }

    @Test // TC-42: γνωστή τιμή SHA-256 του «abc» και σύγκριση αρχείων
    void sha256MatchesKnownValueAndComparesFiles() throws Exception {
        Path abc = Files.write(dir.resolve("abc.txt"), "abc".getBytes(StandardCharsets.US_ASCII));
        FileHasher hasher = new FileHasher();
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", Hex.encode(hasher.sha256(abc)));

        Path copy = Files.copy(abc, dir.resolve("copy.txt"));
        assertTrue(hasher.sameContent(abc, copy));
        assertFalse(hasher.sameContent(abc, document));
    }
}
