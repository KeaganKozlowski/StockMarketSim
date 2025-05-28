package com.example;

import javafx.scene.Scene;
import javafx.stage.Stage;

// Allows me to manage multiple scenes at a time
public class SceneManager {
    private static Stage primaryStage;

    public static void setStage(Stage stage){
        primaryStage = stage;
    }

    public static void changeScene(Scene scene){
        primaryStage.setScene(scene);
    }

    public static Stage getStage(){
        return primaryStage;
    }
}
