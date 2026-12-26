package gr.ihu.omada12.crypto.tools;

import gr.ihu.omada12.crypto.model.file.FileCryptoService;
import gr.ihu.omada12.crypto.view.AppContext;
import gr.ihu.omada12.crypto.view.FileDialogs;
import gr.ihu.omada12.crypto.view.I18n;
import gr.ihu.omada12.crypto.view.Screen;
import javafx.scene.Node;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.CheckBox;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Labeled;
import javafx.scene.control.ListView;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.input.Clipboard;
import javafx.stage.Window;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

// Υλοποιεί: (εργαλείο ανάπτυξης: εκτέλεση των χειροκίνητων test cases του 2.4 πάνω στην πραγματική διεπαφή)

/**
 * Εκτελεί τα test cases του 2.4 που θέλουν την εφαρμογή ανοιχτή (TC-01…TC-05, TC-28, TC-59…TC-62).
 * Πατά τα πραγματικά κουμπιά, διαβάζει τα μηνύματα που εμφανίζει η οθόνη και σώζει ένα screenshot ανά βήμα.
 * Μόνο τα παράθυρα επιλογής αρχείου του λειτουργικού αντικαθίστανται με προκαθορισμένες διαδρομές.
 * Γράφει results.tsv (TC, αποτέλεσμα, Pass/Fail) στον φάκελο εξόδου.
 */
public class ManualTestRunner {
    private final AppContext ctx;
    private final Path outDir;
    private final Path work;
    private final UiRobot robot;
    private final I18n i18n;
    private final ScriptedFileDialogs files;
    private final List<String> results = new ArrayList<>();

    public ManualTestRunner(AppContext ctx, Path outDir) {
        this.ctx = ctx;
        this.outDir = outDir;
        this.work = Path.of(System.getProperty("omada12.home"), "tc-data");
        this.robot = new UiRobot(ctx.getStage());
        this.i18n = ctx.getI18n();
        this.files = new ScriptedFileDialogs(ctx);
    }

    /** Καλείται από το νήμα JavaFX· το σενάριο τρέχει σε δικό του νήμα. */
    public void run(boolean firstRun) {
        Thread script = new Thread(() -> {
            int code = 0;
            try {
                Files.createDirectories(outDir);
                Files.createDirectories(work);
                ctx.setFileDialogs(files);
                if (firstRun) {
                    tc61Tutorial();
                } else {
                    tc61SecondStart();
                    tc01();
                    tc02();
                    tc03();
                    tc28();
                    tc04();
                    tc05();
                    tc59();
                    tc60Navigation();
                    tc61Help();
                    tc62();
                    tc60Exit();
                }
                Files.write(outDir.resolve(firstRun ? "results-first-run.tsv" : "results.tsv"), results, StandardCharsets.UTF_8);
                System.out.println("MANUAL TESTS DONE: " + results.size() + " -> " + outDir.toAbsolutePath());
            } catch (Exception | Error e) {
                e.printStackTrace();
                code = 1;
            }
            System.exit(code);
        }, "manual-tests");
        script.setDaemon(true);
        script.start();
    }

    // ---------------------------------------------------------------- TC-01 … TC-05

    private void tc01() throws Exception {
        show(Screen.ENCRYPTION);
        robot.selectTab(0);
        robot.type("passwordField", "Κωδικός-2026");
        robot.type("inputArea", "Καλημέρα κόσμε");
        robot.click("encryptButton");
        robot.waitIdle();
        String cipher = robot.text("outputArea");
        String status1 = robot.text("statusLabel");
        shot("TC-01-1_kryptografisi");
        robot.click("swapButton");
        robot.click("decryptButton");
        robot.waitIdle();
        String plain = robot.text("outputArea");
        String status2 = robot.text("statusLabel");
        shot("TC-01-2_apokryptografisi");
        boolean base64 = cipher.matches("[A-Za-z0-9+/=\\s]+") && !cipher.contains("Καλημέρα");
        boolean pass = base64 && "Καλημέρα κόσμε".equals(plain);
        record("TC-01", "Έξοδος Base64 " + cipher.length() + " χαρακτήρων («" + abbreviate(cipher) + "»), μήνυμα «"
                + status1 + "»· αποκρυπτογράφηση: «" + plain + "», μήνυμα «" + status2 + "»", pass);
    }

