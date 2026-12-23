package com.example.ui;

import atlantafx.base.theme.Styles;
import com.example.Broker;
import com.example.Market;
import com.example.Stock;
import com.example.TradePrint;
import com.example.exchange.OrderBook;
import com.example.exchange.Prices;
import com.example.exchange.Side;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import java.util.List;
import java.util.OptionalLong;

/** Tabs beside the chart: the live order book (Level 2), recent trades (time and sales), and key stats. */
public class StockInfoPanel extends TabPane {
    private static final int LEVELS = 5;           // price levels shown on each side of the book
    private static final int YEAR_IN_DAYS = 252;   // trading days in a year

    private final Market market;
    private final Broker broker;
    private Stock stock;

    private final GridPane ladder = new GridPane();
    private final TableView<TradePrint> tape = new TableView<>();
    private final GridPane stats = new GridPane();
    private int statRows = 0;
    private final Label bidValue = new Label();
    private final Label askValue = new Label();
    private final Label spreadValue = new Label();
    private final Label volumeValue = new Label();
    private final Label rangeValue = new Label();
    private final Label marketCapValue = new Label();
    private final Label peValue = new Label();

    public StockInfoPanel(Market market, Broker broker) {
        this.market = market;
        this.broker = broker;
        setTabClosingPolicy(TabClosingPolicy.UNAVAILABLE);
        setPrefWidth(340);
        setMinWidth(300);

        buildLadder();
        buildTape();
        buildStats();
        getTabs().addAll(
                new Tab("Order book", padded(ladder)),
                new Tab("Trades", tape),
                new Tab("Stats", padded(stats)));
        // Only the visible tab is redrawn each tick, so redraw straight away when you switch tabs
        getSelectionModel().selectedIndexProperty().addListener((obs, oldIndex, newIndex) -> refresh());
    }

    public void show(Stock stock) {
        this.stock = stock;
        refresh();
    }

    /** Redraw the visible tab. Called every tick and whenever the stock or your orders change. */
    public void refresh() {
        if (stock == null) {
            ladder.getChildren().clear();
            tape.getItems().clear();
            return;
        }
        switch (getSelectionModel().getSelectedIndex()) {
            case 0 -> refreshLadder();
            case 1 -> tape.getItems().setAll(market.recentTrades(stock.getSymbol()));
            default -> refreshStats();
        }
    }

    // ---- Order book (Level 2) ----

    private void buildLadder() {
        ladder.setHgap(16);
        ladder.setVgap(4);
        for (int column = 0; column < 3; column++) {
            ColumnConstraints constraints = new ColumnConstraints();
            constraints.setHalignment(HPos.RIGHT);
            constraints.setMinWidth(70);
            ladder.getColumnConstraints().add(constraints);
        }
    }

    /** Asks above (highest at the top), the spread in the middle, bids below (highest first). */
    private void refreshLadder() {
        ladder.getChildren().clear();
        ladder.addRow(0, muted("Price"), muted("Shares"), muted("Yours"));

        OrderBook book = market.orderBook(stock.getSymbol());
        List<OrderBook.Level> asks = book.depth(Side.SELL, LEVELS);
        List<OrderBook.Level> bids = book.depth(Side.BUY, LEVELS);
        int row = 1;

        if (asks.isEmpty()) {
            ladder.add(centred(muted("No sellers")), 0, row++, 3, 1);
        }
        for (int i = asks.size() - 1; i >= 0; i--) {   // reversed, so the best ask sits just above the spread
            addLevel(asks.get(i), Side.SELL, row++);
        }

        Label spread = centred(muted("Spread " + spreadText(book)));
        spread.setPadding(new Insets(4, 0, 4, 0));
        ladder.add(spread, 0, row++, 3, 1);

        for (OrderBook.Level level : bids) {
            addLevel(level, Side.BUY, row++);
        }
        if (bids.isEmpty()) {
            ladder.add(centred(muted("No buyers")), 0, row, 3, 1);
        }
    }

