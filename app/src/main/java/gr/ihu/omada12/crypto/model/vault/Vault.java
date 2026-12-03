package gr.ihu.omada12.crypto.model.vault;

import gr.ihu.omada12.crypto.model.cipher.CryptoException;
import gr.ihu.omada12.crypto.model.io.AtomicFileWriter;
import gr.ihu.omada12.crypto.model.io.FileProcessor;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

// Υλοποιεί: VLT-03, VLT-04, VLT-06, VLT-07, VLT-09, VLT-10, VLT-13, VLT-14

/**
 * Ένα ΞΕΚΛΕΙΔΩΜΕΝΟ θησαυροφυλάκιο. Κάθε αλλαγή (προσθήκη, διαγραφή, ετικέτα)
 * αποθηκεύεται αμέσως κρυπτογραφημένη στο δοχείο. Μετά το lock() τα δεδομένα
 * μηδενίζονται, η αναφορά στο κλειδί αποδεσμεύεται και η πρόσβαση στα αρχεία απορρίπτεται.
 */
public class Vault {
    public static final String EXTENSION = ".o12vault";

    private final Path file;
    private final List<VaultEntry> entries;
    private final VaultStore store;
    private volatile SecretKey key;
    private byte[] salt;

    Vault(Path file, SecretKey key, byte[] salt, List<VaultEntry> entries, VaultStore store) {
        this.file = file;
        this.key = key;
        this.salt = salt;
        this.entries = entries;
        this.store = store;
    }

    public Path getFile() { return file; }

    public String getName() {
        String n = file.getFileName().toString();
        return n.endsWith(EXTENSION) ? n.substring(0, n.length() - EXTENSION.length()) : n;
    }

    public boolean isLocked() { return key == null; }

    public synchronized List<VaultEntry> getEntries() throws CryptoException {
        requireUnlocked();
        return List.copyOf(entries);
    }

    public VaultEntry addFile(Path source, String tag) throws CryptoException {
        byte[] data = new FileProcessor().read(source);
        try {
            return add(source.getFileName().toString(), data, tag);
        } finally {
            Arrays.fill(data, (byte) 0);
        }
    }

    public synchronized VaultEntry add(String name, byte[] data, String tag) throws CryptoException {
        requireUnlocked();
        if (entries.stream().mapToLong(VaultEntry::getSize).sum() + data.length > FileProcessor.MAX_BYTES) {
            throw new CryptoException("error.fileTooLarge", FileProcessor.MAX_BYTES / (1024 * 1024));
        }
        VaultEntry entry = new VaultEntry(UUID.randomUUID().toString(), name, tag, LocalDateTime.now(), data.clone());
        entries.add(entry);
        try {
            store.save(this);
        } catch (CryptoException e) {
            entries.remove(entry); // η μνήμη μένει ίδια με τον δίσκο
            entry.wipe();
            throw e;
        }
        return entry;
    }

    public synchronized void delete(String id) throws CryptoException {
        VaultEntry entry = find(id);
        int index = entries.indexOf(entry);
        entries.remove(entry);
        try {
            store.save(this);
            entry.wipe();
        } catch (CryptoException e) {
            entries.add(index, entry);
            throw e;
        }
    }

    public synchronized void setTag(String id, String tag) throws CryptoException {
        VaultEntry entry = find(id);
        String oldTag = entry.getTag();
        entry.setTag(tag);
        try {
            store.save(this);
        } catch (CryptoException e) {
            entry.setTag(oldTag);
            throw e;
        }
    }

    /** Περιεχόμενο για προεπισκόπηση στη μνήμη, χωρίς εγγραφή στον δίσκο (VLT-14). */
    public synchronized byte[] read(String id) throws CryptoException {
        return find(id).copyData();
    }

    /** Πού θα γραφτεί το αρχείο κατά την εξαγωγή (ο controller ελέγχει αν υπάρχει ήδη, APP-05). */
    public synchronized Path exportTarget(String id, Path directory) throws CryptoException {
        String name = find(id).getName();
        if (name.isBlank() || ".".equals(name) || "..".equals(name)
                || name.indexOf('/') >= 0 || name.indexOf('\\') >= 0 || name.indexOf(':') >= 0) {
            throw new CryptoException("error.vaultCorrupted");
        }
        try {
            Path folder = directory.toRealPath();
            Path target = folder.resolve(name);
            if ((folder.equals(file.toRealPath().getParent()) && name.toLowerCase(Locale.ROOT).endsWith(EXTENSION))
                    || Files.isSymbolicLink(target)
                    || (Files.exists(target) && Files.isSameFile(file, target))) {
                throw new CryptoException("error.sameFile");
            }
            return target;
        } catch (IOException | java.nio.file.InvalidPathException e) {
            throw new CryptoException("error.fileWrite", name);
        }
    }

    public Path export(String id, Path directory) throws CryptoException {
        return export(id, directory, false);
    }

    public synchronized Path export(String id, Path directory, boolean replace) throws CryptoException {
        Path target = exportTarget(id, directory);
        byte[] data = find(id).rawData();
        AtomicFileWriter writer = new AtomicFileWriter();
        if (replace) writer.write(target, out -> out.write(data));
        else writer.writeNew(target, out -> out.write(data));
        return target;
    }

    public synchronized void changePassword(char[] current, char[] next) throws CryptoException {
        requireUnlocked();
        if (!store.matches(current, salt, key)) throw new CryptoException("error.wrongMasterPassword");
        byte[] oldSalt = salt;
        SecretKey oldKey = key;
        byte[] nextSalt = store.newSalt();
        SecretKey nextKey = store.derive(next, nextSalt);
        salt = nextSalt;
        key = nextKey;
        try {
            store.save(this);
        } catch (CryptoException e) {
            salt = oldSalt;
            key = oldKey;
            throw e;
        }
    }

    /** Κλείδωμα: σβήνει περιεχόμενα και κλειδί από τη μνήμη (VLT-07). */
    public synchronized void lock() {
        for (VaultEntry e : entries) e.wipe();
        entries.clear();
        key = null;
        salt = null;
    }

    SecretKey key() { return key; }

    byte[] salt() { return salt; }

    List<VaultEntry> entriesForSave() { return entries; }

    private VaultEntry find(String id) throws CryptoException {
        requireUnlocked();
        for (VaultEntry e : entries) {
            if (e.getId().equals(id)) return e;
        }
        throw new CryptoException("error.vaultEntryMissing");
    }

    private void requireUnlocked() throws CryptoException {
        if (isLocked()) throw new CryptoException("error.vaultLocked");
    }
}
