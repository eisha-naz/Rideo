package com.rideo.util;

import java.io.IOException;
import java.net.URL;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;

/**
 * Manages top-level screen transitions and overlay registration.
 */
public final class Nav {

    private static final StackPane ROOT = new StackPane();
    private static final StackPane SCREEN_HOST = new StackPane();
    private static final StackPane OVERLAY = new StackPane();
    private static Node current;

    static {
        OVERLAY.setPickOnBounds(false);
        ROOT.getChildren().addAll(SCREEN_HOST, OVERLAY);
        Anim.registerOverlay(OVERLAY);
    }

    private Nav() {
    }

    /**
     * Returns the root scene container housing screens and the animation/toast overlay.
     *
     * @return root {@link StackPane}
     */
    public static StackPane root() {
        return ROOT;
    }

    /**
     * Returns the shared overlay pane above the active screen.
     *
     * @return overlay {@link StackPane}
     */
    public static StackPane overlay() {
        return OVERLAY;
    }

    /**
     * Navigates to an FXML screen located under {@code /fxml/<screen>.fxml}.
     *
     * @param screen screen name without extension
     */
    public static void go(String screen) {
        try {
            URL resource = Nav.class.getResource("/fxml/" + screen + ".fxml");
            if (resource == null) {
                throw new IOException("Missing FXML resource: /fxml/" + screen + ".fxml");
            }
            Node next = FXMLLoader.load(resource);
            Anim.swap(SCREEN_HOST, current, next);
            current = next;
        } catch (IOException | RuntimeException e) {
            e.printStackTrace();
            throw new IllegalStateException("Failed loading screen: " + screen, e);
        }
    }
}
