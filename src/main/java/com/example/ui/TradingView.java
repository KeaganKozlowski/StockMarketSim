package com.example.ui;

import atlantafx.base.theme.Styles;
import com.example.Market;
import com.example.Stock;
import com.example.User;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.util.Duration;

public class TradingView extends BorderPane {
    private final Market market;
    private final User user;
    private final Timeline ticker;
    private final Label cashLabel = new Label();
    private final Label valueLabel = new Label();
    private final StockTable stockTable;

    public TradingView(Market market, User user, Runnable onLogout) {
        this.market = market;
        this.user = user;

        // One tick per second = one simulated trading day
        ticker = new Timeline(new KeyFrame(Duration.seconds(1), e -> onTick()));
        ticker.setCycleCount(Animation.INDEFINITE);

        setTop(buildTopBar(onLogout));
        stockTable = new StockTable(market.getStocks());
        setLeft(stockTable);

        // This is a temporary panel until we the next GUI overhaul 3/4
        Label placeholder = new Label("Select a stock");
        placeholder.getStyleClass().add(Styles.TITLE_3);
        stockTable.selectedStockProperty().addListener((obs, oldStock, stock) ->
        placeholder.setText(stock == null ? "Select a stock" : stock.getSymbol() + " · " + stock.getName()));
        setCenter(placeholder);

        refreshSummary();
        ticker.play();
    }

    private HBox buildTopBar(Runnable onLogout) {
        Label appName = new Label("StockMarketSim");
        appName.getStyleClass().add(Styles.TITLE_4);
        Label userLabel = new Label(user.getUserName());
        userLabel.getStyleClass().add(Styles.TEXT_MUTED);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);   // pushes everything after it to the right

        valueLabel.getStyleClass().add(Styles.TEXT_BOLD);

        Button logout = new Button("Log out");
        logout.getStyleClass().add(Styles.FLAT);
        logout.setOnAction(e -> {
            ticker.stop();   // otherwise the old screen keeps ticking in the background
            onLogout.run();
        });

        HBox bar = new HBox(24, appName, userLabel, spacer, cashLabel, valueLabel, logout);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(12, 20, 12, 20));
        bar.setStyle("-fx-border-color: -color-border-default; -fx-border-width: 0 0 1 0;");
        return bar;
    }

    private void onTick() {
        market.tick();
        stockTable.refresh();
        refreshSummary();
    }

    private void refreshSummary() {
        cashLabel.setText("Cash " + Format.money(user.getCash()));
        valueLabel.setText("Portfolio " + Format.money(user.portfolioValue(market)));
    }
}