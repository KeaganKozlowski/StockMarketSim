package com.example.ui;

import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import java.util.ArrayList;
import java.util.List;

/** A plain line chart of values over simulated days, reused for stocks and the portfolio. */
class PriceChart extends LineChart<Number, Number> {
    private final XYChart.Series<Number, Number> series = new XYChart.Series<>();

    PriceChart(String xAxisLabel) {
        super(new NumberAxis(), new NumberAxis());
        getXAxis().setLabel(xAxisLabel);
        ((NumberAxis) getYAxis()).setForceZeroInRange(false);   // zoom to the value range
        setAnimated(false);
        setCreateSymbols(false);
        setLegendVisible(false);
        getData().add(series);
    }

    void setValues(List<Double> values) {
        List<XYChart.Data<Number, Number>> points = new ArrayList<>(values.size());
        for (int i = 0; i < values.size(); i++) {
            points.add(new XYChart.Data<>(i, values.get(i)));
        }
        series.getData().setAll(points);
    }

    void clear() {
        series.getData().clear();
    }
}