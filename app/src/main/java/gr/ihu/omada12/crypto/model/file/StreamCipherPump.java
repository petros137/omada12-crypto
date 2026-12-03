package gr.ihu.omada12.crypto.model.file;

import gr.ihu.omada12.crypto.model.cipher.CryptoException;
import gr.ihu.omada12.crypto.model.io.ProgressListener;

import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.GeneralSecurityException;

// Υλοποιεί: ENC-10 (πρόοδος και ακύρωση), NFR-06

/** Περνά ένα stream μέσα από Cipher σε κομμάτια των 64 KB, αναφέροντας πρόοδο. */
public class StreamCipherPump {
    static final int CHUNK = 64 * 1024;

    public void pump(InputStream in, OutputStream out, Cipher cipher, long total, ProgressListener listener)
            throws IOException, CryptoException {
        byte[] buffer = new byte[CHUNK];
        long done = 0;
        int n;
        while ((n = in.read(buffer)) != -1) {
            checkCancelled(listener);
            done += n;
            if (done > total) throw new CryptoException("error.corrupted");
            byte[] part = cipher.update(buffer, 0, n);
            if (part != null) out.write(part);
            listener.onProgress(done, total);
        }
        if (done != total) throw new CryptoException("error.corrupted");
        checkCancelled(listener);
        byte[] last = finish(cipher);
        checkCancelled(listener);
        out.write(last);
        checkCancelled(listener);
    }

    static void checkCancelled(ProgressListener listener) throws CryptoException {
        if (listener.isCancelled()) throw new CryptoException("error.cancelled");
    }

    private byte[] finish(Cipher cipher) throws CryptoException {
        try {
            return cipher.doFinal();
        } catch (AEADBadTagException e) {
            throw new CryptoException("error.wrongKeyOrCorrupted", e);
        } catch (GeneralSecurityException e) {
            throw new CryptoException("error.decryptFailed", e);
        }
    }
}
