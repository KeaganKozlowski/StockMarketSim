package com.example.ui;

import atlantafx.base.theme.Styles;
import com.example.Stock;
import com.example.Broker;
import com.example.exchange.OrderResult;
import com.example.exchange.Prices;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public class StockDetailPanel extends VBox {
    private final Broker broker;
    private final Runnable onTrade;
    private Stock stock;

    private final Label symbolLabel = new Label();
    private final Label nameLabel = new Label();
    private final Label priceLabel = new Label();
    private final Label changeLabel = new Label();
    private final PriceChart chart = new PriceChart("Simulated days");
    private final TextField quantityField = new TextField("1");
    private final Label costLabel = new Label();
    private final Label ownedLabel = new Label();
    private final Label statusLabel = new Label();
    private final HBox tradeBar;

    public StockDetailPanel(Broker broker, Runnable onTrade) {
        super(16);
        this.broker = broker;
        this.onTrade = onTrade;
        setPadding(new Insets(20));

        symbolLabel.getStyleClass().add(Styles.TITLE_2);
        nameLabel.getStyleClass().add(Styles.TEXT_MUTED);
        priceLabel.getStyleClass().add(Styles.TITLE_3);

        VBox titleBox = new VBox(2, symbolLabel, nameLabel);
        VBox priceBox = new VBox(2, priceLabel, changeLabel);
        priceBox.setAlignment(Pos.CENTER_RIGHT);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(titleBox, spacer, priceBox);

        VBox.setVgrow(chart, Priority.ALWAYS);   // chart takes all spare height

        tradeBar = buildTradeBar();
        statusLabel.setWrapText(true);

        getChildren().addAll(header, chart, tradeBar, statusLabel);
        show(null);
    }

    private HBox buildTradeBar() {
        quantityField.setPrefColumnCount(6);
        // Digits only, max 7, so the value always fits in an int and can't be negative
        quantityField.setTextFormatter(new TextFormatter<String>(change ->
                change.getControlNewText().matches("\\d{0,7}") ? change : null));
        quantityField.textProperty().addListener((obs, oldText, text) -> refresh());

        Button buy = new Button("Buy");
        buy.getStyleClass().add(Styles.SUCCESS);
        buy.setOnAction(e -> trade(true));

        Button sell = new Button("Sell");
        sell.getStyleClass().add(Styles.DANGER);
        sell.setOnAction(e -> trade(false));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        ownedLabel.getStyleClass().add(Styles.TEXT_MUTED);

        HBox bar = new HBox(12, new Label("Quantity"), quantityField, costLabel, buy, sell, spacer, ownedLabel);
        bar.setAlignment(Pos.CENTER_LEFT);
        return bar;
    }

    /** Switch the panel to a different stock (or null for nothing selected). */
    public void show(Stock stock) {
        this.stock = stock;
        statusLabel.setText("");
        tradeBar.setDisable(stock == null);
        if (stock == null){
            chart.clear();
        } else {
            chart.setValues(stock.getPriceHistory());
        }
        refresh();
    }

    public void onTick(){
        if (stock != null){
            chart.addValue(stock.getPrice());
        }
        refresh();
    }

    /** Redraw everything for the current stock. Called on selection, every tick and after trades. */
    public void refresh() {
        if (stock == null) {
            symbolLabel.setText("Select a stock");
            nameLabel.setText("");
            priceLabel.setText("");
            changeLabel.setText("");
            costLabel.setText("");
            ownedLabel.setText("");
            chart.clear();
            return;
        }

        symbolLabel.setText(stock.getSymbol());
        nameLabel.setText(stock.getIndustry().isBlank()
                ? stock.getName()
                : stock.getName() + " · " + stock.getIndustry());
        priceLabel.setText(Format.money(stock.getPrice()));

        double change = stock.getChangePercent();
        changeLabel.setText(Format.percent(change));
        changeLabel.setStyle("-fx-text-fill: " + (change >= 0 ? "-color-success-fg" : "-color-danger-fg") + ";");

        costLabel.setText("≈ " + Format.money(stock.getPrice() * quantity()));
        int owned = broker.getUser().getShares(stock.getSymbol());
        int reserved = broker.reservedShares(stock.getSymbol());
        ownedLabel.setText(owned == 0 ? "You don't own any"
                : reserved == 0 ? String.format("You own %d (%s)", owned, Format.money(owned * stock.getPrice()))
                : String.format("You own %d (%d in open orders)", owned, reserved));
    }

    private void trade(boolean buying) {
        int quantity = quantity();
        try {
            OrderResult result = buying
                    ? broker.buyMarket(stock, quantity)
                    : broker.sellMarket(stock, quantity);
            statusLabel.setText(describe(result, buying));
            statusLabel.setStyle(result.cancelledQuantity() == 0
                    ? "-fx-text-fill: -color-success-fg;"
                    : "-fx-text-fill: -color-warning-fg;");
            onTrade.run();
            refresh();
        } catch (IllegalArgumentException | IllegalStateException e) {
            // The messages come straight from the Broker's checks, e.g. "Not enough buying power: ..."
            statusLabel.setText(e.getMessage());
            statusLabel.setStyle("-fx-text-fill: -color-danger-fg;");
        }
    }

    /** What actually happened: the average fill price, plus any part that couldn't fill. */
    private String describe(OrderResult result, boolean buying) {
        double average = result.averagePrice() / Prices.SCALE;
        String text = String.format("%s %d %s at an average of %s (%s)",
                buying ? "Bought" : "Sold", result.filledQuantity(), stock.getSymbol(),
                Format.money(average), Format.money(average * result.filledQuantity()));
        if (result.cancelledQuantity() > 0) {
            text += result.order().wasSelfTradePrevented()
                    ? String.format(". %d cancelled: the rest would have traded with your own open order", result.cancelledQuantity())
                    : String.format(". %d cancelled: not enough %s in the book", result.cancelledQuantity(), buying ? "sellers" : "buyers");
        }
        return text;
    }

    private int quantity() {
        String text = quantityField.getText();
        return text.isEmpty() ? 0 : Integer.parseInt(text);
    }
}