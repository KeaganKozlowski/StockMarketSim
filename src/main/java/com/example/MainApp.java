package com.example;

// JavaFx libraries
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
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
    public void start(Stage primaryStage) throws Exception {
        // Dropdown
        ComboBox<String> comboBox = new ComboBox<>();
        String[] users = userSelector(); // Adds name of all files to a list, then add those names to the dropdown
        for (String user : users) {
            comboBox.getItems().add(user);
        }
        comboBox.setValue("Select a user");

        // Buttons
        Button continueButton = new Button("Continue");
        Button settingsButton = new Button("Settings");
        Button quitButton = new Button("Quit");

        // Layout
        //SceneManager.setStage(primaryStage);
        VBox vBox = new VBox(10);
        vBox.setStyle("-fx-background-color: #B2BEB5");
        vBox.getChildren().addAll(comboBox, continueButton, settingsButton, quitButton);

        // Setting the main scene
        Scene mainScene = new Scene(vBox, 1280, 900);
        primaryStage.setScene(mainScene);
        primaryStage.setTitle("Virtual com.example.Stock Market Trading Simulator");
        primaryStage.show();

        // Continue Button Action -> So that it works
        continueButton.setOnAction(e -> {
            Label secondScreenLabel = new Label("");
            Button backButton = new Button("Back");
            VBox secondLayout = new VBox(10, secondScreenLabel, backButton);
            Scene secondScene = new Scene(secondLayout, 400, 300);
            backButton.setOnAction(b -> primaryStage.setScene(mainScene));
            primaryStage.setScene(secondScene);
        });

        // Setting Button Action -> So that it works
        settingsButton.setOnAction(e -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Settings");
            alert.setHeaderText("Settings Placeholder(temp)");
            alert.setContentText("Setting will be able to be configured from here");
            alert.showAndWait();
            /// Will be wanting to at least change screen size and potentially background colour (light or dark mode)
        });

        // Quit Button Action -> So that it works
        quitButton.setOnAction(e -> {
            primaryStage.close();
        });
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

    // Setting up the market for trading
    private void setupMarket(){

    }

    public static void main(String[] args) {
        launch(args);
    }
}

