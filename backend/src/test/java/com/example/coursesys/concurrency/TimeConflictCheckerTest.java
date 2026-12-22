package com.example.coursesys.concurrency;

import com.example.coursesys.entity.ClassMeeting;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TimeConflictCheckerTest {

    private final TimeConflictChecker checker = new TimeConflictChecker();

    @Test
    void sameWeekdayWithOverlappingWeekAndPeriodConflicts() {
        assertTrue(checker.meetingsConflict(
                meeting(3, 0b1111L, 0b1110L),
                meeting(3, 0b0100L, 0b0010L)));
    }

    @Test
    void differentWeekdayNeverConflicts() {
        assertFalse(checker.meetingsConflict(
                meeting(1, 0b1111L, 0b1111L),
                meeting(2, 0b1111L, 0b1111L)));
    }

    @Test
    void weekdayZeroMeansNoFixedTimeAndNeverConflicts() {
        assertFalse(checker.meetingsConflict(
                meeting(0, 0b1111L, 0b1111L),
                meeting(0, 0b1111L, 0b1111L)));
    }

    @Test
    void disjointWeekOrPeriodDoesNotConflict() {
        assertFalse(checker.meetingsConflict(
                meeting(3, 0b0001L, 0b1111L),
                meeting(3, 0b0010L, 0b1111L)));
        assertFalse(checker.meetingsConflict(
                meeting(3, 0b1111L, 0b0001L),
                meeting(3, 0b1111L, 0b0010L)));
    }

    @Test
    void collectionConflictDetectsAnyOverlap() {
        List<ClassMeeting> existing = List.of(
                meeting(1, 0b0001L, 0b0001L),
                meeting(3, 0b1111L, 0b1110L));
        List<ClassMeeting> candidate = List.of(
                meeting(4, 0b1111L, 0b1111L),
                meeting(3, 0b0010L, 0b0010L));
        assertTrue(checker.conflicts(existing, candidate));
        assertFalse(checker.conflicts(existing, List.of(meeting(5, 0b1111L, 0b1111L))));
        assertFalse(checker.conflicts(existing, List.of()));
    }

    private static ClassMeeting meeting(int weekday, long weekMask, long periodMask) {
        ClassMeeting meeting = new ClassMeeting();
        meeting.setWeekday(weekday);
        meeting.setWeekMask(weekMask);
        meeting.setPeriodMask(periodMask);
        return meeting;
    }
}
