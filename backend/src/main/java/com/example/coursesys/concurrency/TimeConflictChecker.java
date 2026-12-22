package com.example.coursesys.concurrency;

import com.example.coursesys.entity.ClassMeeting;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Objects;

/**
 * 时间片位图冲突判断。
 *
 * <p>两个时间片冲突当且仅当： weekday 相同且不为 0，周次位图有交集，节次位图有交集。</p>
 */
@Component
public class TimeConflictChecker {

    public boolean conflicts(Collection<ClassMeeting> first, Collection<ClassMeeting> second) {
        if (first == null || second == null || first.isEmpty() || second.isEmpty()) {
            return false;
        }
        for (ClassMeeting a : first) {
            for (ClassMeeting b : second) {
                if (meetingsConflict(a, b)) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean meetingsConflict(ClassMeeting a, ClassMeeting b) {
        if (a == null || b == null) {
            return false;
        }
        Integer weekdayA = a.getWeekday();
        Integer weekdayB = b.getWeekday();
        if (weekdayA == null || weekdayB == null || weekdayA == 0 || weekdayB == 0
                || !Objects.equals(weekdayA, weekdayB)) {
            return false;
        }
        long weekA = a.getWeekMask() == null ? 0L : a.getWeekMask();
        long weekB = b.getWeekMask() == null ? 0L : b.getWeekMask();
        long periodA = a.getPeriodMask() == null ? 0L : a.getPeriodMask();
        long periodB = b.getPeriodMask() == null ? 0L : b.getPeriodMask();
        return weekA != 0L && weekB != 0L && periodA != 0L && periodB != 0L
                && (weekA & weekB) != 0L && (periodA & periodB) != 0L;
    }
}