    private void tc02() throws Exception {
        Path report = work.resolve("report.pdf");
        byte[] data = new byte[50 * 1024];
        new SecureRandom().nextBytes(data);
        Files.write(report, data);
        Path enc = work.resolve("report.pdf.enc");
        new FileCryptoService().encrypt(report, enc, "Σωστός-1".toCharArray(), gr.ihu.omada12.crypto.model.io.ProgressListener.NONE);
        byte[] encBefore = Files.readAllBytes(enc);
        Path decTarget = work.resolve("report-out.pdf");
        long before = countFiles(work);

        show(Screen.ENCRYPTION);
        robot.selectTab(1);
        files.many(List.of(enc));
        robot.clickText(i18n.text("enc.file.chooseFiles"));
        robot.type("passwordField", "Λάθος-2");
        files.save(decTarget);
        robot.clickText(i18n.text("enc.decrypt"));
        robot.waitIdle();
        String status = robot.text("statusLabel");
        shot("TC-02-1_lathos_kodikos_arxeio");
        long after = countFiles(work);
        boolean untouched = java.util.Arrays.equals(encBefore, Files.readAllBytes(enc));
        boolean pass = status.equals(i18n.text("error.wrongKeyOrCorrupted")) && !Files.exists(decTarget)
                && after == before && untouched && historyHasFailure();
        record("TC-02", "Μήνυμα «" + status + "»· αρχείο εξόδου: " + (Files.exists(decTarget) ? "υπάρχει" : "κανένα")
                + "· αρχεία στον φάκελο πριν/μετά: " + before + "/" + after + "· .enc ανέπαφο: " + yes(untouched)
                + "· αποτυχία στο ιστορικό: " + yes(historyHasFailure()), pass);
    }

    private void tc03() throws Exception {
        createVault("Προσωπικά", "Θησαυρός-2026-Ασφαλής!", true);
        List<String> msgs = new ArrayList<>();
        for (int i = 1; i <= 4; i++) {
            msgs.add(unlock("Προσωπικά", i <= 3 ? "λάθος" : "Θησαυρός-2026-Ασφαλής!"));
            if (i == 3) shot("TC-03-1_3o_lathos");
        }
        shot("TC-03-2_anamoni_30s");
        Thread.sleep(31_000);
        String fifth = unlock("Προσωπικά", "Θησαυρός-2026-Ασφαλής!");
        AtomicReference<Boolean> open = new AtomicReference<>();
        robot.fx(() -> open.set(ctx.getVaultSession().isOpen()));
        shot("TC-03-3_xekleidoma");
        String wrong = i18n.text("error.wrongMasterPassword");
        boolean pass = msgs.get(0).equals(wrong) && msgs.get(1).equals(wrong) && msgs.get(2).equals(wrong)
                && msgs.get(3).startsWith("Πολλές λάθος προσπάθειες") && open.get();
        record("TC-03", "Προσπάθειες 1–3: «" + msgs.get(0) + "»· 4η με τον σωστό: «" + msgs.get(3)
                + "»· 5η μετά από 31 s: " + (open.get() ? "ξεκλείδωμα, οθόνη περιεχομένων" : "«" + fifth + "»"), pass);
        robot.fx(() -> ctx.getVaultSession().lock());
    }

