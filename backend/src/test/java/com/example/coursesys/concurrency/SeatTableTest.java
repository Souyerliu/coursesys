package com.example.coursesys.concurrency;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeatTableTest {

    @Test
    void tryAcquireStopsAtZeroAndReleaseRestoresSeats() {
        SeatTable table = new SeatTable();
        table.replaceAll(Map.of(1L, 2, 2L, 0));

        assertTrue(table.isInitialized());
        assertEquals(1, table.tryAcquire(1L));
        assertEquals(0, table.tryAcquire(1L));
        assertEquals(-1, table.tryAcquire(1L));
        assertEquals(-1, table.tryAcquire(2L));
        assertEquals(-1, table.tryAcquire(999L));

        assertEquals(1, table.release(1L, 1));
        assertEquals(1, table.available(1L));
        assertEquals(0, table.tryAcquire(1L));
    }

    @Test
    void clearResetsInitializedFlag() {
        SeatTable table = new SeatTable();
        table.replaceAll(Map.of(1L, 1));
        table.clear();

        assertFalse(table.isInitialized());
        assertEquals(0, table.available(1L));
        assertEquals(-1, table.tryAcquire(1L));
    }
}
