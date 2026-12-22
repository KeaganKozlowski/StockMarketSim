package com.example.ui;

import com.example.Settings;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.stage.Window;
import java.util.Arrays;

/** Shows the current settings and returns the edited ones (or nothing if cancelled). */
public class SettingsDialog extends Dialog<Settings> {

    /** Common window sizes offered in the dropdown. */
    enum WindowPreset {
        SMALL(1024, 768), MEDIUM(1280, 800), LARGE(1600, 1000), FULL_HD(1920, 1080);

        final double width;
        final double height;

        WindowPreset(double width, double height) {
            this.width = width;
            this.height = height;
        }

        @Override
        public String toString() {
            return (int) width + " × " + (int) height;
        }
    }

    public SettingsDialog(Window owner, Settings current) {
        initOwner(owner);   // centres the dialog over the app window
        setTitle("Settings");
        setHeaderText("Settings");

        ComboBox<Settings.Theme> theme = new ComboBox<>(FXCollections.observableArrayList(Settings.Theme.values()));
        theme.setValue(current.theme());

        ComboBox<WindowPreset> size = new ComboBox<>(FXCollections.observableArrayList(WindowPreset.values()));
        size.setPromptText("Keep current size");
        Arrays.stream(WindowPreset.values())
                .filter(p -> p.width == current.windowWidth() && p.height == current.windowHeight())
                .findFirst()
                .ifPresent(size::setValue);

        CheckBox maximised = new CheckBox("Maximise window");
        maximised.setSelected(current.maximised());
        size.disableProperty().bind(maximised.selectedProperty());   // size doesn't apply when maximised

        ComboBox<Settings.Speed> speed = new ComboBox<>(FXCollections.observableArrayList(Settings.Speed.values()));
        speed.setValue(current.speed());

        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(12);
        grid.setPadding(new Insets(8, 0, 0, 0));
        grid.addRow(0, new Label("Theme"), theme);
        grid.addRow(1, new Label("Window size"), size);
        grid.add(maximised, 1, 2);
        grid.addRow(3, new Label("Simulation speed"), speed);

        getDialogPane().setContent(grid);
        getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        setResultConverter(button -> {
            if (button != ButtonType.OK) {
                return null;   // cancelled: showAndWait() returns an empty Optional
            }
            WindowPreset preset = size.getValue();
            double width = preset != null ? preset.width : current.windowWidth();
            double height = preset != null ? preset.height : current.windowHeight();
            return new Settings(theme.getValue(), width, height, maximised.isSelected(), speed.getValue());
        });
    }
}