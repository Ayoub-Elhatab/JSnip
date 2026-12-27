package com.ayoub.jsnip;


import com.ayoub.jsnip.ui.MainController;
import atlantafx.base.theme.*;
import javafx.application.Platform;
import javafx.scene.input.KeyCombination;
import java.util.Objects;
import java.util.prefs.Preferences;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import java.io.IOException;

/**
 * JavaFX entry point of JSnip.
 */
public class JSnipApp extends Application {

    /**
     * Loads the main window.
     *
     * @param stage the primary stage
     * @throws IOException if the FXML cannot be loaded
     */
    @Override
    public void start(Stage stage) throws IOException {
        theme(isDark());
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/main.fxml"));
        Scene scene = new Scene(loader.load(), 1280, 800);
        scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource("/css/app.css")).toExternalForm());
        MainController controller = loader.getController();
        Platform.runLater(() -> scene.getAccelerators().put(
                KeyCombination.keyCombination("Shortcut+Shift+P"), controller::palette));
        stage.setOnHidden(e -> controller.shutdown());
        stage.setTitle("JSnip");
        stage.setScene(scene);
        stage.show();
    }

    /**
     * Applies and remembers a theme.
     *
     * @param dark true for dark, false for light
     */
    public static void theme(boolean dark) {
        Application.setUserAgentStylesheet(dark
                ? new PrimerDark().getUserAgentStylesheet()
                : new PrimerLight().getUserAgentStylesheet());
        Preferences.userNodeForPackage(JSnipApp.class).put("theme", dark ? "dark" : "light");
    }

    /**
     * Reads the saved theme.
     *
     * @return true if the theme is dark
     */
    public static boolean isDark() {
        return !"light".equals(Preferences.userNodeForPackage(JSnipApp.class).get("theme", "dark"));
    }

    /**
     * Starts the application.
     *
     * @param args command line arguments
     */
    public static void main(String[] args) {
        launch(args);
    }
}
