package com.example.coursesys.concurrency;

import com.example.coursesys.entity.ClassMeeting;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StudentScheduleCacheTest {

    @Test
    void addCheckAndRemoveCourse() {
        StudentScheduleCache cache = new StudentScheduleCache(new TimeConflictChecker());
        ClassMeeting existing = meeting(3, 0b1111L, 0b1110L);
        cache.setStudentSchedule(7L, java.util.Map.of(100L, List.of(existing)));

        assertTrue(cache.isLoaded(7L));
        assertTrue(cache.hasTimeConflict(7L, List.of(meeting(3, 0b0010L, 0b0010L))));
        assertFalse(cache.hasTimeConflict(7L, List.of(meeting(3, 0b0001L, 0b0001L))));
        assertFalse(cache.hasTimeConflict(8L, List.of(meeting(3, 0b0010L, 0b0010L))));

        cache.addCourse(7L, 101L, List.of(meeting(4, 0b1111L, 0b0011L)));
        assertTrue(cache.hasTimeConflict(7L, List.of(meeting(4, 0b0001L, 0b0001L))));

        cache.removeCourse(7L, 100L);
        assertFalse(cache.hasTimeConflict(7L, List.of(meeting(3, 0b0010L, 0b0010L))));
        assertTrue(cache.hasTimeConflict(7L, List.of(meeting(4, 0b0001L, 0b0001L))));
    }

    private static ClassMeeting meeting(int weekday, long weekMask, long periodMask) {
        ClassMeeting meeting = new ClassMeeting();
        meeting.setWeekday(weekday);
        meeting.setWeekMask(weekMask);
        meeting.setPeriodMask(periodMask);
        return meeting;
    }
}
