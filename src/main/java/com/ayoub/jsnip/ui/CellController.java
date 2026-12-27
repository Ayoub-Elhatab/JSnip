package com.ayoub.jsnip.ui;


import com.ayoub.jsnip.engine.EvalResult;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import java.util.function.Consumer;

/**
 * One history cell.
 */
public class CellController {

    @FXML private Label source;
    @FXML private Label output;
    @FXML private Label time;

    private Consumer<String> onEdit;

    /**
     * Fills the cell.
     *
     * @param result the evaluation result
     * @param onEdit called with the source when the user wants to edit it
     */
    public void show(EvalResult result, Consumer<String> onEdit) {
        this.onEdit = onEdit;
        source.setText(result.source());
        output.setText(result.output());
        output.setManaged(!result.output().isEmpty());
        if (result.failed()) output.getStyleClass().add("error");
        time.setText(result.millis() + " ms");
    }

    /**
     * Copies the cell source back to the editor.
     */
    @FXML
    private void edit() {
        onEdit.accept(source.getText());
    }
}