    private void tc28() throws Exception {
        createVault("Εργασία", "Εργασία-2026-Ασφαλής!", true);
        show(Screen.VAULT_LIST);
        robot.type("nameField", "Εργασία");
        robot.type("newPassword", "Εργασία-2026-Ασφαλής!");
        robot.type("confirmPassword", "Εργασία-2026-Ασφαλής!");
        robot.fx(() -> ((CheckBox) robot.node("understandCheck")).setSelected(false));
        boolean disabledWithout = robot.disabled("createButton");
        String warning = i18n.text("vault.create.noRecovery");
        AtomicReference<Boolean> warningVisible = new AtomicReference<>(false);
        robot.fx(() -> {
            for (Node n : ctx.getStage().getScene().getRoot().lookupAll(".label")) {
                if (n instanceof Labeled && warning.equals(((Labeled) n).getText()) && n.isVisible()) warningVisible.set(true);
            }
        });
        shot("TC-28-1_xoris_tsek");
        robot.fx(() -> ((CheckBox) robot.node("understandCheck")).setSelected(true));
        robot.click("createButton");
        waitIdleList();
        String dup = robot.text("createStatus");
        shot("TC-28-2_diplo_onoma");
        boolean pass = disabledWithout && warningVisible.get() && dup.equals(i18n.text("error.vaultExists"));
        record("TC-28", "Χωρίς τσεκ: «Δημιουργία» " + (disabledWithout ? "ανενεργό" : "ενεργό")
                + ", προειδοποίηση " + (warningVisible.get() ? "ορατή" : "δεν φαίνεται")
                + "· δεύτερο «Εργασία»: «" + dup + "»", pass);
    }

    private void tc04() throws Exception {
        Path doc = work.resolve("symvasi.txt");
        Files.writeString(doc, "Ο Α πληρώνει στον Β 100 ευρώ.", StandardCharsets.UTF_8);
        java.security.KeyPair keys = gr.ihu.omada12.crypto.model.signature.SignatureAlgorithm.generateKeyPair();
        Path sig = gr.ihu.omada12.crypto.model.signature.SignatureFileCodec.signatureFileFor(doc);
        new gr.ihu.omada12.crypto.model.signature.SignatureFileCodec().write(
                new gr.ihu.omada12.crypto.model.signature.FileSigner().sign(doc, keys), sig);
        Path pub = work.resolve("alice" + gr.ihu.omada12.crypto.model.signature.PublicKeyPem.EXTENSION);
        new gr.ihu.omada12.crypto.model.signature.PublicKeyPem().export(keys.getPublic(), pub);
        show(Screen.SIGNATURE);
        robot.selectTab(2);
        robot.choose("documentLabel", doc);
        robot.choose("signatureLabel", sig);
        robot.choose("publicKeyLabel", pub);
        robot.click("verifyButton");
        robot.waitIdle();
        String before = robot.text("resultLabel");
        shot("TC-04-1_egkyri");
        Files.writeString(doc, "Ο Α πληρώνει στον Β 900 ευρώ.");
        robot.click("verifyButton");
        robot.waitIdle();
        String after = robot.text("resultLabel");
        shot("TC-04-2_mi_egkyri");
        boolean pass = before.trim().equals(i18n.text("sig.result.valid").trim())
                && after.trim().equals(i18n.text("sig.result.invalid").trim());
        record("TC-04", "Πριν: «" + before.trim() + "» με ημερομηνία και αποτύπωμα κλειδιού· μετά την αλλαγή 100→900: «"
                + after.trim() + "» (χωρίς τα σύμβολα ✔/✘ της προδιαγραφής)", pass);
    }

