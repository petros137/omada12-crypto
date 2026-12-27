package gr.ihu.omada12.crypto;

import gr.ihu.omada12.crypto.model.settings.AppPaths;
import gr.ihu.omada12.crypto.tools.ManualTestRunner;
import gr.ihu.omada12.crypto.tools.ScreenshotTool;
import gr.ihu.omada12.crypto.tools.VideoTour;
import gr.ihu.omada12.crypto.view.AppContext;
import gr.ihu.omada12.crypto.view.AutoLockMonitor;
import gr.ihu.omada12.crypto.view.ExitGuard;
import gr.ihu.omada12.crypto.view.Navigator;
import gr.ihu.omada12.crypto.view.PreviewWindow;
import gr.ihu.omada12.crypto.view.Screen;
import gr.ihu.omada12.crypto.view.ThemeManager;
import gr.ihu.omada12.crypto.view.TutorialDialog;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

// Υλοποιεί: APP-01, APP-03, APP-07, APP-12, VLT-08

/**
 * Συνθέτει τις κοινές υπηρεσίες, την πλοήγηση και την αρχική σκηνή της εφαρμογής.
 * Με --screenshots=φάκελος τρέχει το σενάριο screenshots σε προσωρινό φάκελο δεδομένων·
 * με --manual-tests=φάκελος εκτελεί τα χειροκίνητα test cases του 2.4 (εργαλείο ManualTestRunner)·
 * με --video=φάκελος γράφει το tutorial video του 2.7 (εργαλείο VideoTour).
 */
public class AppStartup {
    private final Stage stage;
    private final String screenshotsDir;
    private final String manualTestsDir;
    private final String videoDir;
    private AppContext ctx;
    private AutoLockMonitor monitor;

    public AppStartup(Stage stage, Map<String, String> options) {
        this.stage = stage;
        this.screenshotsDir = options.get("screenshots");
        this.manualTestsDir = options.get("manual-tests");
        this.videoDir = options.get("video");
    }

    public void start() throws IOException {
        if (screenshotsDir != null) {
            System.setProperty("omada12.home", Files.createTempDirectory("omada12-shots").toString());
        }
        ctx = new AppContext(stage, AppPaths.fromSystem());
        Navigator navigator = new Navigator(ctx);
        ctx.setNavigator(navigator);
        Scene scene = new Scene(navigator.getRoot(), 1180, 780);
        stage.setScene(scene);
        new ThemeManager(scene).apply(ctx.getSettings());
        stage.setTitle(ctx.getI18n().text("app.title"));
        stage.setMinWidth(980);
        stage.setMinHeight(660);
        navigator.show(Screen.HOME);
        monitor = new AutoLockMonitor(scene, ctx);
        stage.setOnHidden(event -> stop());
        stage.setOnCloseRequest(event -> {
            if (!ExitGuard.confirmExit(ctx)) event.consume();
        });
        stage.show();
        monitor.start();
        if (screenshotsDir != null) {
            Platform.runLater(() -> new ScreenshotTool(ctx, Path.of(screenshotsDir)).run());
        } else if (videoDir != null) {
            Platform.runLater(() -> new VideoTour(ctx, Path.of(videoDir)).run());
        } else if (!ctx.getSettings().isTutorialDone()) {
            Platform.runLater(this::firstRunTutorial);
            if (manualTestsDir != null) new ManualTestRunner(ctx, Path.of(manualTestsDir)).run(true);
        } else if (manualTestsDir != null) {
            new ManualTestRunner(ctx, Path.of(manualTestsDir)).run(false);
        }
    }

    /** APP-12: ο οδηγός εμφανίζεται μόνο στην πρώτη εκκίνηση. */
    private void firstRunTutorial() {
        TutorialDialog.show(ctx);
        ctx.getSettings().setTutorialDone(true);
        try {
            ctx.saveSettings();
        } catch (IOException ignored) {
            // αν δεν αποθηκευτεί, ο οδηγός απλώς θα ξαναεμφανιστεί την επόμενη φορά
        }
    }

    public void stop() {
        if (monitor != null) monitor.stop();
        if (ctx != null) ctx.getVaultSession().lock();
        PreviewWindow.closeAll();
    }
}
