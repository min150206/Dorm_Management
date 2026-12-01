package com.dorm;

import com.dorm.db.DatabaseConnection;
import com.dorm.db.DatabaseSetup;
import com.dorm.exception.ServiceException;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

import java.io.IOException;

public class App extends Application {

    private static Scene scene;

    @Override
    public void start(Stage stage) throws IOException {
        try {
            DatabaseSetup.initialize();
        } catch (ServiceException e) {
            // Without a database the app cannot work, so show the reason and quit
            new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait();
            Platform.exit();
            return;
        }

        scene = new Scene(loadFXML("LoginPage"));
        stage.setTitle("Dorm Management");
        stage.setScene(scene);
        stage.sizeToScene();
        stage.centerOnScreen();
        stage.show();
    }

    @Override
    public void stop() {
        DatabaseConnection.shutdown();
    }

    public static void setRoot(String fxml) throws IOException {
        scene.setRoot(loadFXML(fxml));
        if (scene.getWindow() != null) {
            scene.getWindow().sizeToScene();
            scene.getWindow().centerOnScreen();
        }
    }

    private static Parent loadFXML(String fxml) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(App.class.getResource(fxml + ".fxml"));
        return fxmlLoader.load();
    }

    public static void main(String[] args) {
        launch();
    }
}
