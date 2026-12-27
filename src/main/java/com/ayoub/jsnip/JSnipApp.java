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
        theme(Preferences.userNodeForPackage(JSnipApp.class).get("theme", "dark"));
        FXMLLoader loader = new FXMLLoader(getClass().getResource("main.fxml"));
        Scene scene = new Scene(loader.load(), 1280, 800);
        scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource("app.css")).toExternalForm());
        Platform.runLater(() -> scene.getAccelerators().put(KeyCombination.keyCombination("Shortcut+Shift+P"),
                ((MainController) loader.getController())::palette));
        MainController controller = loader.getController();
        stage.setOnHidden(e -> controller.shutdown());
        stage.setTitle("JSnip");
        stage.setScene(scene);
        stage.show();
    }

    /**
     * Applies and remembers a theme.
     *
     * @param name dark, nord or light
     */
    public static void theme(String name) {
        var theme = switch (name) {
            case "nord" -> new NordDark();
            case "light" -> new PrimerLight();
            default -> new PrimerDark();
        };
        Application.setUserAgentStylesheet(theme.getUserAgentStylesheet());
        Preferences.userNodeForPackage(JSnipApp.class).put("theme", name);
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
