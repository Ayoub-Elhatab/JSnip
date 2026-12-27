package com.ayoub.jsnip.ui;


import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;

/**
 * Edge resizing for an undecorated stage.
 */
public final class WindowResizer {

    private static final int BORDER = 6;

    private final Stage stage;
    private boolean left;
    private boolean right;
    private boolean top;
    private boolean bottom;

    /**
     * Creates a resizer.
     *
     * @param stage the window to resize
     */
    private WindowResizer(Stage stage) {
        this.stage = stage;
    }

    /**
     * Enables resizing on a stage that already has a scene.
     *
     * @param stage the window to resize
     */
    public static void attach(Stage stage) {
        WindowResizer resizer = new WindowResizer(stage);
        Scene scene = stage.getScene();
        scene.addEventFilter(MouseEvent.MOUSE_MOVED, resizer::move);
        scene.addEventFilter(MouseEvent.MOUSE_PRESSED, resizer::press);
        scene.addEventFilter(MouseEvent.MOUSE_DRAGGED, resizer::drag);
    }

    /**
     * Detects the hovered edge and sets the cursor.
     *
     * @param event the mouse event
     */
    private void move(MouseEvent event) {
        Scene scene = stage.getScene();
        boolean enabled = !Boolean.TRUE.equals(stage.getProperties().get("maximized"));
        left = enabled && event.getSceneX() < BORDER;
        right = enabled && event.getSceneX() > scene.getWidth() - BORDER;
        top = enabled && event.getSceneY() < BORDER;
        bottom = enabled && event.getSceneY() > scene.getHeight() - BORDER;
        Cursor cursor = Cursor.DEFAULT;
        if (left) cursor = top ? Cursor.NW_RESIZE : bottom ? Cursor.SW_RESIZE : Cursor.W_RESIZE;
        else if (right) cursor = top ? Cursor.NE_RESIZE : bottom ? Cursor.SE_RESIZE : Cursor.E_RESIZE;
        else if (top) cursor = Cursor.N_RESIZE;
        else if (bottom) cursor = Cursor.S_RESIZE;
        scene.setCursor(cursor);
    }

    /**
     * Stops edge clicks from reaching the controls.
     *
     * @param event the mouse event
     */
    private void press(MouseEvent event) {
        if (left || right || top || bottom) event.consume();
    }

    /**
     * Resizes while dragging an edge.
     *
     * @param event the mouse event
     */
    private void drag(MouseEvent event) {
        if (!(left || right || top || bottom)) return;
        if (right) stage.setWidth(Math.max(stage.getMinWidth(), event.getScreenX() - stage.getX()));
        if (bottom) stage.setHeight(Math.max(stage.getMinHeight(), event.getScreenY() - stage.getY()));
        double width = stage.getX() + stage.getWidth() - event.getScreenX();
        if (left && width >= stage.getMinWidth()) {
            stage.setX(event.getScreenX());
            stage.setWidth(width);
        }
        double height = stage.getY() + stage.getHeight() - event.getScreenY();
        if (top && height >= stage.getMinHeight()) {
            stage.setY(event.getScreenY());
            stage.setHeight(height);
        }
        event.consume();
    }
}