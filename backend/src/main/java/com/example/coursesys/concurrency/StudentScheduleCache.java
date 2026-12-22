package com.example.coursesys.concurrency;

import com.example.coursesys.entity.ClassMeeting;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 第三轮学生有效选课的时间片快照。
 *
 * <p>外层 key 为学生 ID，内层 key 为教学班 ID，value 为该教学班的时间片。
 * 快照只用于快速冲突判断，数据库仍是事实源。</p>
 */
@Component
public class StudentScheduleCache {

    private final ConcurrentHashMap<Long, ConcurrentHashMap<Long, List<ClassMeeting>>> schedules
            = new ConcurrentHashMap<>();
    private final TimeConflictChecker timeConflictChecker;

    public StudentScheduleCache(TimeConflictChecker timeConflictChecker) {
        this.timeConflictChecker = timeConflictChecker;
    }

    public void replaceAll(Map<Long, Map<Long, List<ClassMeeting>>> snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        schedules.clear();
        snapshot.forEach(this::setStudentSchedule);
    }

    public void clear() {
        schedules.clear();
    }

    public boolean isLoaded(long studentId) {
        return schedules.containsKey(studentId);
    }

    public void setStudentSchedule(long studentId, Map<Long, List<ClassMeeting>> byClass) {
        ConcurrentHashMap<Long, List<ClassMeeting>> copy = new ConcurrentHashMap<>();
        if (byClass != null) {
            byClass.forEach((classId, meetings) -> {
                if (classId != null) {
                    copy.put(classId, copyOf(meetings));
                }
            });
        }
        schedules.put(studentId, copy);
    }

    public void addCourse(long studentId, long classId, Collection<ClassMeeting> meetings) {
        schedules.computeIfAbsent(studentId, ignored -> new ConcurrentHashMap<>())
                .put(classId, copyOf(meetings));
    }

    public void removeCourse(long studentId, long classId) {
        ConcurrentHashMap<Long, List<ClassMeeting>> byClass = schedules.get(studentId);
        if (byClass != null) {
            byClass.remove(classId);
        }
    }

    public boolean hasTimeConflict(long studentId, Collection<ClassMeeting> candidateMeetings) {
        ConcurrentHashMap<Long, List<ClassMeeting>> byClass = schedules.get(studentId);
        if (byClass == null || byClass.isEmpty()) {
            return false;
        }
        for (List<ClassMeeting> meetings : byClass.values()) {
            if (timeConflictChecker.conflicts(meetings, candidateMeetings)) {
                return true;
            }
        }
        return false;
    }

    private static List<ClassMeeting> copyOf(Collection<ClassMeeting> meetings) {
        return meetings == null || meetings.isEmpty() ? List.of() : List.copyOf(meetings);
    }
}
