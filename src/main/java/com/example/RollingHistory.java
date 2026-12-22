package com.example;

import java.util.ArrayList;
import java.util.List;

/**
 * The most recent N values, oldest first. A ring buffer: once full, each new value
 * overwrites the oldest. Adding is O(1) and stores plain doubles, unlike
 * ArrayList.remove(0), which shifts every element and boxes each value as a Double.
 */
public class RollingHistory {
    private final double[] values;
    private int start = 0;   // index of the oldest value
    private int size = 0;

    public RollingHistory(int capacity) {
        values = new double[capacity];
    }

    public void add(double value) {
        if (size < values.length) {
            values[(start + size) % values.length] = value;
            size++;
        } else {
            values[start] = value;                  // overwrite the oldest
            start = (start + 1) % values.length;    // the next one along is now the oldest
        }
    }

    public void clear() {
        start = 0;
        size = 0;
    }

    public int size() {
        return size;
    }

    /** A copy of the values, oldest first. */
    public List<Double> toList() {
        List<Double> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            list.add(values[(start + i) % values.length]);
        }
        return list;
    }
}