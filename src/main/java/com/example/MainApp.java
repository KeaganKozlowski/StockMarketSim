package com.example;

import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import com.example.pricemodel.RandomWalkModel;
import com.example.ui.LoginView;
import com.example.ui.SettingsDialog;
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
import java.io.IOException;
import java.util.List;

public class MainApp extends Application {
    private Stage stage;
    private List<Stock> stockTemplate;   // parsed once, never ticked; each profile gets its own copy
    private TradingView tradingView;     // the open trading screen, so it can be saved on quit
    private final ProfileStore store = new ProfileStore();
    private final SettingsStore settingsStore = new SettingsStore();
    private Settings settings;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        settings = settingsStore.load();
        applyTheme(settings.theme());

        stage.setTitle("StockMarketSim");
        stage.setScene(new Scene(loadingScreen(), settings.windowWidth(), settings.windowHeight()));
        stage.setMinWidth(800);
        stage.setMinHeight(600);
        stage.setMaximized(settings.maximised());
        stage.show();
        loadStocksInBackground();
    }

    private VBox loadingScreen() {
        VBox box = new VBox(16, new ProgressIndicator(), new Label("Loading market data…"));
        box.setAlignment(Pos.CENTER);
        return box;
    }

    /** Parse the CSV off the UI thread so the window never freezes. Done once per launch. */
    private void loadStocksInBackground() {
        Task<List<Stock>> task = new Task<>() {
            @Override
            protected List<Stock> call() {
                return Market.loadStocksFromCSV();
            }
        };
        task.setOnSucceeded(e -> {
            stockTemplate = task.getValue();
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
        tradingView = null;
        stage.getScene().setRoot(new LoginView(store, this::showTrading, this::openSettings));
    }

    private void showTrading(Profile profile) {
        // Each profile gets its own market: fresh copies of every stock, then its saved state
        List<Stock> copies = stockTemplate.stream().map(Stock::copy).toList();
        Market market = new Market(copies, new RandomWalkModel());
        market.restorePrices(profile.marketPrices());
        market.restoreFundamentals(profile.fundamentals());

        Broker broker = new Broker(profile.user(), market);
        broker.restoreOrders(profile.openOrders());

        tradingView = new TradingView(market, broker, store, this::showLogin, this::openSettings);
        tradingView.setSpeed(settings.speed());
        stage.getScene().setRoot(tradingView);
    }

    // ---- Settings ----

    private void openSettings() {
        new SettingsDialog(stage, captureWindow())
                .showAndWait()
                .ifPresent(this::applySettings);
    }

    private void applySettings(Settings newSettings) {
        settings = newSettings;
        applyTheme(settings.theme());

        stage.setMaximized(settings.maximised());
        if (!settings.maximised()
                && (stage.getWidth() != settings.windowWidth() || stage.getHeight() != settings.windowHeight())) {
            stage.setWidth(settings.windowWidth());
            stage.setHeight(settings.windowHeight());
            stage.centerOnScreen();
        }

        if (tradingView != null) {
            tradingView.setSpeed(settings.speed());
        }
        saveSettings();
    }

    /** Swapping the stylesheet restyles every open screen and dialog straight away. */
    private void applyTheme(Settings.Theme theme) {
        String stylesheet = theme == Settings.Theme.LIGHT
                ? new PrimerLight().getUserAgentStylesheet()
                : new PrimerDark().getUserAgentStylesheet();
        Application.setUserAgentStylesheet(stylesheet);
    }

    /** Current settings plus the window's real size, so resizing by hand is remembered. */
    private Settings captureWindow() {
        if (stage.isMaximized()) {
            // Keep the normal size, so un-maximising later goes back to it
            return settings.withWindow(settings.windowWidth(), settings.windowHeight(), true);
        }
        return settings.withWindow(stage.getWidth(), stage.getHeight(), false);
    }

    private void saveSettings() {
        try {
            settingsStore.save(settings);
        } catch (IOException e) {
            System.err.println("Couldn't save settings: " + e.getMessage());
        }
    }

    /** JavaFX calls this when the app quits, including Cmd+Q and closing the window. */
    @Override
    public void stop() {
        if (tradingView != null) {
            tradingView.close();
        }
        settings = captureWindow();
        saveSettings();
    }

    public static void main(String[] args) {
        launch(args);
    }
}