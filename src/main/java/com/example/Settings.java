package com.example;

/** App-wide preferences. Immutable: use the with… methods to get a changed copy. */
public record Settings(Theme theme, double windowWidth, double windowHeight,
                       boolean maximised, Speed speed) {

    public static final double DEFAULT_WIDTH = 1280;
    public static final double DEFAULT_HEIGHT = 800;
    private static final double MIN_WIDTH = 800;
    private static final double MIN_HEIGHT = 600;

    public enum Theme {
        DARK("Dark"), LIGHT("Light");

        private final String label;

        Theme(String label) {
            this.label = label;
        }

        @Override
        public String toString() {   // what the dropdown shows
            return label;
        }
    }

    public enum Speed {
        X1(1), X2(2), X5(5), X10(10);

        private final int daysPerSecond;

        Speed(int daysPerSecond) {
            this.daysPerSecond = daysPerSecond;
        }

        public int daysPerSecond() {
            return daysPerSecond;
        }

        @Override
        public String toString() {
            return daysPerSecond + "×  (" + daysPerSecond + (daysPerSecond == 1 ? " day" : " days") + " per second)";
        }
    }

    /**
     * Runs every time a Settings is created, including when Jackson loads one from disk,
     * so missing or invalid values always fall back to sensible defaults.
     */
    public Settings {
        if (theme == null) {
            theme = Theme.DARK;
        }
        if (speed == null) {
            speed = Speed.X1;
        }
        if (windowWidth < MIN_WIDTH || windowHeight < MIN_HEIGHT) {
            windowWidth = DEFAULT_WIDTH;
            windowHeight = DEFAULT_HEIGHT;
        }
    }

    public static Settings defaults() {
        return new Settings(Theme.DARK, DEFAULT_WIDTH, DEFAULT_HEIGHT, false, Speed.X1);
    }

    public Settings withTheme(Theme theme) {
        return new Settings(theme, windowWidth, windowHeight, maximised, speed);
    }

    public Settings withSpeed(Speed speed) {
        return new Settings(theme, windowWidth, windowHeight, maximised, speed);
    }

    public Settings withWindow(double width, double height, boolean maximised) {
        return new Settings(theme, width, height, maximised, speed);
    }
}