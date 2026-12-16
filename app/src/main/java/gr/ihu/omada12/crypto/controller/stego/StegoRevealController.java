package gr.ihu.omada12.crypto.controller.stego;

import gr.ihu.omada12.crypto.model.cipher.CryptoException;
import gr.ihu.omada12.crypto.model.history.AppModule;
import gr.ihu.omada12.crypto.model.io.FileProcessor;
import gr.ihu.omada12.crypto.model.stego.HiddenFile;
import gr.ihu.omada12.crypto.model.stego.RevealedPayload;
import gr.ihu.omada12.crypto.model.stego.StegoService;
import gr.ihu.omada12.crypto.view.ActionRunner;
import gr.ihu.omada12.crypto.view.AppContext;
import gr.ihu.omada12.crypto.view.Feedback;
import gr.ihu.omada12.crypto.view.FileSelection;
import gr.ihu.omada12.crypto.view.Formats;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextArea;
import javafx.scene.layout.Pane;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

// Υλοποιεί: STG-02, STG-06 (UC-21)

/** Καρτέλα «Ανάκτηση»: εικόνα (+ κωδικός αν χρειάζεται) → κρυμμένο κείμενο ή αρχείο. */
public class StegoRevealController {
    private final AppContext ctx;
    private final StegoService stego = new StegoService();
    private FileSelection image;
    private HiddenFile foundFile;
    private Feedback feedback;
    private ActionRunner runner;

    @FXML private Label imageLabel;
    @FXML private Button chooseImage;
    @FXML private PasswordField passwordField;
    @FXML private TextArea revealedText;
    @FXML private Button saveFileButton;
    @FXML private Pane actions;
    @FXML private Label statusLabel;

    public StegoRevealController(AppContext ctx) {
        this.ctx = ctx;
    }

    @FXML private void initialize() {
        feedback = new Feedback(statusLabel, ctx.getI18n());
        runner = new ActionRunner(ctx, AppModule.STEGO, feedback, actions);
        image = new FileSelection(ctx, imageLabel, chooseImage, "stego.chooseStegoTitle",
                ctx.files().filter("filter.images", "*.png", "*.bmp"));
        imageLabel.disableProperty().bind(actions.disableProperty());
        chooseImage.disableProperty().bind(actions.disableProperty());
        saveFileButton.managedProperty().bind(saveFileButton.visibleProperty());
        clearResult();
        image.pathProperty().addListener((o, a, path) -> {
            clearResult();
            feedback.clear();
        });
    }

    @FXML private void reveal() {
        Path source = image.get();
        if (source == null) {
            feedback.errorKey("error.noFileSelected");
            return;
        }
        char[] pw = passwordField.getText().toCharArray();
        passwordField.clear();
        clearResult();
        runner.run("action.stegoReveal", source.getFileName().toString(), p -> {
            try {
                return stego.reveal(source, pw);
            } finally {
                Arrays.fill(pw, '\0');
            }
        }, this::show);
    }

    private void clearResult() {
        foundFile = null;
        revealedText.clear();
        saveFileButton.setVisible(false);
    }

    private void show(RevealedPayload payload) {
        if (payload.isFile()) {
            foundFile = payload.getFile();
            saveFileButton.setVisible(true);
            feedback.ok("stego.revealedFile", foundFile.getName(), Formats.size(foundFile.getSize()));
        } else {
            revealedText.setText(payload.getText());
            feedback.ok(payload.getKind().isEncrypted() ? "stego.revealedEncrypted" : "stego.revealed");
        }
    }

    @FXML private void saveFile() {
        if (foundFile == null) return;
        Path target = ctx.files().save("stego.saveSecretTitle", foundFile.getName());
        if (target == null) return;
        Path carrier = image.get();
        HiddenFile file = foundFile;
        runner.run(null, "", p -> {
            if (Files.exists(target) && Files.isSameFile(carrier, target)) {
                throw new CryptoException("error.sameFile");
            }
            new FileProcessor().write(target, file.getData());
            return target;
        }, out -> feedback.ok("common.savedTo", out.getFileName()));
    }
}
