package gr.ihu.omada12.crypto.model.file;

import gr.ihu.omada12.crypto.model.cipher.CryptoException;
import gr.ihu.omada12.crypto.model.io.ProgressListener;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

// Υλοποιεί: ENC-11

/**
 * Μαζική κρυπτογράφηση πολλών αρχείων ή ολόκληρου φακέλου.
 * Η δομή υποφακέλων διατηρείται στον φάκελο εξόδου. Αν ένα αρχείο αποτύχει,
 * καταγράφεται και η διαδικασία συνεχίζει με τα υπόλοιπα.
 */
public class BatchEncryptor {
    private final FileCryptoService service;

    public BatchEncryptor(FileCryptoService service) {
        this.service = service;
    }

    /** Όλα τα κανονικά αρχεία του φακέλου (αναδρομικά), εκτός από όσα είναι ήδη .enc */
    public List<Path> collect(Path folder) throws CryptoException {
        try (Stream<Path> walk = Files.walk(folder)) {
            return walk.filter(Files::isRegularFile)
                    .filter(p -> !p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(FileCryptoService.EXTENSION))
                    .sorted()
                    .collect(Collectors.toList());
        } catch (IOException | UncheckedIOException e) {
            throw new CryptoException("error.fileRead", folder.getFileName());
        }
    }

    /**
     * @param baseDir φάκελος αναφοράς για τις σχετικές διαδρομές (null = μόνο το όνομα του αρχείου)
     */
    public BatchReport encryptAll(List<Path> files, Path baseDir, Path outputDir, char[] password,
                                  ProgressListener listener) throws CryptoException {
        BatchReport report = new BatchReport();
        for (int i = 0; i < files.size(); i++) {
            checkCancelled(listener);
            int completed = i;
            Path source = files.get(i);
            Path target = FileCryptoService.encryptedName(outputDir.resolve(relative(baseDir, source)));
            try {
                Files.createDirectories(target.getParent());
                service.encryptNew(source, target, password, new ProgressListener() {
                    @Override public void onProgress(long done, long total) {
                        long fraction = total > 0 ? 1000 * done / total : 0;
                        listener.onProgress(1000L * completed + fraction, 1000L * files.size());
                    }

                    @Override public boolean isCancelled() { return listener.isCancelled(); }
                });
                report.addSuccess(target);
            } catch (CryptoException e) {
                if ("error.cancelled".equals(e.getMessageKey())) throw new CryptoException("enc.file.batchCancelled");
                report.addFailure(source, e.getMessageKey());
            } catch (IOException e) {
                report.addFailure(source, "error.fileWrite");
            }
            listener.onProgress(1000L * (i + 1), 1000L * files.size());
        }
        return report;
    }

    private void checkCancelled(ProgressListener listener) throws CryptoException {
        if (listener.isCancelled()) throw new CryptoException("enc.file.batchCancelled");
    }

    private Path relative(Path baseDir, Path source) {
        if (baseDir != null && source.startsWith(baseDir)) return baseDir.relativize(source);
        return source.getFileName();
    }
}
