package gr.ihu.omada12.crypto;

import javafx.application.Application;
import javafx.stage.Stage;

import java.io.IOException;

// Υλοποιεί: APP-01 (σημείο εκκίνησης JavaFX)

/**
 * Εκκινεί τη γραφική εφαρμογή και αναθέτει τη σύνθεση των υπηρεσιών στο AppStartup.
 * Παράμετρος: --screenshots=φάκελος (σενάριο screenshots για το 2.6).
 */
public class App extends Application {
    private AppStartup startup;

    @Override
    public void start(Stage stage) throws IOException {
        startup = new AppStartup(stage, getParameters().getNamed());
        startup.start();
    }

    @Override
    public void stop() {
        if (startup != null) startup.stop();
    }
}
