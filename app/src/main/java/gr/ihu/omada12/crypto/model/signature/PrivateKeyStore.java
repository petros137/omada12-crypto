package gr.ihu.omada12.crypto.model.signature;

import gr.ihu.omada12.crypto.model.cipher.CryptoException;
import gr.ihu.omada12.crypto.model.crypto.PasswordBox;
import gr.ihu.omada12.crypto.model.io.AtomicFileWriter;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Arrays;

// Υλοποιεί: SIG-01 (το ιδιωτικό κλειδί προστατεύεται με κωδικό), NFR-03

/**
 * Αρχείο ιδιωτικού κλειδιού (.o12key): "O12K" + PasswordBox( μήκος + PKCS#8 ιδιωτικό + X.509 δημόσιο ).
 * Κρατάμε και το δημόσιο μέσα, ώστε η υπογραφή να γράφει το αποτύπωμά του (SIG-06).
 * Το ιδιωτικό κλειδί δεν γράφεται ΠΟΤΕ στον δίσκο χωρίς κρυπτογράφηση.
 */
public class PrivateKeyStore {
    public static final String EXTENSION = ".o12key";
    private static final byte[] MAGIC = {'O', '1', '2', 'K'};
    private static final int MAX_FILE_BYTES = 16 * 1024;

    private final PasswordBox box = new PasswordBox();
    private final AtomicFileWriter writer = new AtomicFileWriter();

    public void save(KeyPair pair, Path file, char[] password) throws CryptoException {
        byte[] priv = pair.getPrivate().getEncoded();
        byte[] pub = pair.getPublic().getEncoded();
        byte[] plain = ByteBuffer.allocate(4 + priv.length + pub.length).putInt(priv.length).put(priv).put(pub).array();
        try {
            byte[] sealed = box.seal(plain, password);
            writer.writeNew(file, out -> {
                out.write(MAGIC);
                out.write(sealed);
            });
        } finally {
            Arrays.fill(priv, (byte) 0);
            Arrays.fill(plain, (byte) 0);
        }
    }

    public KeyPair load(Path file, char[] password) throws CryptoException {
        byte[] all;
        try (InputStream in = Files.newInputStream(file)) {
            all = in.readNBytes(MAX_FILE_BYTES + 1);
        } catch (IOException e) {
            throw new CryptoException("error.fileRead", file.getFileName());
        }
        if (all.length <= MAGIC.length + PasswordBox.overhead() || all.length > MAX_FILE_BYTES
                || !Arrays.equals(Arrays.copyOf(all, MAGIC.length), MAGIC)) {
            throw new CryptoException("error.notPrivateKey");
        }
        byte[] plain;
        try {
            plain = box.open(Arrays.copyOfRange(all, MAGIC.length, all.length), password);
        } catch (CryptoException e) {
            throw new CryptoException("error.wrongKeyPassword");
        }
        return decode(plain);
    }

    private KeyPair decode(byte[] plain) throws CryptoException {
        byte[] priv = null;
        try {
            ByteBuffer buf = ByteBuffer.wrap(plain);
            int privateLength = buf.getInt();
            if (privateLength <= 0 || privateLength >= buf.remaining()) {
                throw new CryptoException("error.notPrivateKey");
            }
            priv = new byte[privateLength];
            buf.get(priv);
            byte[] pub = new byte[buf.remaining()];
            buf.get(pub);
            KeyFactory kf = SignatureAlgorithm.keyFactory();
            return new KeyPair(kf.generatePublic(new X509EncodedKeySpec(pub)),
                    kf.generatePrivate(new PKCS8EncodedKeySpec(priv)));
        } catch (GeneralSecurityException | RuntimeException e) {
            throw new CryptoException("error.notPrivateKey");
        } finally {
            if (priv != null) Arrays.fill(priv, (byte) 0);
            Arrays.fill(plain, (byte) 0);
        }
    }
}
