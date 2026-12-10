package com.uniconnect.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.uniconnect.exception.SlotAlreadyBookedException;
import com.uniconnect.exception.ValidationException;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;

class TimeModelTest {
    private static TimeSlot slot(int startHour) {
        return new TimeSlot(1, 2, LocalDate.of(2026, 12, 8), LocalTime.of(startHour, 0), LocalTime.of(startHour, 30));
    }

    @Test
    void timeRangeOverlapIsDetected() {
        TimeRange nine = new TimeRange(LocalTime.of(9, 0), LocalTime.of(10, 0));
        assertTrue(nine.overlaps(new TimeRange(LocalTime.of(9, 30), LocalTime.of(10, 30))));
        assertFalse(nine.overlaps(new TimeRange(LocalTime.of(10, 0), LocalTime.of(11, 0))));
    }

    @Test
    void timeRangeRejectsEndBeforeStart() {
        assertThrows(ValidationException.class, () -> new TimeRange(LocalTime.of(10, 0), LocalTime.of(9, 0)));
    }

    @Test
    void timeRangeValueEquality() {
        assertEquals(new TimeRange(LocalTime.of(9, 0), LocalTime.of(10, 0)),
                new TimeRange(LocalTime.of(9, 0), LocalTime.of(10, 0)));
        assertEquals(60, new TimeRange(LocalTime.of(9, 0), LocalTime.of(10, 0)).minutes());
    }

    @Test
    void markBookedTwiceThrowsTheCheckedException() throws SlotAlreadyBookedException {
        TimeSlot slot = slot(10);
        slot.markBooked();
        assertThrows(SlotAlreadyBookedException.class, slot::markBooked);
    }

    @Test
    void releaseMakesTheSlotBookableAgain() throws SlotAlreadyBookedException {
        TimeSlot slot = slot(10);
        slot.markBooked();
        slot.release();
        assertTrue(slot.isBookable());
    }

    @Test
    void slotsSortByDateAndTime() {
        assertTrue(slot(9).compareTo(slot(11)) < 0);
    }

    @Test
    void cloneIsAnIndependentCopy() throws SlotAlreadyBookedException {
        TimeSlot original = slot(10);
        TimeSlot copy = original.clone();
        copy.markBooked();
        assertNotSame(original, copy);
        assertTrue(original.isBookable());
    }

    @Test
    void resultCarriesEitherAValueOrAnError() {
        Result<Integer> ok = Result.ok(5);
        Result<Integer> bad = Result.fail("nope");
        assertTrue(ok.isOk());
        assertFalse(bad.isOk());
    }
}
