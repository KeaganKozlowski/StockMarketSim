package com.example;

// JavaFx libraries
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
// File libraries
import java.io.File;
import java.io.IOException;

public class MainApp extends Application {
    @Override
    public void start(Stage stage) {
        Label label = new Label("Hello, JavaFX!");
        StackPane root = new StackPane(label);
        Scene scene = new Scene(root, 400, 300);
        stage.setTitle("JavaFX App");
        stage.setScene(scene);
        stage.show();
    }

    /// Setup for the app
    // When you first open the app you get to select which user you want to use
    private void userSelector(){

    }
    // Load the data from the various apis into a text file, for later
    private void loadData(){

    }


    public static void main(String[] args) {
        launch(args);
    }
}
