package com.example;

// JavaFx libraries
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
// File libraries
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class MainApp extends Application {
    @Override
    public void start(Stage stage) {
        Label label = new Label("Hello, JavaFX!");
        StackPane root = new StackPane(label);
        Scene scene = new Scene(root, 1280, 900);
        stage.setTitle("JavaFX App");
        stage.setScene(scene);
        stage.show();
        // Adding user dropdown list
    }

    /// Setup for the app
    // When you first open the app you get to select which user you want to use, return list to be used in dropdown list
    private String[] userSelector(){
        List<String> users = fileList();
        int length = users.size(); // number of users in users directory
        String[] unloadedUsers = new String[length + 1]; // Place to store dedicated users
        unloadedUsers[length] = "Create new user";
        if (length > 0) {
            for (String user : users) {
                for (int i = 0; i < length; i++) {
                    unloadedUsers[i] = user;
                }
            }
        }
        return unloadedUsers;
    }

    // Counts the number of files in users directory
    private List<String> fileList(){
        Path directory = Paths.get("src/main/resources/users");
        if (!Files.exists(directory)) {
            System.err.println("Directory does not exist");
            return Collections.emptyList();
        }
        if (!Files.isDirectory(directory)) {
            System.err.println("Directory is not a directory");
        }
        try (Stream<Path> stream = Files.list(directory)){
            return stream
                    .filter(Files::isRegularFile)
                    .map(Path::getFileName)
                    .map(Path::toString)
                    .collect(Collectors.toList());
        } catch (SecurityException | IOException e){
            System.err.println("Permission denied for directory");
            return Collections.emptyList();
        }
    }
    public static void main(String[] args) {
        launch(args);
    }
}
