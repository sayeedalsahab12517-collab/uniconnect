package com.uniconnect.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.uniconnect.exception.SlotAlreadyBookedException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class TimeSlotAndSnapshotTest {
    private static final Clock NOW = Clock.fixed(Instant.parse("2026-12-07T04:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate TOMORROW = LocalDate.of(2026, 12, 8);

    @Test
    void timeRangeIsAnImmutableValue() {
        TimeRange a = new TimeRange(LocalTime.of(9, 0), LocalTime.of(10, 0));
        TimeRange b = new TimeRange(LocalTime.of(9, 0), LocalTime.of(10, 0));
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertEquals(60, a.minutes());
    }

    @Test
    void overlappingRangesAreDetectedButTouchingOnesAreNot() {
        TimeRange nine = new TimeRange(LocalTime.of(9, 0), LocalTime.of(10, 0));
        assertTrue(nine.overlaps(new TimeRange(LocalTime.of(9, 30), LocalTime.of(10, 30))));
        assertFalse(nine.overlaps(new TimeRange(LocalTime.of(10, 0), LocalTime.of(11, 0))));
    }

    @Test
    void markBookedTwiceThrowsTheCheckedException() throws SlotAlreadyBookedException {
        TimeSlot slot = new TimeSlot(1L, 7L, TOMORROW, LocalTime.of(10, 0), LocalTime.of(10, 30));
        slot.markBooked();
        assertThrows(SlotAlreadyBookedException.class, slot::markBooked);
        slot.release();
        assertTrue(slot.isBookable());
    }

    @Test
    void pastSlotIsDetectedWithTheInjectedClock() {
        TimeSlot yesterday = new TimeSlot(1L, 7L, LocalDate.of(2026, 12, 6), LocalTime.of(9, 0), LocalTime.of(9, 30));
        TimeSlot tomorrow = new TimeSlot(2L, 7L, TOMORROW, LocalTime.of(9, 0), LocalTime.of(9, 30));
        assertTrue(yesterday.isInPast(NOW));
        assertFalse(tomorrow.isInPast(NOW));
    }

    @Test
    void slotsSortByDateThenStartTime() {
        TimeSlot late = new TimeSlot(1L, 7L, TOMORROW, LocalTime.of(15, 0), LocalTime.of(15, 30));
        TimeSlot early = new TimeSlot(2L, 7L, TOMORROW, LocalTime.of(9, 0), LocalTime.of(9, 30));
        TimeSlot nextDay = new TimeSlot(3L, 7L, TOMORROW.plusDays(1), LocalTime.of(8, 0), LocalTime.of(8, 30));
        List<TimeSlot> list = new ArrayList<>(List.of(nextDay, late, early));
        Collections.sort(list);
        assertEquals(List.of(early, late, nextDay), list);
    }

    @Test
    void cloneIsADistinctCopy() {
        TimeSlot slot = new TimeSlot(1L, 7L, TOMORROW, LocalTime.of(10, 0), LocalTime.of(10, 30));
        TimeSlot copy = slot.clone();
        assertNotSame(slot, copy);
        assertEquals(slot.getTimeRange(), copy.getTimeRange());
    }
}
