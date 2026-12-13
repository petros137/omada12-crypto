package gr.ihu.omada12.crypto.model.signature;

import gr.ihu.omada12.crypto.model.cipher.CryptoException;
import gr.ihu.omada12.crypto.model.io.AtomicFileWriter;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

// Υλοποιεί: SIG-02 (ξεχωριστό αρχείο .sig), SIG-06

/**
 * Το .sig είναι απλό κείμενο «κλειδί=τιμή», ώστε να ανοίγει και με Notepad:
 * <pre>
 * format=omada12-signature-v1
 * algorithm=Ed25519
 * file=report.pdf
 * signedAt=2026-10-22T14:03:11
 * keyFingerprint=1a2b 3c4d …
 * signature=Base64…
 * </pre>
 */
public class SignatureFileCodec {
    public static final String EXTENSION = ".sig";
    private static final String FORMAT = "omada12-signature-v1";
    private static final int MAX_FILE_BYTES = 16 * 1024;
    private final AtomicFileWriter writer = new AtomicFileWriter();

    public String encode(SignatureRecord r) {
        return "format=" + FORMAT + "\n"
                + "algorithm=" + SignatureAlgorithm.NAME + "\n"
                + "file=" + r.getFileName().replaceAll("\\R", " ") + "\n"
                + "signedAt=" + r.getSignedAt() + "\n"
                + "keyFingerprint=" + r.getKeyFingerprint() + "\n"
                + "signature=" + Base64.getEncoder().encodeToString(r.getSignature()) + "\n";
    }

    public SignatureRecord decode(String text) throws CryptoException {
        Map<String, String> values = new HashMap<>();
        for (String line : text.split("\\R")) {
            int eq = line.indexOf('=');
            if (eq > 0 && values.putIfAbsent(line.substring(0, eq).trim(), line.substring(eq + 1).trim()) != null) {
                throw new CryptoException("error.notSignature");
            }
        }
        if (!FORMAT.equals(values.get("format")) || !SignatureAlgorithm.NAME.equals(values.get("algorithm"))
                || !values.containsKey("file") || !values.containsKey("keyFingerprint")) {
            throw new CryptoException("error.notSignature");
        }
        try {
            return new SignatureRecord(values.get("file"), LocalDateTime.parse(values.get("signedAt")),
                    values.get("keyFingerprint"), Base64.getDecoder().decode(values.get("signature")));
        } catch (RuntimeException e) {
            throw new CryptoException("error.notSignature");
        }
    }

    public void write(SignatureRecord record, Path file) throws CryptoException {
        write(record, file, false);
    }

    public void write(SignatureRecord record, Path file, boolean replace) throws CryptoException {
        byte[] data = encode(record).getBytes(StandardCharsets.UTF_8);
        if (replace) writer.write(file, out -> out.write(data));
        else writer.writeNew(file, out -> out.write(data));
    }

    public SignatureRecord read(Path file) throws CryptoException {
        try (InputStream in = Files.newInputStream(file)) {
            byte[] data = in.readNBytes(MAX_FILE_BYTES + 1);
            if (data.length > MAX_FILE_BYTES) throw new CryptoException("error.notSignature");
            return decode(new String(data, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new CryptoException("error.fileRead", file.getFileName());
        }
    }

    /** report.pdf → report.pdf.sig */
    public static Path signatureFileFor(Path file) {
        return file.resolveSibling(file.getFileName() + EXTENSION);
    }
}
