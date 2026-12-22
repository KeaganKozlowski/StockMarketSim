package com.example.ui;

import atlantafx.base.theme.Styles;
import com.example.Market;
import com.example.Stock;
import com.example.Transaction;
import com.example.User;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

public class PortfolioPanel extends VBox {
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault());

    private final User user;
    private final Market market;
    private final Label valueLabel = new Label();
    private final Label changeLabel = new Label();
    private final Label cashLabel = new Label();
    private final PriceChart chart = new PriceChart("Simulated days");
    private final TableView<String> holdingsTable = new TableView<>();        // one row per ticker
    private final TableView<Transaction> historyTable = new TableView<>();

    public PortfolioPanel(User user, Market market, Consumer<Stock> onOpenStock, Runnable onBack) {
        super(16);
        this.user = user;
        this.market = market;
        setPadding(new Insets(20));

        Label title = new Label("Portfolio");
        title.getStyleClass().add(Styles.TITLE_2);
        cashLabel.getStyleClass().add(Styles.TEXT_MUTED);
        valueLabel.getStyleClass().add(Styles.TITLE_3);

        VBox titleBox = new VBox(2, title, cashLabel);
        VBox valueBox = new VBox(2, valueLabel, changeLabel);
        valueBox.setAlignment(Pos.CENTER_RIGHT);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button backButton = new Button("← Back to trading");
        backButton.getStyleClass().add(Styles.BUTTON_OUTLINED);
        backButton.setCancelButton(true);
        backButton.setOnAction(e -> onBack.run());

        HBox header = new HBox(16, backButton, titleBox, spacer, valueBox);
        header.setAlignment(Pos.CENTER_LEFT);

        buildHoldingsTable(onOpenStock);
        buildHistoryTable();

        TabPane tabs = new TabPane(new Tab("Holdings", holdingsTable), new Tab("History", historyTable));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        chart.setPrefHeight(280);
        VBox.setVgrow(tabs, Priority.ALWAYS);
        getChildren().addAll(header, chart, tabs);
    }

    private void buildHoldingsTable(Consumer<Stock> onOpenStock) {
        holdingsTable.getColumns().add(Columns.text("Symbol", symbol -> symbol));
        holdingsTable.getColumns().add(Columns.text("Company",
                symbol -> market.findStock(symbol).map(Stock::getName).orElse("Unknown")));
        holdingsTable.getColumns().add(Columns.integer("Shares", user::getShares));
        holdingsTable.getColumns().add(Columns.money("Price", this::price));
        holdingsTable.getColumns().add(Columns.money("Value",
                symbol -> price(symbol) * user.getShares(symbol)));

        holdingsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        holdingsTable.setPlaceholder(new Label("You don't own any stocks yet"));

        // Double-click a holding to jump to that stock's trading panel
        holdingsTable.setRowFactory(table -> {
            TableRow<String> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) {
                    market.findStock(row.getItem()).ifPresent(onOpenStock);
                }
            });
            return row;
        });
    }

    private void buildHistoryTable() {
        historyTable.getColumns().add(Columns.text("Time", t -> TIME.format(t.time())));
        historyTable.getColumns().add(Columns.text("Side", t -> t.side().toString()));
        historyTable.getColumns().add(Columns.text("Symbol", Transaction::symbol));
        historyTable.getColumns().add(Columns.integer("Quantity", Transaction::quantity));
        historyTable.getColumns().add(Columns.money("Price", Transaction::price));
        historyTable.getColumns().add(Columns.money("Total", Transaction::total));

        historyTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        historyTable.setPlaceholder(new Label("No trades yet"));
    }

    public void show(){
        chart.setValues(user.getValueHistory());
        refresh();
    }

    public void onTick(){
        chart.addValue(user.portfolioValue(market));
        refresh();
    }

    public void refresh() {
        double value = user.portfolioValue(market);
        valueLabel.setText(Format.money(value));
        cashLabel.setText("Cash " + Format.money(user.getCash()));

        List<Double> history = user.getValueHistory();
        double start = history.isEmpty() ? value : history.get(0);
        double change = start > 0 ? (value / start - 1) * 100 : 0;
        changeLabel.setText(Format.percent(change) + " over this chart");
        changeLabel.setStyle("-fx-text-fill: " + (change >= 0 ? "-color-success-fg" : "-color-danger-fg") + ";");

        // Only replace rows when the set of holdings changes; otherwise just redraw the numbers
        List<String> symbols = user.getHoldings().keySet().stream().sorted().toList();
        if (!holdingsTable.getItems().equals(symbols)) {
            holdingsTable.getItems().setAll(symbols);
        }
        holdingsTable.refresh();

        List<Transaction> trades = user.getTransactions();
        if (historyTable.getItems().size() != trades.size()) {
            List<Transaction> newestFirst = new ArrayList<>(trades);
            Collections.reverse(newestFirst);
            historyTable.getItems().setAll(newestFirst);
        }
    }

    private double price(String symbol) {
        return market.findStock(symbol).map(Stock::getPrice).orElse(0.0);
    }
}