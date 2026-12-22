package com.example;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class RollingHistoryTest {

    @Test
    void keepsValuesInOrderUntilFull() {
        RollingHistory history = new RollingHistory(3);
        history.add(1);
        history.add(2);
        assertEquals(List.of(1.0, 2.0), history.toList());
    }

    @Test
    void dropsTheOldestOnceFull() {
        RollingHistory history = new RollingHistory(3);
        for (int i = 1; i <= 5; i++) {
            history.add(i);
        }
        assertEquals(List.of(3.0, 4.0, 5.0), history.toList());
        assertEquals(3, history.size());
    }

    @Test
    void clearEmptiesItAndItCanBeReused() {
        RollingHistory history = new RollingHistory(3);
        history.add(1);
        history.add(2);
        history.clear();
        history.add(9);
        assertEquals(List.of(9.0), history.toList());
    }
}