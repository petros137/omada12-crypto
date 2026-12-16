package gr.ihu.omada12.crypto.model.stego;

import gr.ihu.omada12.crypto.model.cipher.CryptoException;

import java.nio.charset.StandardCharsets;

// Υλοποιεί: STG-02, STG-06

/** Ό,τι βρέθηκε κρυμμένο στην εικόνα: κείμενο ή αρχείο. */
public class RevealedPayload {
    private final PayloadKind kind;
    private final HiddenFile file;
    private final String text;

    public RevealedPayload(PayloadKind kind, byte[] body) throws CryptoException {
        this.kind = kind;
        this.file = kind.isFile() ? HiddenFile.decode(body) : null;
        this.text = kind.isFile() ? "" : new String(body, StandardCharsets.UTF_8);
    }

    public PayloadKind getKind() { return kind; }

    public boolean isFile() { return kind.isFile(); }

    public String getText() { return text; }

    public HiddenFile getFile() { return file; }
}
