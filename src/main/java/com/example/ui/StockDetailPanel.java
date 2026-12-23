package com.example.ui;

import atlantafx.base.theme.Styles;
import com.example.Broker;
import com.example.Stock;
import com.example.exchange.OrderResult;
import com.example.exchange.Prices;
import com.example.exchange.TimeInForce;
import com.example.Market;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.StringConverter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class StockDetailPanel extends VBox {
    private final Broker broker;
    private final Runnable onTrade;
    private Stock stock;

    // Header and chart
    private final Label symbolLabel = new Label();
    private final Label nameLabel = new Label();
    private final Label priceLabel = new Label();
    private final Label changeLabel = new Label();
    private final PriceChart chart = new PriceChart("Simulated days");

    // Order ticket
    private final ToggleGroup orderType = new ToggleGroup();
    private final ToggleButton marketButton = new ToggleButton("Market");
    private final ToggleButton limitButton = new ToggleButton("Limit");
    private final TextField quantityField = new TextField("1");
    private final Label limitLabel = new Label("Limit $");
    private final TextField limitField = new TextField();
    private final ComboBox<TimeInForce> timeInForceBox =
            new ComboBox<>(FXCollections.observableArrayList(TimeInForce.GTC, TimeInForce.DAY));
    private final Label costLabel = new Label();
    private final Label ownedLabel = new Label();
    private final Label statusLabel = new Label();
    private final VBox ticket;

    private final StockInfoPanel infoPanel;

    public StockDetailPanel(Broker broker, Market market, Runnable onTrade) {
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

        // Chart on the left, order book / trades / stats on the right; together they take all spare height
        infoPanel = new StockInfoPanel(market, broker);
        HBox.setHgrow(chart, Priority.ALWAYS);
        HBox middle = new HBox(16, chart, infoPanel);
        VBox.setVgrow(middle, Priority.ALWAYS);

        ticket = buildTicket();
        statusLabel.setWrapText(true);

        getChildren().addAll(header, middle, ticket, statusLabel);
        show(null);
    }

    private VBox buildTicket() {
        // Market / Limit switch: two toggle buttons styled as one pill
        marketButton.setToggleGroup(orderType);
        limitButton.setToggleGroup(orderType);
        marketButton.getStyleClass().add(Styles.LEFT_PILL);
        limitButton.getStyleClass().add(Styles.RIGHT_PILL);
        marketButton.setSelected(true);
        orderType.selectedToggleProperty().addListener((obs, oldToggle, newToggle) -> {
            if (newToggle == null) {
                oldToggle.setSelected(true);   // clicking the selected one again mustn't leave neither selected
            } else {
                updateTicketMode();
            }
        });

        quantityField.setPrefColumnCount(6);
        // Digits only, max 7, so the value always fits in an int and can't be negative
        quantityField.setTextFormatter(new TextFormatter<String>(change ->
                change.getControlNewText().matches("\\d{0,7}") ? change : null));
        quantityField.textProperty().addListener((obs, oldText, text) -> refresh());

        limitField.setPrefColumnCount(8);
        // Up to 7 digits, then optionally a point and up to 4 decimals (sub-penny prices below $1)
        limitField.setTextFormatter(new TextFormatter<String>(change ->
                change.getControlNewText().matches("\\d{0,7}(\\.\\d{0,4})?") ? change : null));
        limitField.textProperty().addListener((obs, oldText, text) -> refresh());

        timeInForceBox.setValue(TimeInForce.GTC);
        timeInForceBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(TimeInForce timeInForce) {
                return timeInForce == TimeInForce.DAY ? "Today only" : "Until cancelled";
            }

            @Override
            public TimeInForce fromString(String text) {
                return null;   // not editable, so never needed
            }
        });

        // Limit price and time in force only make sense for limit orders.
        // "managed" follows "visible", so hidden fields take up no space.
        for (Node node : List.of(limitLabel, limitField, timeInForceBox)) {
            node.managedProperty().bind(node.visibleProperty());
        }

        Button buy = new Button("Buy");
        buy.getStyleClass().add(Styles.SUCCESS);
        buy.setOnAction(e -> trade(true));

        Button sell = new Button("Sell");
        sell.getStyleClass().add(Styles.DANGER);
        sell.setOnAction(e -> trade(false));

        HBox inputs = new HBox(12, new HBox(marketButton, limitButton),
                new Label("Quantity"), quantityField, limitLabel, limitField, timeInForceBox);
        inputs.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        ownedLabel.getStyleClass().add(Styles.TEXT_MUTED);
        HBox actions = new HBox(12, buy, sell, costLabel, spacer, ownedLabel);
        actions.setAlignment(Pos.CENTER_LEFT);

        updateTicketMode();
        return new VBox(10, inputs, actions);
    }

    private boolean isLimit() {
        return limitButton.isSelected();
    }

    private void updateTicketMode() {
        limitLabel.setVisible(isLimit());
        limitField.setVisible(isLimit());
        timeInForceBox.setVisible(isLimit());
        refresh();
    }

    /** Switch the panel to a different stock (or null for nothing selected). */
    public void show(Stock stock) {
        this.stock = stock;
        statusLabel.setText("");
        ticket.setDisable(stock == null);
        limitField.setText(stock == null ? "" : plainPrice(stock.getPrice()));   // a sensible starting limit
        if (stock == null) {
            chart.clear();
        } else {
            chart.setValues(stock.getPriceHistory());
        }
        infoPanel.show(stock);
        refresh();
    }

    public void onTick() {
        if (stock != null) {
            chart.addValue(stock.getPrice());
        }
        refresh();
    }

    /** Show a message under the ticket, e.g. when a resting order fills during a tick. */
    public void showNotice(String message) {
        showStatus(message, "-color-success-fg");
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
            infoPanel.refresh();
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

        costLabel.setText(estimateText());
        int owned = broker.getUser().getShares(stock.getSymbol());
        int reserved = broker.reservedShares(stock.getSymbol());
        ownedLabel.setText(owned == 0 ? "You don't own any"
                : reserved == 0 ? String.format("You own %d (%s)", owned, Format.money(owned * stock.getPrice()))
                : String.format("You own %d (%d in open orders)", owned, reserved));
    }

    /** "≈ $1,500.00" for a market order, or the exact total at your limit for a limit order. */
    private String estimateText() {
        if (!isLimit()) {
            return "≈ " + Format.money(stock.getPrice() * quantity());
        }
        String text = limitField.getText();
        if (text.isEmpty() || text.equals(".")) {
            return "";
        }
        return Format.money(Double.parseDouble(text) * quantity()) + " at your limit";
    }

    private void trade(boolean buying) {
        int quantity = quantity();
        try {
            OrderResult result;
            if (isLimit()) {
                double limit = limitPrice();
                TimeInForce timeInForce = timeInForceBox.getValue();
                result = buying
                        ? broker.buyLimit(stock, quantity, limit, timeInForce)
                        : broker.sellLimit(stock, quantity, limit, timeInForce);
            } else {
                result = buying
                        ? broker.buyMarket(stock, quantity)
                        : broker.sellMarket(stock, quantity);
            }
            String colour = result.cancelledQuantity() > 0 ? "-color-warning-fg"
                    : result.filledQuantity() == 0 ? "-color-accent-fg"   // placed, waiting in the book
                    : "-color-success-fg";
            showStatus(describe(result, buying), colour);
            onTrade.run();
            refresh();
        } catch (IllegalArgumentException | IllegalStateException e) {
            // The messages come straight from the Broker's checks, e.g. "Not enough buying power: ..."
            showStatus(e.getMessage(), "-color-danger-fg");
        }
    }

    /** What actually happened: what filled and at what average price, what's waiting, and what was cancelled. */
    private String describe(OrderResult result, boolean buying) {
        List<String> parts = new ArrayList<>();
        if (result.filledQuantity() > 0) {
            double average = result.averagePrice() / Prices.SCALE;
            parts.add(String.format("%s %d %s at an average of %s (%s)",
                    buying ? "Bought" : "Sold", result.filledQuantity(), stock.getSymbol(),
                    Format.money(average), Format.money(average * result.filledQuantity())));
        }
        if (result.resting()) {
            parts.add(String.format("%d %s %s waiting in the book at %s (%s)",
                    result.order().remaining(), stock.getSymbol(), buying ? "to buy" : "to sell",
                    Format.money(Prices.toDollars(result.order().price())),
                    result.order().timeInForce() == TimeInForce.GTC ? "until cancelled" : "today only"));
        }
        if (result.cancelledQuantity() > 0) {
            parts.add(result.order().wasSelfTradePrevented()
                    ? String.format("%d cancelled: the rest would have traded with your own open order", result.cancelledQuantity())
                    : String.format("%d cancelled: not enough %s in the book", result.cancelledQuantity(), buying ? "sellers" : "buyers"));
        }
        return String.join(". ", parts);
    }

    private void showStatus(String message, String colour) {
        statusLabel.setText(message);
        statusLabel.setStyle("-fx-text-fill: " + colour + ";");
    }

    private int quantity() {
        String text = quantityField.getText();
        return text.isEmpty() ? 0 : Integer.parseInt(text);
    }

    private double limitPrice() {
        String text = limitField.getText();
        if (text.isEmpty() || text.equals(".")) {
            throw new IllegalArgumentException("Enter a limit price");
        }
        return Double.parseDouble(text);
    }

    /** A price as plain text for the limit field: 2 decimals from $1, 4 below. */
    private static String plainPrice(double price) {
        return String.format(Locale.ROOT, price >= 1 ? "%.2f" : "%.4f", price);
    }
}