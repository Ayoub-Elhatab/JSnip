package com.ayoub.jsnip.ui;


import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Optional;

/**
 * Modal text prompt with the custom title bar.
 */
public class PromptController {

    @FXML private Label message;
    @FXML private TextField input;
    @FXML private TitleBarController titleBarController;

    private String answer;

    /**
     * Shows the prompt and waits for the answer.
     *
     * @param owner the parent window
     * @param text  the question
     * @return the entered text, empty if cancelled or blank
     */
    public static Optional<String> ask(Window owner, String text) {
        try {
            FXMLLoader loader = new FXMLLoader(PromptController.class.getResource("/fxml/prompt.fxml"));
            Stage stage = new Stage(StageStyle.UNDECORATED);
            stage.initOwner(owner);
            stage.initModality(Modality.WINDOW_MODAL);
            stage.setScene(new Scene(loader.load()));
            PromptController controller = loader.getController();
            controller.message.setText(text);
            controller.titleBarController.useAsDialog();
            stage.showAndWait();
            return Optional.ofNullable(controller.answer).filter(s -> !s.isBlank());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Keeps the answer and closes. */
    @FXML
    private void accept() {
        answer = input.getText();
        cancel();
    }

    /** Closes the window. */
    @FXML
    private void cancel() {
        input.getScene().getWindow().hide();
    }
}