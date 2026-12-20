package com.example.ui;

import atlantafx.base.theme.Styles;

import java.io.IOException;

import com.example.Market;
import com.example.ProfileStore;
import com.example.Stock;
import com.example.User;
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

public class TradingView extends BorderPane {
    private final Market market;
    private final User user;
    private final Timeline ticker;
    private final Label cashLabel = new Label();
    private final PortfolioPanel portfolioPanel;
    private final Button portfolioButton = new Button();
    private final StockTable stockTable;
    private final StockDetailPanel detailPanel;
    private final ProfileStore store;

    public TradingView(Market market, User user, ProfileStore store, Runnable onLogout) {
        this.market = market;
        this.user = user;
        this.store = store;

        // One tick per second = one simulated trading day
        ticker = new Timeline(new KeyFrame(Duration.seconds(1), e -> onTick()));
        ticker.setCycleCount(Animation.INDEFINITE);

        setTop(buildTopBar(onLogout));
        stockTable = new StockTable(market.getStocks());
        setLeft(stockTable);

        detailPanel = new StockDetailPanel(user, this::onTrade);
        detailPanel.show(stockTable.selectedStockProperty().get());   // first row is already selected by default
        portfolioPanel = new PortfolioPanel(user, market, this::openStock);
        stockTable.setOnMouseClicked(e -> setCenter(detailPanel));   // clicking the stock list returns to trading
        user.recordPortfolioValue(market);                            // first point on the portfolio chart
        stockTable.selectedStockProperty().addListener((obs, oldStock, stock) -> detailPanel.show(stock));
        setCenter(detailPanel);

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

        Button logout = new Button("Log out");
        logout.getStyleClass().add(Styles.FLAT);
        logout.setOnAction(e -> {
            ticker.stop();   // otherwise the old screen keeps ticking in the background
            onLogout.run();
        });

        portfolioButton.getStyleClass().addAll(Styles.FLAT, Styles.TEXT_BOLD);
        portfolioButton.setTooltip(new Tooltip("View your portfolio"));
        portfolioButton.setOnAction(e -> showPortfolio());

        HBox bar = new HBox(24, appName, userLabel, spacer, cashLabel, portfolioButton, logout);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(12, 20, 12, 20));
        bar.setStyle("-fx-border-color: -color-border-default; -fx-border-width: 0 0 1 0;");
        return bar;
    }

    private void showPortfolio() {
        portfolioPanel.refresh();
        setCenter(portfolioPanel);
    }

    private void openStock(Stock stock) {
        stockTable.select(stock);
        detailPanel.show(stock);
        setCenter(detailPanel);
    }

    private void onTrade(){
        refreshSummary();
        try{
            store.save(user);
        } catch (IOException e){
            Alert alert = new Alert(Alert.AlertType.ERROR, e.getMessage());
            alert.setHeaderText("Couldn't save your profile");
            alert.show();
        }
    }

    private void onTick() {
        market.tick();
        user.recordPortfolioValue(market);
        stockTable.refresh();
        if (getCenter() == portfolioPanel) {   // only redraw the panel you can see
            portfolioPanel.refresh();
        } else {
            detailPanel.refresh();
        }
        refreshSummary();
    }

    private void refreshSummary() {
        cashLabel.setText("Cash " + Format.money(user.getCash()));
        portfolioButton.setText("Portfolio " + Format.money(user.portfolioValue(market)) + "  ›");
    }
}