    private void addLevel(OrderBook.Level level, Side side, int row) {
        Label price = new Label(Format.price(Prices.toDollars(level.price())));
        price.setStyle("-fx-text-fill: " + (side == Side.SELL ? "-color-danger-fg" : "-color-success-fg") + ";");
        Label shares = new Label(String.format("%,d", level.quantity()));
        int yours = broker.yourQuantityAt(stock.getSymbol(), side, level.price());
        Label mine = new Label(yours > 0 ? String.format("%,d", yours) : "");
        mine.getStyleClass().add(Styles.TEXT_BOLD);
        ladder.addRow(row, price, shares, mine);
    }

    // ---- Trades (time and sales) ----

    private void buildTape() {
        tape.getColumns().add(Columns.text("Day", print -> String.format("%,d", print.day())));
        tape.getColumns().add(Columns.text("Price", print -> Format.price(print.price())));
        tape.getColumns().add(Columns.integer("Shares", TradePrint::quantity));

        // Who crossed the spread: a buyer paying the ask (green) or a seller hitting the bid (red)
        TableColumn<TradePrint, Side> taker = new TableColumn<>("Taker");
        taker.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().aggressor()));
        taker.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(Side aggressor, boolean empty) {
                super.updateItem(aggressor, empty);
                if (empty || aggressor == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(aggressor == Side.BUY ? "Buyer" : "Seller");
                    setStyle("-fx-text-fill: " + (aggressor == Side.BUY ? "-color-success-fg" : "-color-danger-fg") + ";");
                }
            }
        });
        tape.getColumns().add(taker);

        tape.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tape.setPlaceholder(new Label("No trades yet"));
    }

    // ---- Stats ----

    private void buildStats() {
        stats.setHgap(24);
        stats.setVgap(10);
        addStat("Bid", bidValue);
        addStat("Ask", askValue);
        addStat("Spread", spreadValue);
        addStat("Volume (last day)", volumeValue);
        addStat("52-week range", rangeValue);
        addStat("Market cap", marketCapValue);
        addStat("P/E ratio", peValue);

        Label note = muted("The 52-week range uses the last 252 simulated days. "
                + "Market cap and P/E use the snapshot's share count and earnings, at today's price.");
        note.setWrapText(true);
        note.setMaxWidth(280);
        stats.add(note, 0, statRows, 2, 1);
    }

    private void addStat(String name, Label value) {
        stats.addRow(statRows++, muted(name), value);
    }

    private void refreshStats() {
        OrderBook book = market.orderBook(stock.getSymbol());
        bidValue.setText(priceOrDash(book.bestBid()));
        askValue.setText(priceOrDash(book.bestAsk()));
        spreadValue.setText(spreadText(book));
        volumeValue.setText(Format.compactNumber(stock.getLastDayVolume()) + " shares");

        Stock.PriceRange range = stock.rangeOverLast(YEAR_IN_DAYS);
        rangeValue.setText(Format.price(range.low()) + " – " + Format.price(range.high()));

        marketCapValue.setText(stock.getMarketCap() > 0 ? Format.compactMoney(stock.getMarketCap()) : "—");
        double pe = stock.getPeRatio();
        peValue.setText(Double.isNaN(pe) ? "—" : String.format("%.1f", pe));   // no earnings, no P/E
    }

    // ---- Helpers ----

    /** "$0.30 (0.20%)": the gap between best bid and best ask, and that gap as a share of the price. */
    private static String spreadText(OrderBook book) {
        OptionalLong bid = book.bestBid();
        OptionalLong ask = book.bestAsk();
        if (bid.isEmpty() || ask.isEmpty()) {
            return "—";
        }
        double spread = Prices.toDollars(ask.getAsLong() - bid.getAsLong());
        double mid = Prices.toDollars(ask.getAsLong() + bid.getAsLong()) / 2;
        String amount = ask.getAsLong() >= Prices.SCALE ? Format.money(spread) : Format.price(spread);
        return String.format("%s (%.2f%%)", amount, spread / mid * 100);
    }

    private static String priceOrDash(OptionalLong price) {
        return price.isPresent() ? Format.price(Prices.toDollars(price.getAsLong())) : "—";
    }

    private static Label muted(String text) {
        Label label = new Label(text);
        label.getStyleClass().add(Styles.TEXT_MUTED);
        return label;
    }

    private static Label centred(Label label) {
        GridPane.setHalignment(label, HPos.CENTER);
        return label;
    }

    private static VBox padded(Node content) {
        VBox box = new VBox(content);
        box.setPadding(new Insets(12));
        return box;
    }
}