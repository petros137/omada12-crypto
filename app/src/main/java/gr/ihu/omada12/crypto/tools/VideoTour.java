package gr.ihu.omada12.crypto.tools;

import gr.ihu.omada12.crypto.model.signature.PrivateKeyStore;
import gr.ihu.omada12.crypto.view.AppContext;
import gr.ihu.omada12.crypto.view.ExitGuard;
import gr.ihu.omada12.crypto.view.FileDialogs;
import gr.ihu.omada12.crypto.view.FileFilter;
import gr.ihu.omada12.crypto.view.Screen;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.SnapshotParameters;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DialogPane;
import javafx.scene.control.ListView;
import javafx.scene.control.TextInputControl;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.scene.transform.Transform;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicReference;

// Υλοποιεί: (εργαλείο ανάπτυξης: εγγραφή του tutorial video του 2.7 από την πραγματική διεπαφή)

/**
 * Παίζει το σενάριο του 2.7 (8 σκηνές) πάνω στην πραγματική εφαρμογή και το γράφει σε MP4 1920×1080.
 * Τα καρέ βγαίνουν με snapshot της σκηνής JavaFX (δεν χρειάζεται να φαίνεται το παράθυρο) και πηγαίνουν στο ffmpeg.
 * Ένας ζωγραφισμένος κέρσορας δείχνει πού «πατά» ο χρήστης. Γράφει και δύο αρχεία υπότιτλων: τίτλους σκηνών
 * (καίγονται στο video) και το κείμενο της αφήγησης (για τη φωνή ή για το YouTube).
 */
public class VideoTour {
    private static final int SCENE_W = 1280;
    private static final int SCENE_H = 720;
    private static final double SCALE = 1.5;
    private static final int OUT_W = (int) (SCENE_W * SCALE);
    private static final int OUT_H = (int) (SCENE_H * SCALE);
    private static final int FPS = 15;

    private final AppContext ctx;
    private final Stage stage;
    private final Path outDir;
    private final Path data;
    private final UiRobot robot;
    private final TourFileDialogs files;
    private final List<String> captions = new ArrayList<>();
    private final List<String> narration = new ArrayList<>();

    private volatile double cursorX = SCENE_W / 2.0;
    private volatile double cursorY = SCENE_H / 2.0;
    private volatile long clickUntil;
    private volatile boolean recording;
    private long start;
    private long sceneStart;
    private int sceneNo;

    public VideoTour(AppContext ctx, Path outDir) {
        this.ctx = ctx;
        this.stage = ctx.getStage();
        this.outDir = outDir;
        this.data = Path.of(System.getProperty("omada12.home"), "Έγγραφα");
        this.robot = new UiRobot(stage);
        this.files = new TourFileDialogs(ctx);
    }

    /** Καλείται από το νήμα JavaFX· το σενάριο τρέχει σε δικό του νήμα. */
    public void run() {
        Thread script = new Thread(() -> {
            int code = 0;
            try {
                prepare();
                Thread recorder = startRecorder();
                tour();
                recording = false;
                recorder.join();
                writeSrt("titloi.srt", captions);
                writeSrt("afigisi.srt", narration);
                System.out.println("VIDEO OK -> " + outDir.toAbsolutePath());
            } catch (Exception | Error e) {
                e.printStackTrace();
                code = 1;
            }
            System.exit(code);
        }, "video-tour");
        script.setDaemon(true);
        script.start();
    }

    // ------------------------------------------------------------------ προετοιμασία

