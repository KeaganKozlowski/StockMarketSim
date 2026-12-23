package com.example.ui;

import atlantafx.base.theme.Styles;

import java.io.IOException;

import com.example.Market;
import com.example.ProfileStore;
import com.example.Settings;
import com.example.Stock;
import com.example.User;
import com.example.Broker;
import com.example.Profile;
import com.example.exchange.Prices;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.*;
import javafx.util.Duration;
import java.util.HashSet;
import java.util.Set;

public class TradingView extends BorderPane {
    private final Market market;
    private final User user;
    private final Broker broker;
    private final Timeline ticker;
    private final Label cashLabel = new Label();
    private final PortfolioPanel portfolioPanel;
    private final Button portfolioButton = new Button();
    private final Button pauseButton = new Button("Pause");
    private final StockTable stockTable;
    private final StockDetailPanel detailPanel;
    private final ProfileStore store;
    private static final int AUTOSAVE_EVERY_TICKS = 30;
    private int ticksSinceSave = 0;
    private boolean fillsSinceSave = false;   // a resting order filled during a tick

    public TradingView(Market market, Broker broker, ProfileStore store, Runnable onLogout, Runnable onOpenSettings) {
        this.market = market;
        this.broker = broker;
        this.user = broker.getUser();
        this.store = store;

        // One tick per second = one simulated trading day
        ticker = new Timeline(new KeyFrame(Duration.seconds(1), e -> onTick()));
        ticker.setCycleCount(Animation.INDEFINITE);

        setTop(buildTopBar(onLogout, onOpenSettings));
        stockTable = new StockTable(market.getStocks());
        setLeft(stockTable);

        detailPanel = new StockDetailPanel(broker, market, this::onTrade);
        detailPanel.show(stockTable.selectedStockProperty().get());   // first row is already selected by default
        portfolioPanel = new PortfolioPanel(broker, market, this::openStock, this::showTrading, this::onTrade);
        stockTable.setOnMouseClicked(e -> showTrading());   // clicking the stock list returns to trading
        user.recordPortfolioValue(market);                            // first point on the portfolio chart
        stockTable.selectedStockProperty().addListener((obs, oldStock, stock) -> {
            detailPanel.show(stock);
            updateActiveStocks();
        });
        setCenter(detailPanel);

        // Tell you when a resting order fills, e.g. during a tick. Registered before the first
        // updateActiveStocks(), because quoting a newly active stock can fill a restored order.
        broker.addRestingFillListener(trade -> {
            boolean bought = Broker.OWNER.equals(trade.buyer());
            detailPanel.showNotice(String.format("Your %s order filled: %d %s at %s",
                    bought ? "buy" : "sell", trade.quantity(), trade.symbol(),
                    Format.money(Prices.toDollars(trade.price()))));
            fillsSinceSave = true;
        });

        updateActiveStocks();
        refreshSummary();
        ticker.play();
    }

    private HBox buildTopBar(Runnable onLogout, Runnable onOpenSettings) {
        Label appName = new Label("StockMarketSim");
        appName.getStyleClass().add(Styles.TITLE_4);
        Label userLabel = new Label(user.getUserName());
        userLabel.getStyleClass().add(Styles.TEXT_MUTED);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);   // pushes everything after it to the right

        Button logout = new Button("Log out");
        logout.getStyleClass().add(Styles.FLAT);
        logout.setOnAction(e -> {
            close();  // otherwise the old screen keeps ticking in the background
            onLogout.run();
        });

        Button settingsButton = new Button("Settings");
        settingsButton.getStyleClass().add(Styles.FLAT);
        settingsButton.setOnAction(e -> onOpenSettings.run());

        pauseButton.getStyleClass().add(Styles.FLAT);
        pauseButton.setTooltip(new Tooltip("Freeze the market while you think"));
        pauseButton.setOnAction(e -> togglePause());

        portfolioButton.getStyleClass().addAll(Styles.FLAT, Styles.TEXT_BOLD);
        portfolioButton.setTooltip(new Tooltip("View your portfolio"));
        portfolioButton.setOnAction(e -> showPortfolio());

        HBox bar = new HBox(24, appName, userLabel, spacer, cashLabel, portfolioButton, pauseButton, settingsButton, logout);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(12, 20, 12, 20));
        bar.setStyle("-fx-border-color: -color-border-default; -fx-border-width: 0 0 1 0;");
        return bar;
    }

    public void setSpeed(Settings.Speed speed){
        ticker.setRate(speed.daysPerSecond());
    }

    /** Pause or resume the market. You can still place and cancel orders while it's paused. */
    private void togglePause() {
        if (ticker.getStatus() == Animation.Status.RUNNING) {
            ticker.pause();
            pauseButton.setText("Resume");
        } else {
            ticker.play();
            pauseButton.setText("Pause");
        }
    }

    private void showPortfolio() {
        portfolioPanel.show();
        setCenter(portfolioPanel);
    }

    private void showTrading(){
        setCenter(detailPanel);
    }

    private void openStock(Stock stock) {
        stockTable.select(stock);
        detailPanel.show(stock);
        setCenter(detailPanel);
    }

    /** After you place or cancel an order: update free cash, which stocks are active, and save. */
    private void onTrade() {
        refreshSummary();
        updateActiveStocks();
        save();
    }

    private void save() {
        ticksSinceSave = 0;
        fillsSinceSave = false;
        try {
            store.save(new Profile(user, market.currentPrices(), market.currentFundamentals(), broker.savedOrders()));
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR, e.getMessage());
            alert.setHeaderText("Couldn't save your profile");
            alert.show();
        }
    }

    /** Stop the simulation and save. Called on log out and when the app quits. */
    public void close() {
        ticker.stop();
        save();
    }

    private void onTick() {
        market.tick();
        updateActiveStocks();
        user.recordPortfolioValue(market);
        stockTable.refresh();
        detailPanel.onTick();
        if (getCenter() == portfolioPanel){
            portfolioPanel.onTick();
        }
        refreshSummary();
        // Save straight away if one of your orders filled, otherwise every 30 days
        if (fillsSinceSave || ++ticksSinceSave >= AUTOSAVE_EVERY_TICKS){
            save();
        }
    }

    private void refreshSummary() {
        double reserved = broker.reservedCash();
        cashLabel.setText(reserved > 0
                ? "Cash " + Format.money(user.getCash()) + " (" + Format.money(broker.availableCash()) + " free)"
                : "Cash " + Format.money(user.getCash()));
        portfolioButton.setText("Portfolio " + Format.money(user.portfolioValue(market)) + "  ›");
    }

    /** Full order-book simulation for the stock you're looking at, the ones you own, and ones you have orders on. */
    private void updateActiveStocks() {
        Set<String> active = new HashSet<>(user.getHoldings().keySet());
        active.addAll(broker.symbolsWithOpenOrders());   // so agents can fill your resting orders
        Stock selected = stockTable.selectedStockProperty().get();
        if (selected != null) {
            active.add(selected.getSymbol());
        }
        market.setActiveSymbols(active);
    }
}