    private void tc05() throws Exception {
        Path cover = work.resolve("cover.png");
        ImageIO.write(new BufferedImage(64, 64, BufferedImage.TYPE_INT_RGB), "png", cover.toFile());
        show(Screen.STEGO);
        robot.selectTab(0);
        robot.choose("coverLabel", cover);
        robot.type("messageArea", "Συνάντηση στις 8");
        files.save(work.resolve("out.jpg"));
        robot.clickText(i18n.text("stego.hide"));
        robot.waitIdle();
        String hid = robot.text("statusLabel");
        shot("TC-05-1_apokrypsi");
        Path png = work.resolve("out.png");
        boolean saved = Files.exists(png) && !Files.exists(work.resolve("out.jpg"));

        robot.selectTab(1);
        robot.choose("imageLabel", png);
        robot.click("revealButton");
        robot.waitIdle();
        String revealed = robot.text("revealedText");
        shot("TC-05-2_anaktisi");

        robot.selectTab(0);
        robot.type("messageArea", "x".repeat(1536));
        files.save(work.resolve("out2.jpg"));
        boolean hideDisabled = isTextButtonDisabled(i18n.text("stego.hide"));
        if (!hideDisabled) {
            robot.clickText(i18n.text("stego.hide"));
            robot.waitIdle();
        }
        String tooBig = robot.text("statusLabel");
        String capacity = robot.text("capacityLabel");
        shot("TC-05-3_den_xoraei");
        boolean noImage = !Files.exists(work.resolve("out2.png")) && !Files.exists(work.resolve("out2.jpg"));
        boolean rejected = tooBig.startsWith("Το μήνυμα (") || hideDisabled;
        boolean pass = saved && "Συνάντηση στις 8".equals(revealed) && rejected && noImage;
        record("TC-05", "Αποθήκευση ως " + (saved ? "out.png (όχι out.jpg)" : "—") + ", μήνυμα «" + hid
                + "»· ανάκτηση: «" + revealed + "»· μήνυμα 1.536 «x»: «" + (tooBig.isEmpty() ? capacity : tooBig)
                + "»" + (hideDisabled ? " (κουμπί απόκρυψης ανενεργό)" : "") + ", εικόνα: " + (noImage ? "καμία" : "γράφτηκε"), pass);
    }

    // ---------------------------------------------------------------- TC-59 … TC-62

    /** Για κάθε UC με λειτουργίες M: κλικ από την αρχική έως το κουμπί της ενέργειας. */
    private void tc59() throws Exception {
        String[][] ucs = {
            {"UC-01", "ENCRYPTION", "0", "encryptButton"}, {"UC-02", "ENCRYPTION", "0", "decryptButton"},
            {"UC-03", "ENCRYPTION", "1", "#enc.encrypt"}, {"UC-04", "ENCRYPTION", "1", "#enc.decrypt"},
            {"UC-05", "ENCRYPTION", "2", "#enc.pdf.lock"}, {"UC-07", "VAULT_LIST", "-", "createButton"},
            {"UC-08", "VAULT_LIST", "-", "#vault.list.unlock"}, {"UC-16", "SIGNATURE", "0", "#sig.keys.generate"},
            {"UC-17", "SIGNATURE", "1", "#sig.sign.button"}, {"UC-18", "SIGNATURE", "2", "verifyButton"},
            {"UC-19", "SIGNATURE", "3", "compareButton"}, {"UC-24", "LAB", "2", "generateButton"},
            {"UC-26", "GENERAL", "1", "-"},
        };
        StringBuilder sb = new StringBuilder();
        boolean all = true;
        for (String[] uc : ucs) {
            show(Screen.HOME);
            String tile = tileFor(Screen.valueOf(uc[1]));
            robot.click(tile);
            int clicks = 1;
            if (!"-".equals(uc[2])) {
                int tab = Integer.parseInt(uc[2]);
                if (tab > 0) {
                    robot.selectTab(tab);
                    clicks++;
                }
            }
            boolean found = true;
            if (!"-".equals(uc[3])) {
                found = exists(uc[3]);
                clicks++;
            }
            all &= found && clicks <= 3;
            sb.append(uc[0]).append(": ").append(clicks).append(found ? "" : " (δεν βρέθηκε)").append("· ");
        }
        record("TC-59", "Κλικ από την αρχική ανά UC: " + sb.toString().trim() + " Μέγιστο 3", all);
    }

    private void tc60Navigation() throws Exception {
        StringBuilder sb = new StringBuilder();
        boolean all = true;
        for (Screen s : new Screen[] {Screen.ENCRYPTION, Screen.VAULT_LIST, Screen.SIGNATURE, Screen.STEGO, Screen.LAB, Screen.GENERAL}) {
            show(Screen.HOME);
            robot.click(tileFor(s));
            boolean opened = current() == s;
            navClick("nav-back");
            boolean backOk = current() == Screen.HOME;
            robot.click(tileFor(s));
            navClick("nav-home");
            boolean homeOk = current() == Screen.HOME;
            all &= opened && backOk && homeOk;
            sb.append(s.getCode()).append(opened && backOk && homeOk ? " ✓ " : " ✗ ");
        }
        navigationResult = sb.toString().trim();
        navigationOk = all;
    }

