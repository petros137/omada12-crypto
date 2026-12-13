package gr.ihu.omada12.crypto.model.signature;

import gr.ihu.omada12.crypto.model.cipher.CryptoException;
import gr.ihu.omada12.crypto.model.io.AtomicFileWriter;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.PublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

// Υλοποιεί: SIG-04

/**
 * Εξαγωγή/εισαγωγή δημόσιου κλειδιού στην πρότυπη μορφή PEM (κείμενο),
 * ώστε να σταλεί σε άλλον χρήστη που θα επαληθεύει τις υπογραφές μας.
 */
public class PublicKeyPem {
    public static final String EXTENSION = ".pub";
    private static final String BEGIN = "-----BEGIN PUBLIC KEY-----";
    private static final String END = "-----END PUBLIC KEY-----";
    private static final int MAX_FILE_BYTES = 16 * 1024;
    private final AtomicFileWriter writer = new AtomicFileWriter();

    public String encode(PublicKey key) {
        String b64 = Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII)).encodeToString(key.getEncoded());
        return BEGIN + "\n" + b64 + "\n" + END + "\n";
    }

    public PublicKey decode(String pem) throws CryptoException {
        String text = pem == null ? "" : pem.strip();
        if (!text.startsWith(BEGIN) || !text.endsWith(END) || text.length() <= BEGIN.length() + END.length()) {
            throw new CryptoException("error.notPublicKey");
        }
        String body = text.substring(BEGIN.length(), text.length() - END.length()).replaceAll("\\s", "");
        try {
            byte[] der = Base64.getDecoder().decode(body);
            return SignatureAlgorithm.keyFactory().generatePublic(new X509EncodedKeySpec(der));
        } catch (IllegalArgumentException | GeneralSecurityException e) {
            throw new CryptoException("error.notPublicKey");
        }
    }

    public void export(PublicKey key, Path file) throws CryptoException {
        writer.write(file, out -> out.write(encode(key).getBytes(StandardCharsets.US_ASCII)));
    }

    public void exportNew(PublicKey key, Path file) throws CryptoException {
        writer.writeNew(file, out -> out.write(encode(key).getBytes(StandardCharsets.US_ASCII)));
    }

    public PublicKey importFrom(Path file) throws CryptoException {
        try (InputStream in = Files.newInputStream(file)) {
            byte[] data = in.readNBytes(MAX_FILE_BYTES + 1);
            if (data.length > MAX_FILE_BYTES) throw new CryptoException("error.notPublicKey");
            return decode(new String(data, StandardCharsets.US_ASCII));
        } catch (IOException e) {
            throw new CryptoException("error.fileRead", file.getFileName());
        }
    }
}
