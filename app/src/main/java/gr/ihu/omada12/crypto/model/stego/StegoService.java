package gr.ihu.omada12.crypto.model.stego;

import gr.ihu.omada12.crypto.model.cipher.CryptoException;
import gr.ihu.omada12.crypto.model.crypto.PasswordBox;
import gr.ihu.omada12.crypto.model.io.AtomicFileWriter;
import gr.ihu.omada12.crypto.model.io.FileProcessor;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;

// Υλοποιεί: STG-01, STG-02, STG-03, STG-04, STG-06, NFR-08

/**
 * Συντονίζει τη στεγανογραφία: διαβάζει την εικόνα, (προαιρετικά) κρυπτογραφεί το μήνυμα με κωδικό,
 * το βάζει στο πλαίσιο StegoFrame, το κρύβει με LSB και γράφει ΠΑΝΤΑ PNG.
 */
public class StegoService {
    private static final long MAX_PIXELS = FileProcessor.MAX_BYTES / Integer.BYTES;
    private final LsbCodec codec = new LsbCodec();
    private final PasswordBox box = new PasswordBox();
    private final FileProcessor files = new FileProcessor();
    private final AtomicFileWriter writer = new AtomicFileWriter();

    public BufferedImage readImage(Path file) throws CryptoException {
        try (ImageInputStream in = ImageIO.createImageInputStream(file.toFile())) {
            if (in == null) throw new CryptoException("error.notImage", file.getFileName());
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) throw new CryptoException("error.notImage", file.getFileName());
            ImageReader reader = readers.next();
            try {
                reader.setInput(in, true, true);
                if (Files.size(file) > FileProcessor.MAX_BYTES || (long) reader.getWidth(0) * reader.getHeight(0) > MAX_PIXELS) {
                    throw new CryptoException("error.fileTooLarge", FileProcessor.MAX_BYTES / (1024 * 1024));
                }
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            throw new CryptoException("error.notImage", file.getFileName());
        }
    }

    /** STG-04: πόσα bytes μηνύματος χωράνε (UTF-8: λατινικός χαρακτήρας = 1 byte, ελληνικός = 2). */
    public long freeBytes(BufferedImage image, boolean encrypted) {
        long free = LsbCodec.capacityBytes(image.getWidth(), image.getHeight()) - StegoFrame.HEADER_LENGTH
                - (encrypted ? PasswordBox.overhead() : 0);
        return Math.max(0, free);
    }

    public static int bytesOf(String text) {
        return text == null ? 0 : text.getBytes(StandardCharsets.UTF_8).length;
    }

    public Path hideText(Path cover, String text, char[] password, Path target) throws CryptoException {
        return hideText(cover, text, password, target, false);
    }

    public Path hideText(Path cover, String text, char[] password, Path target, boolean replace) throws CryptoException {
        if (text == null || text.isEmpty()) throw new CryptoException("error.emptyText");
        Path png = ImageFormatPolicy.asPng(target);
        requireDifferentFile(cover, png);
        return hide(readImage(cover), false, text.getBytes(StandardCharsets.UTF_8), password, png, replace);
    }

    public Path hideFile(Path cover, Path secret, char[] password, Path target) throws CryptoException {
        return hideFile(cover, secret, password, target, false);
    }

    public Path hideFile(Path cover, Path secret, char[] password, Path target, boolean replace) throws CryptoException {
        Path png = ImageFormatPolicy.asPng(target);
        requireDifferentFile(cover, png);
        requireDifferentFile(secret, png);
        BufferedImage image = readImage(cover);
        try {
            long needed = Files.size(secret) + Short.BYTES + bytesOf(secret.getFileName().toString());
            checkCapacity(image, needed, password);
        } catch (IOException e) {
            throw new CryptoException("error.fileRead", secret.getFileName());
        }
        HiddenFile hidden = new HiddenFile(secret.getFileName().toString(), files.read(secret));
        return hide(image, true, hidden.encode(), password, png, replace);
    }

    public RevealedPayload reveal(Path image, char[] password) throws CryptoException {
        BufferedImage img = readImage(image);
        long capacity = LsbCodec.capacityBytes(img.getWidth(), img.getHeight());
        StegoFrame frame = StegoFrame.parseHeader(codec.extract(img, 0, StegoFrame.HEADER_LENGTH), capacity);
        byte[] body = codec.extract(img, StegoFrame.HEADER_LENGTH, frame.getBodyLength());
        if (frame.getKind().isEncrypted()) {
            if (!hasPassword(password)) throw new CryptoException("error.stegoPasswordRequired");
            body = box.open(body, password);
        }
        return new RevealedPayload(frame.getKind(), body);
    }

    private Path hide(BufferedImage cover, boolean isFile, byte[] body, char[] password, Path png, boolean replace)
            throws CryptoException {
        checkCapacity(cover, body.length, password);
        boolean encrypt = hasPassword(password);
        byte[] payload = encrypt ? box.seal(body, password) : body;
        byte[] frame = StegoFrame.build(PayloadKind.of(isFile, encrypt), payload);
        BufferedImage stego = codec.embed(cover, frame);
        AtomicFileWriter.Body output = out -> {
            if (!ImageIO.write(stego, "png", out)) throw new CryptoException("error.fileWrite", png.getFileName());
        };
        if (replace) writer.write(png, output);
        else writer.writeNew(png, output);
        return png;
    }

    private void checkCapacity(BufferedImage cover, long bytes, char[] password) throws CryptoException {
        long free = freeBytes(cover, hasPassword(password));
        if (bytes > free) throw new CryptoException("error.stegoTooLarge", bytes, free);
    }

    private static void requireDifferentFile(Path input, Path output) throws CryptoException {
        try {
            if (input.toAbsolutePath().normalize().equals(output.toAbsolutePath().normalize())
                    || (Files.exists(output) && Files.isSameFile(input, output))) {
                throw new CryptoException("error.sameFile");
            }
        } catch (IOException e) {
            throw new CryptoException("error.fileWrite", output.getFileName());
        }
    }

    private static boolean hasPassword(char[] password) {
        return password != null && password.length > 0;
    }
}
