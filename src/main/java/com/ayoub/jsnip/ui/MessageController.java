package com.ayoub.jsnip.ui;


import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * Modal message window with the custom title bar.
 */
public class MessageController {

    @FXML private Label message;
    @FXML private TitleBarController titleBarController;

    /**
     * Shows a message and waits until it is closed.
     *
     * @param owner the parent window
     * @param title text for the title bar
     * @param text  the message
     * @param error whether to color the message as an error
     */
    public static void show(Window owner, String title, String text, boolean error) {
        try {
            FXMLLoader loader = new FXMLLoader(MessageController.class.getResource("/fxml/message.fxml"));
            Stage stage = new Stage(StageStyle.UNDECORATED);
            stage.initOwner(owner);
            stage.initModality(Modality.WINDOW_MODAL);
            stage.setScene(new Scene(loader.load()));
            MessageController controller = loader.getController();
            controller.titleBarController.useAsDialog();
            controller.titleBarController.setTitle(title);
            controller.message.setText(text);
            if (error) controller.message.getStyleClass().add("error");
            stage.showAndWait();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Closes the window. */
    @FXML
    private void close() {
        message.getScene().getWindow().hide();
    }
}