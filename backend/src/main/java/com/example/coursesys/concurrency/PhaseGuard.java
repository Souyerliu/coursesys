package com.example.coursesys.concurrency;

import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Supplier;

/**
 * 全局阶段读写锁。
 *
 * <p>学生写操作获取读锁，教务状态切换、抽签、放号获取写锁；使用公平模式，
 * 避免管理员动作被持续到达的学生请求饿死。</p>
 */
@Component
public class PhaseGuard {

    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock(true);

    public <T> T withReadLock(Supplier<T> action) {
        Objects.requireNonNull(action, "action");
        return execute(lock.readLock(), action);
    }

    public void withReadLock(Runnable action) {
        Objects.requireNonNull(action, "action");
        withReadLock(() -> {
            action.run();
            return null;
        });
    }

    public <T> T withWriteLock(Supplier<T> action) {
        Objects.requireNonNull(action, "action");
        return execute(lock.writeLock(), action);
    }

    public void withWriteLock(Runnable action) {
        Objects.requireNonNull(action, "action");
        withWriteLock(() -> {
            action.run();
            return null;
        });
    }

    private static <T> T execute(Lock lock, Supplier<T> action) {
        lock.lock();
        try {
            return action.get();
        } finally {
            lock.unlock();
        }
    }
}
