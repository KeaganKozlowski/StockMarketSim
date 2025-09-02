package com.example;

// JavaFx libraries
import javafx.application.Application;
import javafx.beans.binding.Bindings;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.scene.text.Font;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.binding.BooleanBinding; // Import this for boolean binding
// File libraries
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
// Other libraries

public class MainApp extends Application {
    private Stage primaryStage;
    private User currentUser;
    private Market currentMarket;
    @Override
    public void start(Stage stage) throws Exception {
        // Calling scripts that load and retrieve data from DB as soon as app starts


        this.primaryStage = stage;

        // Starting Label
        Label labelStart = new Label("Welcome to the Virtual Stock Market Trading Simulator");
        labelStart.setFont(new Font("Arial", 20));

        // Dropdown
        ComboBox<String> comboBox = new ComboBox<>();
        String[] users = userSelector(); // Adds name of all files to a list, then add those names to the dropdown
        for (String user : users) {
            comboBox.getItems().add(user);
        }
        comboBox.setPromptText("Select user"); // Prompt text to instruct the user what to do
        //comboBox.setValue("Create a new user"); // Default value which forces the user to create a new user, cant use or else it will overwrite the prompt text

        // Buttons
        Button continueButton = new Button("Continue");
        Button settingsButton = new Button("Settings");
        Button quitButton = new Button("Quit");

        // Layout
        //SceneManager.setStage(primaryStage);
        VBox vBox = new VBox(10);
        vBox.setStyle("-fx-background-color: #B2BEB5");
        vBox.setAlignment(Pos.CENTER);
        vBox.getChildren().addAll(
                labelStart,
                comboBox,
                continueButton,
                settingsButton,
                quitButton
        );

        // Setting the main scene
        Scene mainScene = new Scene(vBox, 1024, 768);
        primaryStage.setScene(mainScene);
        primaryStage.setTitle("Virtual Stock Market Trading Simulator");
        primaryStage.show();

        // Disabling Continue button till user selects an option
        continueButton.disableProperty().bind(
                Bindings.createBooleanBinding(
                        () -> comboBox.valueProperty().isNull().get(), // Condition is true if value is null, else false
                        comboBox.valueProperty() // Observable property that the binding depends on
                )
        );

        // Continue Button Action -> So that it works
        continueButton.setOnAction(e -> {
            String selectedUser = comboBox.getValue().replace(".txt",""); // Replacing the file extension as the user doesn't need to see that
            System.out.println(selectedUser);
            // Initializing the current object
            if (selectedUser.equals("test")) { // Admin user for testing purposes
                this.currentUser = new User("test");
            } else if (selectedUser.equals("Create new user")) {
                this.currentUser = new User("newUser");
            } else {
                // Read the file to get values to enter into User account
                List<String> data = readUserFile(selectedUser);
                this.currentUser = new User(data.get(0), Integer.parseInt(data.get(1)), data.get(2), data.get(3)); // When you read from a file all data will be of type string, so need to declare it
            }
            this.currentUser.showUserInformation();
            Label secondScreenLabel = new Label("");
            Button backButton = new Button("Back");
            VBox secondLayout = new VBox(10, secondScreenLabel, backButton);
            Scene secondScene = new Scene(secondLayout, 1024, 768);
            backButton.setOnAction(b -> primaryStage.setScene(mainScene));
            primaryStage.setScene(secondScene);
            // Setting up the market when you load into a user's profile
            setupMarket();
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

        // Creating secondary profile/next stage screen
        
    }

    /// Setup for the app
    // When you first open the app you get to select which user you want to use, return list to be used in dropdown list
    private String[] userSelector(){
        List<String> users = fileList();
        int length = users.size(); // number of users in users directory
        String[] unloadedUsers = new String[length + 1]; // Place to store dedicated users
        unloadedUsers[length] = "Create new user";
        if (length > 0) {
            int i = 0;
            for (String user : users) {
                unloadedUsers[i++] = user;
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

    // Read the user's file
    private List<String> readUserFile(String fileName){
        String path = "src/main/resources/users/" + fileName + ".txt";
        Path filePath = Paths.get(path);
        try {
            List<String> data = Files.readAllLines(filePath);
            return data;
        } catch (IOException e){
            System.err.println("Error reading file" + e.getMessage());
            e.printStackTrace();
            return Collections.emptyList();
        }
    }

    // Setting up the market for trading
    private void setupMarket(){
        this.currentMarket = new Market(); // Works now
        //currentMarket.showStocks(); -> Cluttering up my terminal
    }

    private void retrieveData(){

    }

    private void loadData(){
        
    }

    public static void main(String[] args) {
        launch(args);
    }

    // Adding ability to search through market for specific stock

}