    private String navigationResult;
    private boolean navigationOk;

    private void tc60Exit() throws Exception {
        robot.fx(() -> {
            try {
                ctx.getVaultSession().open(ctx.getVaults().unlock("Προσωπικά", "Θησαυρός-2026-Ασφαλής!".toCharArray()));
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
        show(Screen.VAULT);
        AtomicReference<Boolean> confirmed = new AtomicReference<>();
        robot.fxLater(() -> confirmed.set(gr.ihu.omada12.crypto.view.ExitGuard.confirmExit(ctx)));
        Window dialog = waitDialog();
        String text = dialogText(dialog);
        shotWindow(dialog, "TC-60-1_exodos_me_anoixto");
        pressDialogButton(dialog, i18n.text("common.yes"));
        while (confirmed.get() == null) Thread.sleep(50);
        AtomicReference<Boolean> locked = new AtomicReference<>();
        robot.fx(() -> locked.set(!ctx.getVaultSession().isOpen()));
        boolean pass = navigationOk && text.equals(i18n.text("exit.confirmWithVault")) && confirmed.get() && locked.get();
        record("TC-60", "«Πίσω»/«Αρχική» σε κάθε οθόνη: " + navigationResult + "· έξοδος με ανοιχτό θησαυροφυλάκιο: «"
                + text + "» → «Ναι» → θησαυροφυλάκιο " + (locked.get() ? "κλειδωμένο" : "ανοιχτό"), pass);
    }

    /** Πρώτη εκκίνηση με κενό φάκελο: εμφανίζεται ο οδηγός. */
    private void tc61Tutorial() throws Exception {
        Window dialog = waitDialog();
        StringBuilder pages = new StringBuilder();
        shotWindow(dialog, "TC-61-1_odigos_selida1");
        for (int i = 1; i < 5; i++) {
            pressDialogButton(dialog, i18n.text("tutorial.next"));
            Thread.sleep(150);
        }
        pages.append(dialogPageNo(dialog));
        shotWindow(dialog, "TC-61-2_odigos_selida5");
        String buttons = dialogButtons(dialog);
        pressDialogButton(dialog, i18n.text("tutorial.close"));
        Thread.sleep(500);
        AtomicReference<Boolean> done = new AtomicReference<>();
        robot.fx(() -> done.set(ctx.getSettings().isTutorialDone()));
        record("TC-61a", "1η εκκίνηση: οδηγός με κουμπιά «" + buttons + "», τελευταία σελίδα «" + pages
                + "»· μετά το κλείσιμο αποθηκεύτηκε tutorialDone=" + done.get(), done.get());
    }

    private void tc61SecondStart() throws Exception {
        Thread.sleep(2000);
        boolean none = findDialog() == null;
        record("TC-61b", "2η εκκίνηση με τον ίδιο φάκελο: " + (none ? "δεν εμφανίστηκε οδηγός" : "εμφανίστηκε ξανά ο οδηγός"), none);
    }

    private void tc61Help() throws Exception {
        StringBuilder sb = new StringBuilder();
        boolean all = true;
        for (Screen s : Screen.values()) {
            if (s == Screen.VAULT) continue;
            show(s);
            robot.fxLater(() -> ((ButtonBase) ctx.getStage().getScene().getRoot().lookup("#nav-help")).fire());
            Window dialog = waitDialog();
            String text = dialogText(dialog);
            boolean ok = !text.isEmpty() && text.equals(i18n.text(s.getHelpKey()));
            if (s == Screen.SIGNATURE) shotWindow(dialog, "TC-61-3_voitheia_ypografi");
            pressDialogButton(dialog, null);
            all &= ok;
            sb.append(s.getCode()).append(ok ? " ✓ " : " ✗ ");
        }
        record("TC-61c", "Κουμπί «?»: οδηγίες της συγκεκριμένης οθόνης σε " + sb.toString().trim(), all);
    }

    private void tc62() throws Exception {
        show(Screen.ENCRYPTION);
        robot.selectTab(0);
        robot.type("passwordField", "pw-62");
        robot.type("inputArea", "Αποτέλεσμα για αντιγραφή");
        robot.click("encryptButton");
        robot.waitIdle();
        String output = robot.text("outputArea");
        robot.clickText(i18n.text("enc.text.copy"));
        AtomicReference<String> clip = new AtomicReference<>();
        robot.fx(() -> clip.set(Clipboard.getSystemClipboard().getString()));
        Path saved = work.resolve("apotelesma.txt");
        files.save(saved);
        robot.clickText(i18n.text("enc.text.save"));
        robot.waitIdle();
        String inFile = Files.exists(saved) ? Files.readString(saved, StandardCharsets.UTF_8) : "";
        shot("TC-62-1_antigrafi_apothikefsi");
        boolean copyOk = output.equals(clip.get());
        boolean saveOk = output.equals(inFile.trim());
        record("TC-62", "«Αντιγραφή»: πρόχειρο " + (copyOk ? "ίδιο με το αποτέλεσμα" : "διαφορετικό")
                + "· «Αποθήκευση»: αρχείο κειμένου " + (saveOk ? "με το αποτέλεσμα" : "λάθος")
                + "· σύρσιμο αρχείου από τον Εξερευνητή: δεν εκτελέστηκε (θέλει πραγματικό ποντίκι)", copyOk && saveOk);
    }

    // ---------------------------------------------------------------- βοηθητικά

    private void createVault(String name, String password, boolean understand) throws Exception {
        show(Screen.VAULT_LIST);
        robot.type("nameField", name);
        robot.type("newPassword", password);
        robot.type("confirmPassword", password);
        robot.fx(() -> ((CheckBox) robot.node("understandCheck")).setSelected(understand));
        robot.click("createButton");
        waitIdleList();
        robot.fx(() -> ctx.getVaultSession().lock());
    }

    private void navClick(String id) throws Exception {
        robot.fx(() -> ((ButtonBase) ctx.getStage().getScene().getRoot().lookup("#" + id)).fire());
    }

    @SuppressWarnings("unchecked")
    private String unlock(String name, String password) throws Exception {
        show(Screen.VAULT_LIST);
        waitVaultItems(name);
        robot.fx(() -> {
            ListView<gr.ihu.omada12.crypto.model.vault.VaultInfo> list =
                    (ListView<gr.ihu.omada12.crypto.model.vault.VaultInfo>) robot.node("vaultList");
            for (gr.ihu.omada12.crypto.model.vault.VaultInfo v : list.getItems()) {
                if (v.getName().equals(name)) list.getSelectionModel().select(v);
            }
        });
        robot.type("unlockPassword", password);
        robot.clickText(i18n.text("vault.list.unlock"));
        waitIdleList();
        if (current() != Screen.VAULT_LIST) return "";
        return robot.text("listStatus");
    }

    @SuppressWarnings("unchecked")
    private void waitVaultItems(String name) throws Exception {
        long start = System.currentTimeMillis();
        while (System.currentTimeMillis() - start < 10_000) {
            AtomicReference<Boolean> found = new AtomicReference<>(false);
            robot.fx(() -> {
                for (gr.ihu.omada12.crypto.model.vault.VaultInfo v
                        : ((ListView<gr.ihu.omada12.crypto.model.vault.VaultInfo>) robot.node("vaultList")).getItems()) {
                    if (v.getName().equals(name)) found.set(true);
                }
            });
            if (found.get()) return;
            Thread.sleep(100);
        }
        throw new IllegalStateException("Δεν εμφανίστηκε το θησαυροφυλάκιο " + name);
    }

    private void waitIdleList() throws Exception {
        long start = System.currentTimeMillis();
        while (System.currentTimeMillis() - start < 60_000) {
            Thread.sleep(100);
            if (current() != Screen.VAULT_LIST) return;
            if (!robot.disabled("listActions") && !robot.disabled("createForm")) {
                robot.fx(() -> { });
                return;
            }
        }
        throw new IllegalStateException("timeout");
    }

    private boolean historyHasFailure() {
        AtomicReference<Boolean> out = new AtomicReference<>(false);
        try {
            robot.fx(() -> {
                try {
                    out.set(ctx.getHistory().find(new gr.ihu.omada12.crypto.model.history.HistoryFilter().failuresOnly(true)).stream().anyMatch(e -> !e.isSuccess()
                            && "report.pdf.enc".equals(e.getFileName())));
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            });
        } catch (Exception e) {
            return false;
        }
        return out.get();
    }

    private boolean exists(String target) throws Exception {
        AtomicReference<Boolean> out = new AtomicReference<>(false);
        robot.fx(() -> {
            if (target.startsWith("#")) {
                String text = i18n.text(target.substring(1));
                for (Node n : ctx.getStage().getScene().getRoot().lookupAll(".button")) {
                    if (n instanceof ButtonBase && text.equals(((ButtonBase) n).getText())) out.set(true);
                }
            } else {
                try {
                    robot.node(target);
                    out.set(true);
                } catch (IllegalStateException e) {
                    out.set(false);
                }
            }
        });
        return out.get();
    }

    private boolean isTextButtonDisabled(String text) throws Exception {
        AtomicReference<Boolean> out = new AtomicReference<>(false);
        robot.fx(() -> {
            for (Node n : ctx.getStage().getScene().getRoot().lookupAll(".button")) {
                if (n instanceof ButtonBase && text.equals(((ButtonBase) n).getText()) && n.isVisible()) out.set(n.isDisabled());
            }
        });
        return out.get();
    }

    private static String tileFor(Screen s) {
        switch (s) {
            case ENCRYPTION: return "encryptionTile";
            case VAULT_LIST: return "vaultTile";
            case SIGNATURE: return "signatureTile";
            case STEGO: return "stegoTile";
            case LAB: return "labTile";
            default: return "generalTile";
        }
    }

    private Screen current() throws Exception {
        AtomicReference<Screen> out = new AtomicReference<>();
        robot.fx(() -> out.set(ctx.getNavigator().current()));
        return out.get();
    }

    private Window findDialog() {
        AtomicReference<Window> out = new AtomicReference<>();
        try {
            robot.fx(() -> {
                for (Window w : Window.getWindows()) {
                    if (w != ctx.getStage() && w.isShowing() && w.getScene() != null
                            && w.getScene().getRoot() instanceof DialogPane) out.set(w);
                }
            });
        } catch (Exception e) {
            return null;
        }
        return out.get();
    }

    private Window waitDialog() throws Exception {
        long start = System.currentTimeMillis();
        while (System.currentTimeMillis() - start < 15_000) {
            Window w = findDialog();
            if (w != null) {
                Thread.sleep(300);
                return w;
            }
            Thread.sleep(100);
        }
        throw new IllegalStateException("Δεν εμφανίστηκε διάλογος");
    }

    private String dialogText(Window w) throws Exception {
        AtomicReference<String> out = new AtomicReference<>();
        robot.fx(() -> {
            DialogPane pane = (DialogPane) w.getScene().getRoot();
            String t = pane.getContentText();
            if (t == null || t.isEmpty()) t = pane.getHeaderText();
            if ((t == null || t.isEmpty()) && pane.getContent() != null) {
                StringBuilder sb = new StringBuilder();
                for (Node n : pane.getContent().lookupAll(".label")) {
                    if (n instanceof Labeled) sb.append(((Labeled) n).getText());
                }
                for (Node n : pane.getContent().lookupAll(".text-area")) {
                    sb.append(((javafx.scene.control.TextInputControl) n).getText());
                }
                t = sb.toString();
            }
            out.set(t == null ? "" : t);
        });
        return out.get();
    }

    private String dialogPageNo(Window w) throws Exception {
        AtomicReference<String> out = new AtomicReference<>("");
        robot.fx(() -> {
            for (Node n : ((DialogPane) w.getScene().getRoot()).getContent().lookupAll(".label")) {
                String t = ((Labeled) n).getText();
                if (t != null && t.matches("\\d+ / \\d+")) out.set(t);
            }
        });
        return out.get();
    }

    private String dialogButtons(Window w) throws Exception {
        AtomicReference<String> out = new AtomicReference<>();
        robot.fx(() -> {
            List<String> names = new ArrayList<>();
            DialogPane pane = (DialogPane) w.getScene().getRoot();
            pane.getButtonTypes().forEach(b -> names.add(b.getText()));
            out.set(String.join("», «", names));
        });
        return out.get();
    }

    /** Πατά κουμπί του διαλόγου με αυτό το κείμενο (null = το πρώτο κουμπί που κλείνει τον διάλογο). */
    private void pressDialogButton(Window w, String text) throws Exception {
        robot.fx(() -> {
            DialogPane pane = (DialogPane) w.getScene().getRoot();
            for (javafx.scene.control.ButtonType t : pane.getButtonTypes()) {
                if (text == null || text.equals(t.getText())) {
                    ((ButtonBase) pane.lookupButton(t)).fire();
                    return;
                }
            }
            throw new IllegalStateException("Δεν βρέθηκε κουμπί διαλόγου «" + text + "»");
        });
        Thread.sleep(200);
    }

    private void shotWindow(Window w, String name) throws Exception {
        robot.fx(() -> writePng(w.getScene().snapshot(null), outDir.resolve(name + ".png")));
    }

    private void shot(String name) throws Exception {
        robot.shot(outDir.resolve(name + ".png"));
    }

    private static void writePng(WritableImage fx, Path file) {
        int w = (int) fx.getWidth();
        int h = (int) fx.getHeight();
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        PixelReader reader = fx.getPixelReader();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) img.setRGB(x, y, reader.getArgb(x, y));
        }
        try {
            ImageIO.write(img, "png", file.toFile());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private void show(Screen screen) throws Exception {
        robot.fx(() -> ctx.getNavigator().show(screen));
    }

    private static long countFiles(Path dir) throws IOException {
        try (Stream<Path> s = Files.list(dir)) {
            return s.count();
        }
    }

    private static String abbreviate(String s) {
        return s.length() <= 24 ? s : s.substring(0, 24) + "…";
    }

    private static String yes(boolean b) {
        return b ? "ναι" : "όχι";
    }

    private void record(String tc, String actual, boolean pass) {
        String line = tc + "\t" + actual.replace('\t', ' ').replace('\n', ' ') + "\t" + (pass ? "Pass" : "Fail");
        results.add(line);
        try {
            Files.write(outDir.resolve("results-partial.tsv"), results, StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // το τελικό αρχείο γράφεται στο τέλος
        }
        System.out.println("RESULT " + line);
    }

    /** Αντικαθιστά τα παράθυρα αρχείων του λειτουργικού με τις διαδρομές που ορίζει το σενάριο. */
    private static final class ScriptedFileDialogs extends FileDialogs {
        private final Deque<Path> saves = new ArrayDeque<>();
        private final Deque<List<Path>> manies = new ArrayDeque<>();

        ScriptedFileDialogs(AppContext ctx) {
            super(ctx.getStage(), ctx.getI18n());
        }

        void save(Path p) {
            saves.clear();
            saves.add(p);
        }

        void many(List<Path> p) { manies.add(p); }

        @Override
        public Path save(String titleKey, String initialName, gr.ihu.omada12.crypto.view.FileFilter... filters) {
            return saves.poll();
        }

        @Override
        public List<Path> openMany(String titleKey) {
            List<Path> p = manies.poll();
            return p == null ? List.of() : p;
        }

        @Override
        public Path open(String titleKey, gr.ihu.omada12.crypto.view.FileFilter... filters) {
            return saves.poll();
        }
    }
}
