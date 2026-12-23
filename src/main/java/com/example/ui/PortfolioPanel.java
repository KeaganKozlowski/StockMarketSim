package com.example.ui;

import atlantafx.base.theme.Styles;
import com.example.Broker;
import com.example.Market;
import com.example.Stock;
import com.example.Transaction;
import com.example.User;
import com.example.exchange.Prices;
import com.example.exchange.Side;
import com.example.exchange.TimeInForce;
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

    private final Broker broker;
    private final User user;
    private final Market market;
    private final Label valueLabel = new Label();
    private final Label changeLabel = new Label();
    private final Label cashLabel = new Label();
    private final PriceChart chart = new PriceChart("Simulated days");
    private final TableView<String> holdingsTable = new TableView<>();        // one row per ticker
    private final TableView<Broker.OpenOrder> openOrdersTable = new TableView<>();
    private final TableView<Transaction> historyTable = new TableView<>();
    private final Tab openOrdersTab = new Tab("Open orders", openOrdersTable);

    public PortfolioPanel(Broker broker, Market market, Consumer<Stock> onOpenStock,
                          Runnable onBack, Runnable onOrdersChanged) {
        super(16);
        this.broker = broker;
        this.user = broker.getUser();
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
        buildOpenOrdersTable(onOrdersChanged);
        buildHistoryTable();

        TabPane tabs = new TabPane(new Tab("Holdings", holdingsTable), openOrdersTab, new Tab("History", historyTable));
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

    private void buildOpenOrdersTable(Runnable onOrdersChanged) {
        openOrdersTable.getColumns().add(Columns.text("Symbol", Broker.OpenOrder::symbol));
        openOrdersTable.getColumns().add(Columns.text("Side",
                open -> open.order().side() == Side.BUY ? "Buy" : "Sell"));
        openOrdersTable.getColumns().add(Columns.money("Limit",
                open -> Prices.toDollars(open.order().price())));
        openOrdersTable.getColumns().add(Columns.text("Filled",
                open -> open.order().filled() + " of " + open.order().quantity()));
        openOrdersTable.getColumns().add(Columns.text("Good for",
                open -> open.order().timeInForce() == TimeInForce.GTC ? "Until cancelled" : "Today only"));

        // A Cancel button on every row
        TableColumn<Broker.OpenOrder, Void> cancelColumn = new TableColumn<>();
        cancelColumn.setCellFactory(column -> new TableCell<>() {
            private final Button cancel = new Button("Cancel");

            {
                cancel.getStyleClass().addAll(Styles.SMALL, Styles.FLAT, Styles.DANGER);
                cancel.setOnAction(e -> {
                    Broker.OpenOrder open = getTableRow().getItem();
                    if (open != null) {
                        broker.cancel(open.order().id());
                        onOrdersChanged.run();          // free cash, active stocks and saving all update
                        PortfolioPanel.this.refresh();
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : cancel);
            }
        });
        openOrdersTable.getColumns().add(cancelColumn);

        openOrdersTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        openOrdersTable.setPlaceholder(new Label("No open orders. Limit orders that don't fill straight away wait here."));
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
        double reserved = broker.reservedCash();
        cashLabel.setText(reserved > 0
                ? "Cash " + Format.money(user.getCash()) + " · " + Format.money(broker.availableCash()) + " free"
                : "Cash " + Format.money(user.getCash()));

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

        // Same for open orders: new rows only when an order is placed, fills completely, expires or is cancelled
        List<Broker.OpenOrder> open = broker.getOpenOrders();
        if (!openOrdersTable.getItems().equals(open)) {
            openOrdersTable.getItems().setAll(open);
        }
        openOrdersTable.refresh();   // partial fills change the "Filled" column
        openOrdersTab.setText(open.isEmpty() ? "Open orders" : "Open orders (" + open.size() + ")");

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