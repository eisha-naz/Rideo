package com.rideo;

import atlantafx.base.theme.PrimerDark;
import com.rideo.persistence.HibernateUtil;
import com.rideo.service.DataSeeder;
import com.rideo.service.ServiceRegistry;
import com.rideo.util.Nav;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * JavaFX desktop entry point for the Rideo FAST-NUCES ride-sharing application.
 */
public class App extends Application {

    @Override
    public void start(Stage stage) {
        // Initialize Hibernate Singleton, Services, and Seed initial campus data
        ServiceRegistry registry = ServiceRegistry.get();
        DataSeeder.seedIfEmpty(registry);

        Application.setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());
        Scene scene = new Scene(Nav.root(), 1240, 780);
        scene.getStylesheets().add(App.class.getResource("/style.css").toExternalForm());

        stage.setTitle("Rideo — FAST-NUCES Ride Sharing");
        stage.setMinWidth(1040);
        stage.setMinHeight(680);
        stage.setScene(scene);
        stage.show();
        Nav.go("login");
    }

    @Override
    public void stop() {
        HibernateUtil.shutdown();
    }

    /**
     * Launches the Rideo JavaFX application.
     *
     * @param args CLI arguments
     */
    public static void main(String[] args) {
        launch(args);
    }
}
