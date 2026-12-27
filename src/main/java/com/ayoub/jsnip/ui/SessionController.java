package com.ayoub.jsnip.ui;


import com.ayoub.jsnip.engine.EvalResult;
import com.ayoub.jsnip.engine.ShellEngine;
import com.ayoub.jsnip.session.Store;
import javafx.animation.PauseTransition;
import javafx.util.Duration;
import java.util.List;
import com.ayoub.jsnip.ui.editor.Highlighter;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.VBox;
import org.fxmisc.richtext.CodeArea;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.function.Consumer;

/**
 * One session tab: cells, editor and inspector.
 */
public class SessionController {

    @FXML private ScrollPane scroll;
    @FXML private VBox cells;
    @FXML private CodeArea editor;
    @FXML private ListView<String> variables;
    @FXML private ListView<String> methods;
    @FXML private ListView<String> imports;
    @FXML private Label status;

    private final ShellEngine engine = new ShellEngine();
    private final ContextMenu completions = new ContextMenu();
    private Consumer<String> history = s -> { };
    private boolean running;

    private final Tooltip help = new Tooltip();
    private final PauseTransition pause = new PauseTransition(Duration.millis(600));
    private String file;

    /**
     * Wires the editor keys and highlighting.
     */
    @FXML
    private void initialize() {
        Highlighter.attach(editor);
        editor.addEventFilter(KeyEvent.KEY_PRESSED, this::onKey);
        help.setWrapText(true);
        help.setMaxWidth(600);
        help.setAutoHide(true);
        pause.setOnFinished(e -> underline());
        editor.textProperty().addListener((o, old, text) -> {
            help.hide();
            pause.playFromStart();
            if (text.length() > old.length() && (text.substring(0, editor.getCaretPosition()).endsWith("(")
                    || text.substring(0, editor.getCaretPosition()).endsWith(","))) {
                Platform.runLater(this::showDocs);
            }
        });
        variables.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) showTable();
        });
        Store.read("classpath.txt").lines().filter(l -> !l.isBlank()).forEach(l -> engine.addToClasspath(Path.of(l)));
        String startup = Store.read("startup.jsh");
        if (!startup.isBlank()) engine.eval(startup);
        refresh();
    }

    /**
     * Binds the autosave file and restores its content.
     *
     * @param name file name inside the sessions folder
     */
    public void restore(String name) {
        file = "sessions/" + name;
        String saved = Store.read(file);
        if (!saved.isBlank()) run(saved);
    }

    /** Deletes the autosave file. */
    public void discard() {
        Store.delete(file);
    }

    /** Underlines compile errors in the current input. */
    private void underline() {
        String text = editor.getText();
        if (text.isBlank() || running) return;
        engine.check(text).thenAccept(problems -> Platform.runLater(() -> {
            if (!text.equals(editor.getText())) return;
            problems.forEach(p -> editor.setStyle(p.start(), p.end(), List.of("bad")));
            status.setText(problems.isEmpty() ? "Ready" : problems.getFirst().message().lines().findFirst().orElse(""));
        }));
    }

    /** Shows signatures and Javadoc near the caret. */
    private void showDocs() {
        engine.docs(editor.getText(), editor.getCaretPosition()).thenAccept(text -> Platform.runLater(() -> {
            if (text.isBlank()) return;
            help.setText(text);
            editor.getCaretBounds().ifPresent(b -> help.show(editor, b.getMaxX(), b.getMaxY() + 4));
        }));
    }

    /** Opens the selected variable as a table. */
    private void showTable() {
        String item = variables.getSelectionModel().getSelectedItem();
        if (item == null) return;
        String head = item.substring(0, item.indexOf(" = "));
        String name = head.substring(head.lastIndexOf(' ') + 1);
        engine.table(name).thenAccept(rows -> Platform.runLater(() -> TableController.open(name, rows)));
    }

    /**
     * Handles Enter and Tab.
     *
     * @param event the key event
     */
    private void onKey(KeyEvent event) {
        if (event.getCode() == KeyCode.ENTER) {
            event.consume();
            String text = editor.getText();
            if (event.isShiftDown()) {
                editor.replaceSelection("\n");
            } else if (!running && !text.isBlank()) {
                engine.isComplete(text).thenAccept(done -> Platform.runLater(() -> {
                    if (done) run(text);
                    else editor.replaceSelection("\n");
                }));
            }
        } else if (event.getCode() == KeyCode.SPACE && event.isControlDown()) {
            event.consume();
            showDocs();
        } else if (event.getCode() == KeyCode.TAB) {
            event.consume();
            suggest();
        }
    }

    /**
     * Evaluates code and appends a cell.
     *
     * @param code the code to run
     */
    public void run(String code) {
        if (running) return;
        running = true;
        status.setText("Running");
        editor.clear();
        history.accept(code);
        engine.eval(code).whenComplete((result, error) -> Platform.runLater(() -> {
            running = false;
            status.setText("Ready");
            addCell(error == null ? result : new EvalResult(code, error.toString(), true, 0));
            refresh();
            engine.script().thenAccept(text -> Store.write(file, text));
        }));
    }

    /**
     * Appends a result cell and scrolls down.
     *
     * @param result the result
     */
    private void addCell(EvalResult result) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/cell.fxml"));
            Node node = loader.load();
            loader.<CellController>getController().show(result, this::setInput);
            cells.getChildren().add(node);
            Platform.runLater(() -> scroll.setVvalue(1));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Shows the completion menu at the caret. */
    private void suggest() {
        String text = editor.getText();
        engine.complete(text, editor.getCaretPosition()).thenAccept(list -> Platform.runLater(() -> {
            if (!text.equals(editor.getText())) return;
            completions.getItems().setAll(list.stream().map(entry -> {
                String full = entry.getKey();
                MenuItem item = new MenuItem(full.substring(full.lastIndexOf('\n', entry.getValue() - 1) + 1,
                        entry.getValue()));
                item.setMnemonicParsing(false);
                item.setOnAction(a -> {
                    setInput(full);
                    editor.moveTo(entry.getValue());
                });
                return item;
            }).toList());
            editor.getCaretBounds().ifPresent(b -> completions.show(editor, b.getMaxX(), b.getMaxY()));
        }));
    }

    /** Reloads the inspector lists. */
    private void refresh() {
        engine.state().thenAccept(state -> Platform.runLater(() -> {
            variables.getItems().setAll(state.variables());
            methods.getItems().setAll(state.methods());
            imports.getItems().setAll(state.imports());
        }));
    }

    /**
     * Replaces the editor text.
     *
     * @param code new text
     */
    public void setInput(String code) {
        editor.replaceText(code);
        editor.requestFocus();
    }

    /**
     * Registers the history listener.
     *
     * @param listener receives each run snippet
     */
    public void setHistory(Consumer<String> listener) {
        history = listener;
    }

    /**
     * Adds a classpath entry.
     *
     * @param path JAR or directory
     */
    public void addJar(Path path) {
        Store.write("classpath.txt", Store.read("classpath.txt") + path + "\n");
        engine.addToClasspath(path);
    }

    /**
     * Gives access to the engine.
     *
     * @return the session engine
     */
    public ShellEngine engine() {
        return engine;
    }

    /** Stops the running snippet. */
    @FXML
    private void stop() {
        engine.stop();
    }
}
