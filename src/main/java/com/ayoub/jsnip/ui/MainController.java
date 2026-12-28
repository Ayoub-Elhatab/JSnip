package com.ayoub.jsnip.ui;


import com.ayoub.jsnip.JSnipApp;
import com.ayoub.jsnip.classpath.MavenFetcher;
import com.ayoub.jsnip.session.Store;
import javafx.stage.DirectoryChooser;
import java.util.*;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import org.kordamp.ikonli.javafx.FontIcon;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * Main window: tabs, history, files and classpath.
 */
public class MainController {

    @FXML private TabPane tabs;
    @FXML private ListView<String> history;
    @FXML private ListView<String> snippets;
    @FXML private FontIcon themeIcon;

    private final List<SessionController> sessions = new ArrayList<>();
    private int counter;

    /** Restores saved data and sessions. */
    @FXML
    private void initialize() {
        history.setCellFactory(list -> historyCell());
        history.setOnMouseClicked(e -> {
            String code = history.getSelectionModel().getSelectedItem();
            if (code != null) current().setInput(code);
        });
        snippets.setOnMouseClicked(e -> {
            String name = snippets.getSelectionModel().getSelectedItem();
            if (name != null) current().setInput(Store.read("snippets/" + name));
        });
        snippets.getItems().setAll(Store.list("snippets"));
        for (String entry : Store.read("history.txt").split("\0")) {
            if (!entry.isBlank()) history.getItems().add(entry);
        }
        updateThemeIcon();
        List<String> saved = Store.list("sessions");
        saved.forEach(this::openSession);
        if (saved.isEmpty()) newSession();
    }

    /**
     * Creates a one line history cell with the full code as a tooltip.
     *
     * @return the list cell
     */
    private ListCell<String> historyCell() {
        ListCell<String> cell = new ListCell<>() {
            @Override
            protected void updateItem(String code, boolean empty) {
                super.updateItem(code, empty);
                if (empty || code == null) {
                    setText(null);
                    setTooltip(null);
                    return;
                }
                String text = code.strip();
                int end = text.indexOf('\n');
                setText(end < 0 ? text : text.substring(0, end).strip() + " …");
                setTooltip(new Tooltip(text));
            }
        };
        cell.setPrefWidth(0);
        return cell;
    }

    /** Opens a new session tab. */
    @FXML
    private void newSession() {
        openSession(System.currentTimeMillis() + ".jsh");
    }

    /**
     * Opens a tab bound to an autosave file.
     *
     * @param name session file name
     */
    private void openSession(String name) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/session.fxml"));
            Tab tab = new Tab("Session " + ++counter, loader.load());
            SessionController session = loader.getController();
            session.restore(name);
            session.setHistory(code -> {
                history.getItems().add(0, code);
                if (history.getItems().size() > 200) history.getItems().removeLast();
                Store.write("history.txt", String.join("\0", history.getItems()));
            });
            tab.setUserData(session);
            tab.setOnClosed(e -> {
                sessions.remove(session);
                session.discard();
                session.engine().close();
                if (tabs.getTabs().isEmpty()) newSession();
            });
            sessions.add(session);
            tabs.getTabs().add(tab);
            tabs.getSelectionModel().select(tab);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Adds a JAR to the current session. */
    @FXML
    private void addJar() {
        File file = chooser("JAR files", "*.jar").showOpenDialog(tabs.getScene().getWindow());
        if (file != null) current().addJar(file.toPath());
    }

    /** Runs a .jsh script in the current session. */
    @FXML
    private void open() {
        File file = chooser("JShell scripts", "*.jsh").showOpenDialog(tabs.getScene().getWindow());
        if (file == null) return;
        try {
            current().run(Files.readString(file.toPath()));
        } catch (IOException e) {
            error(e);
        }
    }

    /** Saves the current session as a .jsh script. */
    @FXML
    private void save() {
        File file = chooser("JShell scripts", "*.jsh").showSaveDialog(tabs.getScene().getWindow());
        if (file == null) return;
        current().engine().script().thenAccept(text -> {
            try {
                Files.writeString(file.toPath(), text);
            } catch (IOException e) {
                Platform.runLater(() -> error(e));
            }
        });
    }

    /** Saves the last run or selected history entry under a name. */
    @FXML
    private void saveSnippet() {
        String code = history.getSelectionModel().getSelectedItem();
        if (code == null && !history.getItems().isEmpty()) code = history.getItems().getFirst();
        if (code == null) return;
        String text = code;
        ask("Snippet name").ifPresent(name -> {
            Store.write("snippets/" + name.replaceAll("[^\\w -]", "_"), text);
            snippets.getItems().setAll(Store.list("snippets"));
        });
    }

    /** Adds a compiled classes folder. */
    @FXML
    private void addFolder() {
        File dir = new DirectoryChooser().showDialog(tabs.getScene().getWindow());
        if (dir != null) current().addJar(dir.toPath());
    }

    /** Downloads Maven coordinates and adds the JARs. */
    @FXML
    private void addMaven() {
        SessionController session = current();
        ask("groupId:artifactId:version").ifPresent(text -> Thread.ofVirtual().start(() -> {
            try {
                var jars = MavenFetcher.fetch(text);
                Platform.runLater(() -> {
                    jars.forEach(session::addJar);
                    MessageController.show(tabs.getScene().getWindow(), "Maven",
                            "Added " + jars.size() + " JARs", false);
                });
            } catch (Exception e) {
                Platform.runLater(() -> error(e));
            }
        }));
    }

    /** Switches between dark and light. */
    @FXML
    private void toggleTheme() {
        JSnipApp.theme(!JSnipApp.isDark());
        updateThemeIcon();
    }

    /** Shows a sun in dark mode and a moon in light mode. */
    private void updateThemeIcon() {
        themeIcon.setIconLiteral(JSnipApp.isDark() ? "fth-sun" : "fth-moon");
    }

    /** Removes all history entries, including the saved ones. */
    @FXML
    private void clearHistory() {
        history.getItems().clear();
        Store.delete("history.txt");
    }

    /**
     * Prompts for a line of text.
     *
     * @param prompt the question
     * @return the answer, if any
     */
    private Optional<String> ask(String prompt) {
        return PromptController.ask(tabs.getScene().getWindow(), prompt);
    }

    /** Closes every session. */
    public void shutdown() {
        sessions.forEach(s -> s.engine().close());
    }

    /**
     * Finds the selected session.
     *
     * @return the active session controller
     */
    private SessionController current() {
        return (SessionController) tabs.getSelectionModel().getSelectedItem().getUserData();
    }

    /**
     * Builds a filtered file chooser.
     *
     * @param name filter label
     * @param extension filter pattern
     * @return the chooser
     */
    private FileChooser chooser(String name, String extension) {
        FileChooser chooser = new FileChooser();
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(name, extension));
        return chooser;
    }

    /**
     * Shows an error window.
     *
     * @param e the failure
     */
    private void error(Exception e) {
        MessageController.show(tabs.getScene().getWindow(), "Error", String.valueOf(e.getMessage()), true);
    }
}
