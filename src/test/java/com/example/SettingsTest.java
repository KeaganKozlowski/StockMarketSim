package com.example;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SettingsTest {

    @Test
    void missingValuesFallBackToDefaults() {
        Settings settings = new Settings(null, 0, 0, false, null);
        assertEquals(Settings.defaults(), settings);
    }

    @Test
    void tooSmallWindowFallsBackToDefaultSizeButKeepsOtherValues() {
        Settings settings = new Settings(Settings.Theme.LIGHT, 300, 200, false, Settings.Speed.X5);

        assertEquals(Settings.DEFAULT_WIDTH, settings.windowWidth());
        assertEquals(Settings.DEFAULT_HEIGHT, settings.windowHeight());
        assertEquals(Settings.Theme.LIGHT, settings.theme());
        assertEquals(Settings.Speed.X5, settings.speed());
    }

    @Test
    void withMethodsChangeOneValueAndLeaveTheOriginalAlone() {
        Settings original = Settings.defaults();
        Settings light = original.withTheme(Settings.Theme.LIGHT);

        assertEquals(Settings.Theme.LIGHT, light.theme());
        assertEquals(Settings.Theme.DARK, original.theme());   // records are immutable
        assertEquals(original.speed(), light.speed());
    }
}