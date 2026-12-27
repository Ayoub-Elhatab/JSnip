package com.ayoub.jsnip.ui;


import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.stage.Modality;
import javafx.stage.Stage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;

/**
 * Searchable command list.
 */
public class PaletteController {

    @FXML private TextField query;
    @FXML private ListView<String> results;

    /**
     * Shows the palette.
     *
     * @param commands actions by name
     */
    public static void open(Map<String, Runnable> commands) {
        try {
            FXMLLoader loader = new FXMLLoader(PaletteController.class.getResource("/fxml/palette.fxml"));
            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle("Commands");
            stage.setScene(new Scene(loader.load(), 420, 320));
            loader.<PaletteController>getController().bind(commands, stage);
            stage.show();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Wires filtering and selection.
     *
     * @param commands actions by name
     * @param stage palette window
     */
    private void bind(Map<String, Runnable> commands, Stage stage) {
        results.getItems().setAll(commands.keySet());
        results.getSelectionModel().selectFirst();
        query.textProperty().addListener((o, old, text) -> {
            results.getItems().setAll(commands.keySet().stream()
                    .filter(c -> c.toLowerCase().contains(text.toLowerCase())).toList());
            results.getSelectionModel().selectFirst();
        });
        Runnable choose = () -> {
            String name = results.getSelectionModel().getSelectedItem();
            stage.close();
            if (name != null) javafx.application.Platform.runLater(commands.get(name));
        };
        query.setOnAction(e -> choose.run());
        query.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.DOWN) results.getSelectionModel().selectNext();
            if (e.getCode() == KeyCode.UP) results.getSelectionModel().selectPrevious();
            if (e.getCode() == KeyCode.ESCAPE) stage.close();
        });
        results.setOnMouseClicked(e -> choose.run());
    }
}
