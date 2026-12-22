package com.example.coursesys.concurrency;

import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * 学生锁和教学班锁的注册表。
 *
 * <p>锁按需创建并保留，单实例场景下学生与教学班数量有限。所有锁均为公平锁；
 * 调用方必须遵守固定顺序：阶段锁 → 学生锁 → 班级锁。</p>
 */
@Component
public class LockRegistry {

    private final ConcurrentHashMap<Long, ReentrantLock> studentLocks = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, ReentrantLock> classLocks = new ConcurrentHashMap<>();

    public <T> T withStudentLock(long studentId, Supplier<T> action) {
        Objects.requireNonNull(action, "action");
        return execute(lockFor(studentLocks, studentId), action);
    }

    public void withStudentLock(long studentId, Runnable action) {
        Objects.requireNonNull(action, "action");
        withStudentLock(studentId, () -> {
            action.run();
            return null;
        });
    }

    public <T> T withClassLock(long classId, Supplier<T> action) {
        Objects.requireNonNull(action, "action");
        return execute(lockFor(classLocks, classId), action);
    }

    public void withClassLock(long classId, Runnable action) {
        Objects.requireNonNull(action, "action");
        withClassLock(classId, () -> {
            action.run();
            return null;
        });
    }

    private static ReentrantLock lockFor(ConcurrentHashMap<Long, ReentrantLock> locks, long id) {
        return locks.computeIfAbsent(id, ignored -> new ReentrantLock(true));
    }

    private static <T> T execute(ReentrantLock lock, Supplier<T> action) {
        lock.lock();
        try {
            return action.get();
        } finally {
            lock.unlock();
        }
    }
}
