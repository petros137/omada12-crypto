package gr.ihu.omada12.crypto.model.stego;

import gr.ihu.omada12.crypto.model.cipher.CryptoException;

import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

// Υλοποιεί: STG-06

/** Μικρό αρχείο μέσα σε εικόνα: μήκος ονόματος (2) + όνομα UTF-8 + περιεχόμενο. */
public class HiddenFile {
    private final String name;
    private final byte[] data;

    public HiddenFile(String name, byte[] data) {
        this.name = name;
        this.data = data;
    }

    public String getName() { return name; }
    public int getSize() { return data.length; }

    public byte[] getData() { return data.clone(); }

    public byte[] encode() throws CryptoException {
        byte[] n = name.getBytes(StandardCharsets.UTF_8);
        if (!isFileName(name) || n.length > 0xFFFF) throw new CryptoException("error.fileRead", name);
        return ByteBuffer.allocate(2 + n.length + data.length).putShort((short) n.length).put(n).put(data).array();
    }

    public static HiddenFile decode(byte[] bytes) throws CryptoException {
        try {
            ByteBuffer buf = ByteBuffer.wrap(bytes);
            int nameLength = buf.getShort() & 0xFFFF;
            if (nameLength == 0 || nameLength > buf.remaining()) {
                throw new CryptoException("error.noHiddenMessage");
            }
            byte[] n = new byte[nameLength];
            buf.get(n);
            String name = new String(n, StandardCharsets.UTF_8);
            if (!isFileName(name)) throw new CryptoException("error.noHiddenMessage");
            byte[] data = new byte[buf.remaining()];
            buf.get(data);
            return new HiddenFile(name, data);
        } catch (BufferUnderflowException e) {
            throw new CryptoException("error.noHiddenMessage");
        }
    }

    private static boolean isFileName(String name) {
        return !name.isBlank() && !".".equals(name) && !"..".equals(name) && name.indexOf('/') < 0
                && name.indexOf('\\') < 0 && name.indexOf(':') < 0
                && name.chars().noneMatch(Character::isISOControl);
    }
}
