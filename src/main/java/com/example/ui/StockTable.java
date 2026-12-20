package com.example.ui;

import atlantafx.base.theme.Styles;
import atlantafx.base.theme.Tweaks;
import com.example.Stock;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

public class StockTable extends VBox {
    private final TableView<Stock> table = new TableView<>();

    public StockTable(List<Stock> stocks) {
        super(8);
        setPadding(new Insets(12));
        setPrefWidth(440);
        setStyle("-fx-border-color: -color-border-default; -fx-border-width: 0 1 0 0;");

        // FilteredList handles search, SortedList handles clicking column headers
        FilteredList<Stock> filtered = new FilteredList<>(FXCollections.observableArrayList(stocks));
        SortedList<Stock> sorted = new SortedList<>(filtered);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);

        TextField search = new TextField();
        search.setPromptText("Search symbol or company");
        search.textProperty().addListener((obs, oldText, text) -> {
            String query = text.trim().toLowerCase(Locale.ROOT);
            filtered.setPredicate(stock -> query.isEmpty()
                    || stock.getSymbol().toLowerCase(Locale.ROOT).startsWith(query)
                    || stock.getName().toLowerCase(Locale.ROOT).contains(query));
        });

        table.getColumns().add(textColumn("Symbol", Stock::getSymbol, 70));
        table.getColumns().add(textColumn("Company", Stock::getName, 170));
        table.getColumns().add(priceColumn());
        table.getColumns().add(changeColumn());

        table.getStyleClass().addAll(Styles.STRIPED, Styles.DENSE, Tweaks.EDGE_TO_EDGE);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No stocks match your search"));
        VBox.setVgrow(table, Priority.ALWAYS);

        getChildren().addAll(search, table);
        table.getSelectionModel().selectFirst();
    }

    public ReadOnlyObjectProperty<Stock> selectedStockProperty() {
        return table.getSelectionModel().selectedItemProperty();
    }

    /** Redraw prices after a tick. Only the ~30 visible rows are redrawn, not all 5,484. */
    public void refresh() {
        table.refresh();
    }

    private static TableColumn<Stock, String> textColumn(String title,
                                                         Function<Stock, String> getter,
                                                         double width) {
        TableColumn<Stock, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(getter.apply(cell.getValue())));
        column.setPrefWidth(width);
        return column;
    }

    private static TableColumn<Stock, Double> priceColumn() {
        TableColumn<Stock, Double> column = new TableColumn<>("Price");
        column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getPrice()));
        column.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(Double price, boolean empty) {
                super.updateItem(price, empty);
                setText(empty || price == null ? null : Format.money(price));
                setStyle("-fx-alignment: CENTER-RIGHT;");
            }
        });
        return column;
    }

    private static TableColumn<Stock, Double> changeColumn() {
        TableColumn<Stock, Double> column = new TableColumn<>("Change");
        column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getChangePercent()));
        column.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(Double change, boolean empty) {
                super.updateItem(change, empty);
                if (empty || change == null) {
                    setText(null);
                    setStyle("");
                } else {
                    String colour = change >= 0 ? "-color-success-fg" : "-color-danger-fg";
                    setText(Format.percent(change));
                    setStyle("-fx-alignment: CENTER-RIGHT; -fx-text-fill: " + colour + ";");
                }
            }
        });
        return column;
    }

    public void select(Stock stock){
        table.getSelectionModel().select(stock);
        table.scrollTo(stock);
    }
}