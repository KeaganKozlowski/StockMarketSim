package com.example;

import atlantafx.base.theme.PrimerDark;
import com.example.ui.LoginView;
import com.example.ui.TradingView;
import javafx.application.Application;
import javafx.concurrent.Task;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class MainApp extends Application {
    private Stage stage;
    private Market market;
    private final ProfileStore store = new ProfileStore();

    @Override
    public void start(Stage stage) {
        Application.setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());
        this.stage = stage;
        stage.setTitle("StockMarketSim");
        stage.setScene(new Scene(loadingScreen(), 1280, 800));
        stage.show();
        loadMarketInBackground();
    }

    private VBox loadingScreen() {
        VBox box = new VBox(16, new ProgressIndicator(), new Label("Loading market data…"));
        box.setAlignment(Pos.CENTER);
        return box;
    }

    /** Load the CSV off the UI thread so the window never freezes. Loaded once, reused. */
    private void loadMarketInBackground() {
        Task<Market> task = new Task<>() {
            @Override
            protected Market call() {
                return new Market();
            }
        };
        task.setOnSucceeded(e -> {
            market = task.getValue();
            showLogin();
        });
        task.setOnFailed(e -> {
            Alert alert = new Alert(Alert.AlertType.ERROR, String.valueOf(task.getException()));
            alert.setHeaderText("Couldn't load market data");
            alert.showAndWait();
        });
        Thread thread = new Thread(task, "market-loader");
        thread.setDaemon(true);   // don't keep the app alive if the window closes mid-load
        thread.start();
    }

    private void showLogin() {
        stage.getScene().setRoot(new LoginView(store, this::showTrading));
    }

    private void showTrading(User user) {
        stage.getScene().setRoot(new TradingView(market, user, store, this::showLogin));
    }

    public static void main(String[] args) {
        launch(args);
    }
}