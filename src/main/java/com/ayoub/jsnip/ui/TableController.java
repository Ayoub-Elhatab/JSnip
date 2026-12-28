package com.ayoub.jsnip.ui;


import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

/**
 * Table window for a variable.
 */
public class TableController {

    @FXML private TitleBarController titleBarController;
    @FXML private TableView<String[]> table;

    /**
     * Opens a table window.
     *
     * @param title variable name
     * @param rows  header row followed by data rows
     */
    public static void open(String title, List<String[]> rows) {
        if (rows.isEmpty()) return;
        try {
            FXMLLoader loader = new FXMLLoader(TableController.class.getResource("/fxml/table.fxml"));
            Stage stage = new Stage(StageStyle.UNDECORATED);
            stage.setTitle(title);
            stage.setScene(new Scene(loader.load(), 600, 400));
            TableController controller = loader.getController();
            controller.titleBarController.setTitle(title);
            controller.fill(rows);
            stage.setMinWidth(360);
            stage.setMinHeight(220);
            WindowResizer.attach(stage);
            stage.show();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Builds columns from the header and adds the rows.
     *
     * @param rows header row followed by data rows
     */
    private void fill(List<String[]> rows) {
        String[] header = rows.getFirst();
        for (int i = 0; i < header.length; i++) {
            int index = i;
            TableColumn<String[], String> column = new TableColumn<>(header[i]);
            column.setCellValueFactory(d -> new SimpleStringProperty(
                    index < d.getValue().length ? d.getValue()[index] : ""));
            table.getColumns().add(column);
        }
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.getItems().setAll(rows.subList(1, rows.size()));
    }
}
