package com.ayoub.jsnip.ui;


import javafx.fxml.FXML;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.stage.Screen;
import javafx.stage.Stage;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * Custom window title bar.
 */
public class TitleBarController {

    @FXML private HBox bar;
    @FXML private Label title;
    @FXML private FontIcon maximizeIcon;
    @FXML private Button minimizeButton;
    @FXML private Button maximizeButton;

    private Rectangle2D restore;
    private double offsetX;
    private double offsetY;

    /**
     * Remembers where the drag started.
     *
     * @param event the mouse event
     */
    @FXML
    private void press(MouseEvent event) {
        offsetX = event.getScreenX() - stage().getX();
        offsetY = event.getScreenY() - stage().getY();
    }

    /**
     * Moves the window.
     *
     * @param event the mouse event
     */
    @FXML
    private void drag(MouseEvent event) {
        if (restore != null) return;
        stage().setX(event.getScreenX() - offsetX);
        stage().setY(event.getScreenY() - offsetY);
    }

    /**
     * Maximizes or restores on double click.
     *
     * @param event the mouse event
     */
    @FXML
    private void click(MouseEvent event) {
        if (maximizeButton.isVisible() && event.getButton() == MouseButton.PRIMARY
                && event.getClickCount() == 2) {
            toggleMaximize();
        }
    }

    /** Minimizes the window. */
    @FXML
    private void minimize() {
        stage().setIconified(true);
    }

    /** Switches between maximized and normal size, keeping the taskbar visible. */
    @FXML
    private void toggleMaximize() {
        Stage stage = stage();
        Rectangle2D target = restore;
        if (restore == null) {
            restore = new Rectangle2D(stage.getX(), stage.getY(), stage.getWidth(), stage.getHeight());
            target = Screen.getScreensForRectangle(restore).stream()
                    .findFirst().orElse(Screen.getPrimary()).getVisualBounds();
        } else {
            restore = null;
        }
        stage.setX(target.getMinX());
        stage.setY(target.getMinY());
        stage.setWidth(target.getWidth());
        stage.setHeight(target.getHeight());
        stage.getProperties().put("maximized", restore != null);
        maximizeIcon.setIconLiteral(restore != null ? "fth-copy" : "fth-square");
    }

    /** Closes the window. */
    @FXML
    private void close() {
        stage().close();
    }

    /**
     * Finds the window holding the bar.
     *
     * @return the stage
     */
    private Stage stage() {
        return (Stage) bar.getScene().getWindow();
    }

    /**
     * Sets the text shown in the bar.
     *
     * @param text the title
     */
    public void setTitle(String text) {
        title.setText(text);
    }

    /** Leaves only the close button. */
    public void useAsDialog() {
        for (Button button : new Button[]{minimizeButton, maximizeButton}) {
            button.setVisible(false);
            button.setManaged(false);
        }
    }
}