    private void prepare() throws Exception {
        Files.createDirectories(outDir);
        Files.createDirectories(data);
        Files.createDirectories(data.resolve("Κλειδιά"));
        ctx.setFileDialogs(files);
        robot.fx(() -> {
            ctx.getSettings().setTutorialDone(true);
            double dw = stage.getWidth() - stage.getScene().getWidth();
            double dh = stage.getHeight() - stage.getScene().getHeight();
            stage.setMinWidth(0);
            stage.setMinHeight(0);
            stage.setWidth(SCENE_W + dw);
            stage.setHeight(SCENE_H + dh);
        });
        Thread.sleep(500);

        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 18);
                cs.newLineAtOffset(72, 700);
                cs.showText("Annual report 2026 - demo document");
                cs.endText();
            }
            doc.save(data.resolve("report.pdf").toFile());
        }
        Files.writeString(data.resolve("symvasi.txt"), "Ο Α πληρώνει στον Β 100 ευρώ.", StandardCharsets.UTF_8);
        Files.writeString(data.resolve("simeioseis.txt"), "Λίστα για το ταξίδι: διαβατήριο, εισιτήρια.", StandardCharsets.UTF_8);
        ImageIO.write(landscape(480, 320), "png", data.resolve("photo.png").toFile());
        Files.copy(data.resolve("photo.png"), data.resolve("diakopes.png"));
    }

    /** Απλό «τοπίο» (ουρανός, ήλιος, βουνό) για εικόνα-φορέα. */
    private static BufferedImage landscape(int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int r = 90 + y * 100 / h;
                int g = 150 + y * 60 / h;
                int b = 235 - y * 40 / h;
                double sun = Math.hypot(x - w * 0.75, y - h * 0.28);
                if (sun < 38) {
                    r = 255;
                    g = 214;
                    b = 90;
                }
                if (y > h * 0.62 - Math.abs(x - w * 0.35) * 0.5 || y > h * 0.8) {
                    r = 60 + (x * 7 + y * 3) % 25;
                    g = 120 + (x * 5 + y * 11) % 30;
                    b = 70;
                }
                img.setRGB(x, y, (r << 16) | (g << 8) | b);
            }
        }
        return img;
    }

    // ------------------------------------------------------------------ το σενάριο

    private void tour() throws Exception {
        String pw = "Κωδικός-2026";

        scene("1 · Αρχική οθόνη", 18,
                "Η εφαρμογή της Ομάδας 12 προστατεύει κείμενα και αρχεία. Έχει 6 ενότητες, μία κάρτα για καθεμία. Όλα δουλεύουν χωρίς σύνδεση στο internet.");
        show(Screen.HOME);
        pause(2500);
        for (String tile : new String[] {"encryptionTile", "vaultTile", "signatureTile", "stegoTile", "labTile", "generalTile"}) {
            moveTo(tile);
            pause(700);
        }
        endScene();

        scene("2 · Κρυπτογράφηση κειμένου · UC-01, UC-02 · TC-01", 38,
                "Με AES-256 και κωδικό, το κείμενο γίνεται μια σειρά χαρακτήρων που δεν διαβάζεται. Με τον ίδιο κωδικό επιστρέφει αυτούσιο. Κάθε φορά μπαίνει νέο τυχαίο salt, άρα το ίδιο κείμενο δίνει άλλο αποτέλεσμα.");
        click("encryptionTile");
        pause(800);
        typeInto("inputArea", "Καλημέρα κόσμε");
        typeInto("passwordField", pw);
        click("encryptButton");
        robot.waitIdle();
        pause(2500);
        click("swapButton");
        pause(600);
        click("decryptButton");
        robot.waitIdle();
        pause(2500);
        narrate("Ο Caesar είναι εκπαιδευτικός αλγόριθμος, όχι για πραγματική χρήση: «HELLO» με κλειδί 3 γίνεται «KHOOR».");
        moveTo("algorithmBox");
        robot.fx(() -> setCombo("algorithmBox", "Caesar"));
        pause(600);
        typeInto("keyField", "3");
        typeInto("inputArea", "HELLO");
        click("encryptButton");
        robot.waitIdle();
        pause(2500);
        endScene();

        scene("3 · Κρυπτογράφηση αρχείου · UC-03, UC-04 · TC-02", 38,
                "Το αρχείο γίνεται .enc. Αν δώσω λάθος κωδικό, βλέπω μήνυμα και δεν δημιουργείται κανένα αρχείο, ούτε μισό. Με τον σωστό κωδικό επιστρέφει το αρχικό.");
        selectTab(1);
        files.many(List.of(data.resolve("report.pdf")));
        clickText("enc.file.chooseFiles");
        typeInto("passwordField", "Σωστός-1");
        typeInto("confirmField", "Σωστός-1");
        files.save(data.resolve("report.pdf.enc"));
        clickText("enc.encrypt");
        robot.waitIdle();
        pause(2500);
        files.many(List.of(data.resolve("report.pdf.enc")));
        clickText("enc.file.chooseFiles");
        typeInto("passwordField", "Λάθος-2");
        typeInto("confirmField", "");
        files.save(data.resolve("report-anoigma.pdf"));
        clickText("enc.decrypt");
        robot.waitIdle();
        pause(3500);
        typeInto("passwordField", "Σωστός-1");
        files.save(data.resolve("report-anoigma.pdf"));
        clickText("enc.decrypt");
        robot.waitIdle();
        pause(2500);
        endScene();

        scene("4 · Secure Vault · UC-07, UC-08, UC-09 · TC-03", 42,
                "Το Secure Vault είναι ένα κρυπτογραφημένο αρχείο που περιέχει άλλα αρχεία. Ο κύριος κωδικός δεν ανακτάται. Μετά από 3 λάθος κωδικούς η εφαρμογή περιμένει 30 δευτερόλεπτα πριν από νέα προσπάθεια.");
        click("nav-home");
        pause(500);
        click("vaultTile");
        pause(800);
        typeInto("nameField", "Προσωπικά");
        typeInto("newPassword", "Θησαυρός-2026-Ασφαλής!");
        typeInto("confirmPassword", "Θησαυρός-2026-Ασφαλής!");
        moveTo("understandCheck");
        robot.fx(() -> ((CheckBox) robot.node("understandCheck")).setSelected(true));
        pause(800);
        click("createButton");
        waitScreen(Screen.VAULT);
        pause(1200);
        files.many(List.of(data.resolve("diakopes.png"), data.resolve("simeioseis.txt")));
        clickText("vault.add");
        robot.waitIdle();
        pause(2500);
        clickText("vault.lock");
        waitScreen(Screen.VAULT_LIST);
        pause(1000);
        selectVault("Προσωπικά");
        typeInto("unlockPassword", "Θησαυρός-2026-Ασφαλής!");
        clickText("vault.list.unlock");
        waitScreen(Screen.VAULT);
        pause(3000);
        endScene();

        scene("5 · Ψηφιακή υπογραφή · UC-16, UC-17, UC-18 · TC-04", 42,
                "Η υπογραφή δείχνει ποιος υπέγραψε και ότι το αρχείο δεν άλλαξε. Αλλάζω ένα ψηφίο και η υπογραφή γίνεται μη έγκυρη: αρκεί ένα byte για να αλλάξει όλο το αποτύπωμα SHA-256.");
        click("nav-home");
        pause(500);
        click("signatureTile");
        pause(800);
        typeInto("keyNameField", "Alice");
        typeInto("keyPassword", "Κλειδί-Alice-2026");
        typeInto("keyConfirm", "Κλειδί-Alice-2026");
        files.directory(data.resolve("Κλειδιά"));
        clickText("sig.keys.generate");
        robot.waitIdle();
        pause(2000);
        selectTab(1);
        robot.choose("documentLabel", data.resolve("symvasi.txt"));
        pause(500);
        robot.choose("keyLabel", data.resolve("Κλειδιά").resolve("Alice" + PrivateKeyStore.EXTENSION));
        pause(500);
        typeInto("passwordField", "Κλειδί-Alice-2026");
        clickText("sig.sign.button");
        robot.waitIdle();
        pause(2000);
        selectTab(2);
        robot.choose("documentLabel", data.resolve("symvasi.txt"));
        robot.choose("signatureLabel", data.resolve("symvasi.txt.sig"));
        robot.choose("publicKeyLabel", data.resolve("Κλειδιά").resolve("Alice.pub"));
        pause(800);
        click("verifyButton");
        robot.waitIdle();
        pause(3000);
        narrate("Αλλάζω στο αρχείο το «100» σε «900» και ξαναελέγχω.");
        Files.writeString(data.resolve("symvasi.txt"), "Ο Α πληρώνει στον Β 900 ευρώ.", StandardCharsets.UTF_8);
        pause(1500);
        click("verifyButton");
        robot.waitIdle();
        pause(3000);
        endScene();

        scene("6 · Στεγανογραφία · UC-20, UC-21 · TC-05", 32,
                "Το μήνυμα κρύβεται στο τελευταίο bit κάθε χρώματος, γι' αυτό οι δύο εικόνες φαίνονται ίδιες. Η έξοδος είναι πάντα PNG: το JPEG συμπιέζει και θα έσβηνε το μήνυμα.");
        click("nav-home");
        pause(500);
        click("stegoTile");
        pause(800);
        robot.choose("coverLabel", data.resolve("photo.png"));
        pause(1000);
        typeInto("messageArea", "Συνάντηση στις 8");
        pause(800);
        files.save(data.resolve("photo-stego.png"));
        clickText("stego.hide");
        robot.waitIdle();
        pause(3500);
        selectTab(1);
        robot.choose("imageLabel", data.resolve("photo-stego.png"));
        pause(600);
        click("revealButton");
        robot.waitIdle();
        pause(3000);
        endScene();

        scene("7 · Εργαστήριο και ρυθμίσεις · UC-22, UC-23, UC-25, UC-26", 30,
                "Στο εργαστήριο βλέπουμε γιατί ο Caesar σπάει σε δευτερόλεπτα. Στις ρυθμίσεις αλλάζουν γλώσσα και θέμα. Το ιστορικό κρατά μόνο τι έγινε και πότε, ποτέ κωδικούς.");
        click("nav-home");
        pause(500);
        click("labTile");
        pause(600);
        selectTab(1);
        clickText("lab.caesar.sample");
        pause(600);
        clickText("lab.caesar.crack");
        pause(3500);
        click("nav-home");
        pause(500);
        click("generalTile");
        pause(800);
        moveTo("themeBox");
        robot.fx(() -> selectIndex("themeBox", 1));
        pause(1500);
        moveTo("languageBox");
        robot.fx(() -> selectIndex("languageBox", 1));
        pause(5000);
        moveTo("languageBox");
        robot.fx(() -> selectIndex("languageBox", 0));
        pause(1200);
        moveTo("themeBox");
        robot.fx(() -> selectIndex("themeBox", 0));
        pause(1200);
        selectTab(1);
        pause(3500);
        endScene();

        scene("8 · Βοήθεια και έξοδος · APP-03, UC-27", 16,
                "Σε κάθε οθόνη το «?» εξηγεί τι κάνει. Στην έξοδο κάθε ανοιχτό θησαυροφυλάκιο κλειδώνει αυτόματα. Ευχαριστούμε!");
        click("nav-home");
        pause(400);
        click("encryptionTile");
        pause(600);
        moveTo("nav-help");
        robot.fxLater(() -> ((ButtonBase) stage.getScene().getRoot().lookup("#nav-help")).fire());
        Window help = waitDialog();
        pause(4500);
        pressDialog(help);
        click("nav-home");
        pause(600);
        moveTo("exitButton");
        flashClick();
        AtomicReference<Boolean> exit = new AtomicReference<>();
        robot.fxLater(() -> exit.set(ExitGuard.confirmExit(ctx)));
        Window confirm = waitDialog();
        pause(3500);
        pressDialog(confirm);
        pause(1500);
        endScene();
    }

    // ------------------------------------------------------------------ σκηνές και υπότιτλοι

    private int sceneSeconds;

    private void scene(String title, int seconds, String text) {
        sceneNo++;
        sceneStart = System.currentTimeMillis();
        sceneSeconds = seconds;
        captions.add(sceneStart - start + "\t" + title);
        narration.add(sceneStart - start + "\t" + text);
    }

    private void narrate(String text) {
        narration.add(System.currentTimeMillis() - start + "\t" + text);
    }

    /** Γεμίζει τη σκηνή μέχρι τη διάρκεια του σεναρίου, ώστε να χωρά η αφήγηση. */
    private void endScene() throws InterruptedException {
        long left = sceneStart + sceneSeconds * 1000L - System.currentTimeMillis();
        if (left > 0) Thread.sleep(left);
    }

    private void writeSrt(String name, List<String> cues) throws IOException {
        long end = System.currentTimeMillis() - start;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cues.size(); i++) {
            String[] parts = cues.get(i).split("\t", 2);
            long from = Long.parseLong(parts[0]);
            long to = i + 1 < cues.size() ? Long.parseLong(cues.get(i + 1).split("\t", 2)[0]) : end;
            sb.append(i + 1).append('\n').append(srtTime(from)).append(" --> ").append(srtTime(to - 100)).append('\n')
                    .append(parts[1]).append("\n\n");
        }
        Files.writeString(outDir.resolve(name), sb.toString(), StandardCharsets.UTF_8);
    }

    private static String srtTime(long ms) {
        long t = Math.max(0, ms);
        return String.format(Locale.ROOT, "%02d:%02d:%02d,%03d", t / 3_600_000, t / 60_000 % 60, t / 1000 % 60, t % 1000);
    }

    // ------------------------------------------------------------------ ενέργειες «χρήστη»

    private void show(Screen screen) throws Exception {
        robot.fx(() -> ctx.getNavigator().show(screen));
    }

    private void click(String id) throws Exception {
        moveTo(id);
        flashClick();
        robot.fx(() -> ((ButtonBase) lookup(id)).fire());
        pause(250);
    }

    private void clickText(String key) throws Exception {
        String text = ctx.getI18n().text(key);
        moveToText(text);
        flashClick();
        robot.clickText(text);
        pause(250);
    }

    private void typeInto(String id, String text) throws Exception {
        moveTo(id);
        flashClick();
        robot.fx(() -> {
            TextInputControl field = (TextInputControl) lookup(id);
            field.requestFocus();
            field.setText("");
        });
        for (int i = 1; i <= text.length(); i++) {
            String part = text.substring(0, i);
            robot.fx(() -> ((TextInputControl) lookup(id)).setText(part));
            Thread.sleep(55);
        }
        pause(300);
    }

    private void selectTab(int index) throws Exception {
        AtomicReference<double[]> at = new AtomicReference<>();
        robot.fx(() -> {
            List<Node> tabs = new ArrayList<>(stage.getScene().getRoot().lookupAll(".tab"));
            if (index < tabs.size()) at.set(center(tabs.get(index)));
        });
        if (at.get() != null) glide(at.get()[0], at.get()[1]);
        flashClick();
        robot.selectTab(index);
        pause(700);
    }

    @SuppressWarnings("unchecked")
    private void selectVault(String name) throws Exception {
        moveTo("vaultList");
        flashClick();
        robot.fx(() -> {
            ListView<gr.ihu.omada12.crypto.model.vault.VaultInfo> list =
                    (ListView<gr.ihu.omada12.crypto.model.vault.VaultInfo>) robot.node("vaultList");
            for (gr.ihu.omada12.crypto.model.vault.VaultInfo v : list.getItems()) {
                if (v.getName().equals(name)) list.getSelectionModel().select(v);
            }
        });
        pause(500);
    }

    @SuppressWarnings("unchecked")
    private void setCombo(String id, String value) {
        ((ComboBox<String>) robot.node(id)).setValue(value);
    }

    @SuppressWarnings("unchecked")
    private void selectIndex(String id, int index) {
        ((ComboBox<String>) robot.node(id)).getSelectionModel().select(index);
    }

    private void waitScreen(Screen screen) throws Exception {
        long t0 = System.currentTimeMillis();
        while (System.currentTimeMillis() - t0 < 30_000) {
            AtomicReference<Screen> cur = new AtomicReference<>();
            robot.fx(() -> cur.set(ctx.getNavigator().current()));
            if (cur.get() == screen) {
                pause(300);
                return;
            }
            Thread.sleep(100);
        }
        throw new IllegalStateException("Δεν άνοιξε η οθόνη " + screen);
    }

    private Window waitDialog() throws Exception {
        long t0 = System.currentTimeMillis();
        while (System.currentTimeMillis() - t0 < 15_000) {
            Window w = dialogWindow();
            if (w != null) return w;
            Thread.sleep(100);
        }
        throw new IllegalStateException("Δεν εμφανίστηκε διάλογος");
    }

    private Window dialogWindow() {
        for (Window w : new ArrayList<>(Window.getWindows())) {
            if (w != stage && w.isShowing() && w.getScene() != null && w.getScene().getRoot() instanceof DialogPane) return w;
        }
        return null;
    }

    private void pressDialog(Window w) throws Exception {
        robot.fx(() -> {
            DialogPane pane = (DialogPane) w.getScene().getRoot();
            ((ButtonBase) pane.lookupButton(pane.getButtonTypes().get(0))).fire();
        });
        pause(600);
    }

    /** Ο κόμβος με το fx:id: πρώτα στην τρέχουσα καρτέλα, μετά σε όλη τη σκηνή (μπάρα πλοήγησης). */
    private Node lookup(String id) {
        try {
            return robot.node(id);
        } catch (IllegalStateException e) {
            Node n = stage.getScene().getRoot().lookup("#" + id);
            if (n == null) throw e;
            return n;
        }
    }

    private double[] center(Node n) {
        Bounds b = n.localToScene(n.getBoundsInLocal());
        return new double[] {b.getMinX() + Math.min(b.getWidth() / 2, 60), b.getMinY() + b.getHeight() / 2};
    }

    private void moveTo(String id) throws Exception {
        AtomicReference<double[]> at = new AtomicReference<>();
        robot.fx(() -> at.set(center(lookup(id))));
        glide(at.get()[0], at.get()[1]);
    }

    private void moveToText(String text) throws Exception {
        AtomicReference<double[]> at = new AtomicReference<>();
        robot.fx(() -> {
            for (Node n : stage.getScene().getRoot().lookupAll(".button")) {
                if (n instanceof ButtonBase && text.equals(((ButtonBase) n).getText()) && n.isVisible()
                        && n.localToScene(n.getBoundsInLocal()).getWidth() > 0) {
                    at.set(center(n));
                }
            }
        });
        if (at.get() != null) glide(at.get()[0], at.get()[1]);
    }

    private void glide(double x, double y) throws InterruptedException {
        double x0 = cursorX;
        double y0 = cursorY;
        int steps = 14;
        for (int i = 1; i <= steps; i++) {
            double t = i / (double) steps;
            double e = t * t * (3 - 2 * t);
            cursorX = x0 + (x - x0) * e;
            cursorY = y0 + (y - y0) * e;
            Thread.sleep(30);
        }
    }

    private void flashClick() throws InterruptedException {
        clickUntil = System.currentTimeMillis() + 350;
        Thread.sleep(200);
    }

    private static void pause(long ms) throws InterruptedException {
        Thread.sleep(ms);
    }

    // ------------------------------------------------------------------ εγγραφή

    private Thread startRecorder() throws IOException {
        Process ffmpeg = new ProcessBuilder("ffmpeg", "-y", "-loglevel", "error",
                "-f", "rawvideo", "-pix_fmt", "bgra", "-s", OUT_W + "x" + OUT_H, "-r", String.valueOf(FPS), "-i", "-",
                "-c:v", "libx264", "-preset", "veryfast", "-crf", "20", "-pix_fmt", "yuv420p",
                outDir.resolve("video-xoris-titlous.mp4").toString())
                .redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.INHERIT).start();
        recording = true;
        start = System.currentTimeMillis();
        Thread t = new Thread(() -> {
            try (OutputStream out = ffmpeg.getOutputStream()) {
                byte[] frame = null;
                double period = 1000.0 / FPS;
                long index = 0;
                while (recording) {
                    long due = start + Math.round(index * period);
                    long wait = due - System.currentTimeMillis();
                    if (wait > 0) Thread.sleep(wait);
                    if (frame == null || System.currentTimeMillis() - due < period) frame = capture();
                    out.write(frame);
                    index++;
                }
                out.flush();
            } catch (Exception e) {
                e.printStackTrace();
            }
            try {
                ffmpeg.waitFor();
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }, "video-recorder");
        t.setDaemon(true);
        t.start();
        return t;
    }

    /** Ένα καρέ: σκηνή + τυχόν ανοιχτός διάλογος + κέρσορας, σε BGRA. */
    private byte[] capture() throws Exception {
        int[] pixels = new int[OUT_W * OUT_H];
        robot.fx(() -> {
            SnapshotParameters sp = new SnapshotParameters();
            sp.setTransform(Transform.scale(SCALE, SCALE));
            WritableImage img = stage.getScene().getRoot().snapshot(sp, new WritableImage(OUT_W, OUT_H));
            img.getPixelReader().getPixels(0, 0, OUT_W, OUT_H, PixelFormat.getIntArgbInstance(), pixels, 0, OUT_W);
            Window dialog = dialogWindow();
            if (dialog != null) {
                SnapshotParameters dp = new SnapshotParameters();
                dp.setTransform(Transform.scale(SCALE, SCALE));
                WritableImage d = dialog.getScene().getRoot().snapshot(dp, null);
                int dw = (int) d.getWidth();
                int dh = (int) d.getHeight();
                int[] dpx = new int[dw * dh];
                d.getPixelReader().getPixels(0, 0, dw, dh, PixelFormat.getIntArgbInstance(), dpx, 0, dw);
                dim(pixels);
                int ox = Math.max(0, (OUT_W - dw) / 2);
                int oy = Math.max(0, (OUT_H - dh) / 2);
                for (int y = 0; y < dh && oy + y < OUT_H; y++) {
                    System.arraycopy(dpx, y * dw, pixels, (oy + y) * OUT_W + ox, Math.min(dw, OUT_W - ox));
                }
            }
        });
        drawCursor(pixels);
        ByteBuffer buf = ByteBuffer.allocate(pixels.length * 4).order(ByteOrder.LITTLE_ENDIAN);
        buf.asIntBuffer().put(pixels);
        return buf.array();
    }

    private static void dim(int[] px) {
        for (int i = 0; i < px.length; i++) {
            int p = px[i];
            int r = (p >> 16 & 0xff) * 6 / 10;
            int g = (p >> 8 & 0xff) * 6 / 10;
            int b = (p & 0xff) * 6 / 10;
            px[i] = 0xff000000 | (r << 16) | (g << 8) | b;
        }
    }

    /** Βέλος κέρσορα· στο «κλικ» ένας κύκλος γύρω του. */
    private void drawCursor(int[] px) {
        int cx = (int) (cursorX * SCALE);
        int cy = (int) (cursorY * SCALE);
        if (System.currentTimeMillis() < clickUntil) {
            for (int a = 0; a < 360; a++) {
                for (int r = 22; r <= 26; r++) {
                    int x = cx + (int) Math.round(r * Math.cos(Math.toRadians(a)));
                    int y = cy + (int) Math.round(r * Math.sin(Math.toRadians(a)));
                    put(px, x, y, 0xffe8a317);
                }
            }
        }
        int size = 26;
        for (int y = 0; y < size; y++) {
            int w = y * 2 / 3;
            for (int x = 0; x <= w; x++) {
                boolean edge = x == 0 || x == w || y == size - 1;
                put(px, cx + x, cy + y, edge ? 0xffffffff : 0xff111111);
            }
        }
    }

    private static void put(int[] px, int x, int y, int argb) {
        if (x >= 0 && y >= 0 && x < OUT_W && y < OUT_H) px[y * OUT_W + x] = argb;
    }

    /** Παράθυρα αρχείων του λειτουργικού: απαντούν με τις διαδρομές του σεναρίου. */
    private static final class TourFileDialogs extends FileDialogs {
        private final Deque<Path> saves = new ArrayDeque<>();
        private final Deque<List<Path>> manies = new ArrayDeque<>();
        private final Deque<Path> dirs = new ArrayDeque<>();

        TourFileDialogs(AppContext ctx) {
            super(ctx.getStage(), ctx.getI18n());
        }

        void save(Path p) {
            saves.clear();
            saves.add(p);
        }

        void many(List<Path> p) {
            manies.clear();
            manies.add(p);
        }

        void directory(Path p) {
            dirs.clear();
            dirs.add(p);
        }

        @Override
        public Path save(String titleKey, String initialName, FileFilter... filters) {
            return saves.poll();
        }

        @Override
        public List<Path> openMany(String titleKey) {
            List<Path> p = manies.poll();
            return p == null ? List.of() : p;
        }

        @Override
        public Path open(String titleKey, FileFilter... filters) {
            return saves.poll();
        }

        @Override
        public Path directory(String titleKey) {
            return dirs.poll();
        }
    }
}
