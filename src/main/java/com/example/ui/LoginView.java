package com.example.ui;

import atlantafx.base.theme.Styles;
import com.example.ProfileStore;
import com.example.User;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import java.util.function.Consumer;

public class LoginView extends VBox {
    private static final double WIDTH = 280;
    private final ProfileStore store = new ProfileStore();
    private final Consumer<User> onLogin;
    private final ComboBox<String> profiles = new ComboBox<>();

    public LoginView(Consumer<User> onLogin) {
        super(14);
        this.onLogin = onLogin;
        setAlignment(Pos.CENTER);
        setFillWidth(false);   // keep the column narrow instead of stretching edge to edge

        Label title = new Label("StockMarketSim");
        title.getStyleClass().add(Styles.TITLE_1);
        Label subtitle = new Label("Trade 5,000+ real stocks with virtual money");
        subtitle.getStyleClass().add(Styles.TEXT_MUTED);

        profiles.getItems().setAll(store.listProfiles());
        profiles.setPromptText("Select a profile");
        profiles.setPrefWidth(WIDTH);

        Button continueButton = new Button("Continue");
        continueButton.getStyleClass().add(Styles.ACCENT);
        continueButton.setDefaultButton(true);   // Enter key presses it
        continueButton.setPrefWidth(WIDTH);
        continueButton.disableProperty().bind(profiles.valueProperty().isNull());
        continueButton.setOnAction(e -> loadSelected());

        Button newButton = new Button("New profile");
        newButton.setPrefWidth(WIDTH);
        newButton.setOnAction(e -> createProfile());

        Button quitButton = new Button("Quit");
        quitButton.getStyleClass().add(Styles.FLAT);
        quitButton.setOnAction(e -> Platform.exit());

        getChildren().addAll(title, subtitle, profiles, continueButton, newButton, quitButton);
    }

    private void loadSelected() {
        try {
            onLogin.accept(store.load(profiles.getValue()));
        } catch (Exception e) {
            showError("Couldn't load profile", e.getMessage());
        }
    }

    private void createProfile() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("New profile");
        dialog.setHeaderText("Choose a profile name");
        dialog.setContentText("Name:");
        dialog.showAndWait().map(String::trim).ifPresent(name -> {
            if (!name.matches("[A-Za-z0-9_-]{1,20}")) {
                showError("Invalid name", "Use 1–20 letters, numbers, - or _.");
            } else if (store.exists(name)) {
                showError("Name taken", "A profile called \"" + name + "\" already exists.");
            } else {
                onLogin.accept(new User(name));   // saved to disk in Phase 2
            }
        });
    }

    private void showError(String header, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setHeaderText(header);
        alert.showAndWait();
    }
}