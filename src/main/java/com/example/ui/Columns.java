package com.example.ui;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import java.util.function.Function;

/** Shortcuts for building table columns from a getter. */
final class Columns {
    private Columns() {}

    static <T> TableColumn<T, String> text(String title, Function<T, String> getter) {
        TableColumn<T, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(getter.apply(cell.getValue())));
        return column;
    }

    static <T> TableColumn<T, Integer> integer(String title, Function<T, Integer> getter) {
        TableColumn<T, Integer> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(getter.apply(cell.getValue())));
        column.setStyle("-fx-alignment: CENTER-RIGHT;");
        return column;
    }

    static <T> TableColumn<T, Double> money(String title, Function<T, Double> getter) {
        TableColumn<T, Double> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(getter.apply(cell.getValue())));
        column.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(Double value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty || value == null ? null : Format.money(value));
                setStyle("-fx-alignment: CENTER-RIGHT;");
            }
        });
        return column;
    }
}