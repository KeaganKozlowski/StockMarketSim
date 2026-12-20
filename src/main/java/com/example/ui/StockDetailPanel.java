package com.example.ui;

import atlantafx.base.theme.Styles;
import com.example.Stock;
import com.example.User;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.ArrayList;
import java.util.List;

public class StockDetailPanel extends VBox {
    private final User user;
    private final Runnable onTrade;
    private Stock stock;

    private final Label symbolLabel = new Label();
    private final Label nameLabel = new Label();
    private final Label priceLabel = new Label();
    private final Label changeLabel = new Label();
    private final XYChart.Series<Number, Number> series = new XYChart.Series<>();
    private final TextField quantityField = new TextField("1");
    private final Label costLabel = new Label();
    private final Label ownedLabel = new Label();
    private final Label statusLabel = new Label();
    private final HBox tradeBar;

    public StockDetailPanel(User user, Runnable onTrade) {
        super(16);
        this.user = user;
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

        LineChart<Number, Number> chart = buildChart();
        VBox.setVgrow(chart, Priority.ALWAYS);   // chart takes all spare height

        tradeBar = buildTradeBar();
        statusLabel.setWrapText(true);

        getChildren().addAll(header, chart, tradeBar, statusLabel);
        show(null);
    }

    private LineChart<Number, Number> buildChart() {
        NumberAxis days = new NumberAxis();
        days.setLabel("Simulated days");
        NumberAxis price = new NumberAxis();
        price.setForceZeroInRange(false);   // zoom to the price range instead of starting at $0

        LineChart<Number, Number> chart = new LineChart<>(days, price);
        chart.setAnimated(false);           // animating every second looks jittery and costs CPU
        chart.setCreateSymbols(false);      // a dot on each of 500 points is just clutter
        chart.setLegendVisible(false);
        chart.getData().add(series);
        return chart;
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
            series.getData().clear();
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
        int owned = user.getShares(stock.getSymbol());
        ownedLabel.setText(owned == 0
                ? "You don't own any"
                : String.format("You own %d (%s)", owned, Format.money(owned * stock.getPrice())));

        List<Double> history = stock.getPriceHistory();
        List<XYChart.Data<Number, Number>> points = new ArrayList<>(history.size());
        for (int i = 0; i < history.size(); i++) {
            points.add(new XYChart.Data<>(i, history.get(i)));
        }
        series.getData().setAll(points);   // one update instead of 500 separate adds
    }

    private void trade(boolean buying) {
        int quantity = quantity();
        double price = stock.getPrice();
        try {
            if (buying) {
                user.buy(stock, quantity);
            } else {
                user.sell(stock, quantity);
            }
            statusLabel.setText(String.format("%s %d %s at %s (%s)",
                    buying ? "Bought" : "Sold", quantity, stock.getSymbol(),
                    Format.money(price), Format.money(price * quantity)));
            statusLabel.setStyle("-fx-text-fill: -color-success-fg;");
            onTrade.run();
            refresh();
        } catch (IllegalArgumentException | IllegalStateException e) {
            // The messages come straight from User's checks, e.g. "Not enough cash: need ..."
            statusLabel.setText(e.getMessage());
            statusLabel.setStyle("-fx-text-fill: -color-danger-fg;");
        }
    }

    private int quantity() {
        String text = quantityField.getText();
        return text.isEmpty() ? 0 : Integer.parseInt(text);
    }
}