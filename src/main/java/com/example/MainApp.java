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
        // Adding user dropdown list
    }

    /// Setup for the app
    // When you first open the app you get to select which user you want to use, return list to be used in dropdown list
    private void userSelector(){
        int length = 0; // number of users in users directory
        String[] unloadedUsers = new String[length + 1]; // Place to store dedicated users
        unloadedUsers[length] = "Create new user";
        for (String user: users){

        }
    }
    // Load the data from the various apis into a text file, for later
    private void loadData(String user){
        ;
    }


    public static void main(String[] args) {
        launch(args);
    }
}
