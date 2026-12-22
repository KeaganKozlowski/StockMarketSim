package com.example.ui;

import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import java.util.ArrayList;
import java.util.List;

/** A line chart of values over simulated days, reused for stocks and the portfolio. */
class PriceChart extends LineChart<Number, Number> {
    private static final int MAX_POINTS = 500;
    private final XYChart.Series<Number, Number> series = new XYChart.Series<>();
    private long nextX = 0;

    PriceChart(String xAxisLabel) {
        super(new NumberAxis(), new NumberAxis());
        getXAxis().setLabel(xAxisLabel);
        ((NumberAxis) getXAxis()).setForceZeroInRange(false);   // x keeps counting up as old points drop off
        ((NumberAxis) getYAxis()).setForceZeroInRange(false);   // zoom to the value range
        setAnimated(false);
        setCreateSymbols(false);
        setLegendVisible(false);
        getData().add(series);
    }

    /** Replace everything. Use when switching stock or opening a panel. */
    void setValues(List<Double> values) {
        nextX = 0;
        List<XYChart.Data<Number, Number>> points = new ArrayList<>(values.size());
        for (double value : values) {
            points.add(new XYChart.Data<>(nextX++, value));
        }
        series.getData().setAll(points);
    }

    /** Add one point. Use every tick: far cheaper than rebuilding 500 points. */
    void addValue(double value) {
        series.getData().add(new XYChart.Data<>(nextX++, value));
        if (series.getData().size() > MAX_POINTS) {
            series.getData().remove(0);
        }
    }

    void clear() {
        nextX = 0;
        series.getData().clear();
    }
}