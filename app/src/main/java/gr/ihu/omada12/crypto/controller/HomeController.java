package gr.ihu.omada12.crypto.controller;

import gr.ihu.omada12.crypto.view.AppContext;
import gr.ihu.omada12.crypto.view.ExitGuard;
import gr.ihu.omada12.crypto.view.Screen;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;

// Υλοποιεί: APP-01, APP-03, NFR-07

/** Αρχική οθόνη (UI-01): οι 6 ενότητες σε «πλακίδια» και η έξοδος, η καθεμία 1 κλικ μακριά. */
public class HomeController {
    private final AppContext ctx;

    @FXML private Button signatureTile;
    @FXML private Button stegoTile;
    @FXML private Button labTile;
    @FXML private Button generalTile;

    public HomeController(AppContext ctx) {
        this.ctx = ctx;
    }

    /** Όλες οι ενότητες είναι πλέον υλοποιημένες και ενεργές. */
    @FXML private void initialize() {
        signatureTile.setDisable(false);
        stegoTile.setDisable(false);
        labTile.setDisable(false);
        generalTile.setDisable(false);
    }

    @FXML private void openEncryption() { ctx.getNavigator().show(Screen.ENCRYPTION); }

    @FXML private void openVault() {
        ctx.getNavigator().show(ctx.getVaultSession().isOpen() ? Screen.VAULT : Screen.VAULT_LIST);
    }

    @FXML private void openSignature() { ctx.getNavigator().show(Screen.SIGNATURE); }

    @FXML private void openStego() { ctx.getNavigator().show(Screen.STEGO); }

    @FXML private void openLab() { ctx.getNavigator().show(Screen.LAB); }

    @FXML private void openGeneral() { ctx.getNavigator().show(Screen.GENERAL); }

    @FXML private void exit() {
        if (ExitGuard.confirmExit(ctx)) Platform.exit();
    }
}
