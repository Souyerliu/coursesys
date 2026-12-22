package com.example.coursesys.service.concurrency;

import com.example.coursesys.concurrency.SeatTable;
import com.example.coursesys.concurrency.StudentScheduleCache;
import com.example.coursesys.entity.ClassMeeting;
import com.example.coursesys.entity.Enrollment;
import com.example.coursesys.entity.TeachingClass;
import com.example.coursesys.mapper.ClassMeetingMapper;
import com.example.coursesys.mapper.EnrollmentMapper;
import com.example.coursesys.mapper.TeachingClassMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 第 3 轮内存快照的初始化与清理。
 */
@Service
@RequiredArgsConstructor
public class SelectionSnapshotManager {

    private final TeachingClassMapper teachingClassMapper;
    private final EnrollmentMapper enrollmentMapper;
    private final ClassMeetingMapper classMeetingMapper;
    private final SeatTable seatTable;
    private final StudentScheduleCache studentScheduleCache;

    public void initializeRound3Snapshots() {
        Map<Long, Integer> seats = new HashMap<>();
        for (TeachingClass teachingClass : teachingClassMapper.selectAll()) {
            int available = teachingClass.getAvailableCount() == null
                    ? Math.max(0, safeInt(teachingClass.getCapacity())
                    - safeInt(teachingClass.getEnrolledCount())
                    - safeInt(teachingClass.getPendingReleaseCount()))
                    : Math.max(0, teachingClass.getAvailableCount());
            seats.put(teachingClass.getId(), available);
        }
        seatTable.replaceAll(seats);

        Map<Long, List<ClassMeeting>> meetingsByClass = new HashMap<>();
        for (ClassMeeting meeting : classMeetingMapper.selectAll()) {
            meetingsByClass.computeIfAbsent(meeting.getClassId(), ignored -> new ArrayList<>())
                    .add(meeting);
        }

        Map<Long, Map<Long, List<ClassMeeting>>> schedules = new HashMap<>();
        for (Enrollment enrollment : enrollmentMapper.selectAllActive()) {
            schedules.computeIfAbsent(enrollment.getStudentId(), ignored -> new HashMap<>())
                    .put(enrollment.getClassId(),
                            meetingsByClass.getOrDefault(enrollment.getClassId(), List.of()));
        }
        studentScheduleCache.replaceAll(schedules);
    }

    public void clearRound3Snapshots() {
        seatTable.clear();
        studentScheduleCache.clear();
    }

    private static int safeInt(Integer value) {
        return value == null ? 0 : value;
    }
}
