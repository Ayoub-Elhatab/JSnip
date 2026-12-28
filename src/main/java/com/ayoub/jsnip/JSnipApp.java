package com.ayoub.jsnip;


import com.ayoub.jsnip.ui.MainController;
import atlantafx.base.theme.*;
import com.ayoub.jsnip.ui.WindowResizer;
import javafx.collections.ListChangeListener;
import javafx.scene.image.Image;
import javafx.stage.StageStyle;
import javafx.stage.Window;

import java.util.List;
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
        Window.getWindows().addListener((ListChangeListener<Window>) change -> restyle());
        theme(isDark());
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/main.fxml"));
        Scene scene = new Scene(loader.load(), 1280, 800);
        MainController controller = loader.getController();
        stage.initStyle(StageStyle.UNDECORATED);
        stage.setOnHidden(e -> controller.shutdown());
        stage.setTitle("JSnip");
        stage.setScene(scene);
        stage.setMinWidth(800);
        stage.setMinHeight(500);
        WindowResizer.attach(stage);
        stage.getIcons().add(new Image(Objects.requireNonNull(
                getClass().getResourceAsStream("/icons/icon.png"))));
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
        restyle();
    }

    /** Applies the app stylesheets to any stage that does not have them yet. */
    private static void restyle() {
        String palette = isDark() ? "/css/dark.css" : "/css/light.css";
        List<String> sheets = List.of(
                Objects.requireNonNull(JSnipApp.class.getResource("/css/app.css")).toExternalForm(),
                Objects.requireNonNull(JSnipApp.class.getResource(palette)).toExternalForm());
        for (Window window : Window.getWindows()) {
            if (window instanceof Stage stage && stage.getScene() != null
                    && !stage.getScene().getStylesheets().equals(sheets)) {
                stage.getScene().getStylesheets().setAll(sheets);
            }
        }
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
