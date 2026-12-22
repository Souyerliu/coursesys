package com.example.coursesys.concurrency;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 第三轮公开余量快照。
 *
 * <p>只在第 3 轮 GRABBING 期间使用。抢课在班级锁内尝试原子扣减；
 * 数据库事务成功后保留扣减结果，失败时调用 {@link #release(long, int)} 补偿。</p>
 */
@Component
public class SeatTable {

    private final ConcurrentHashMap<Long, AtomicInteger> remaining = new ConcurrentHashMap<>();
    private volatile boolean initialized;

    public void replaceAll(Map<Long, Integer> seats) {
        Objects.requireNonNull(seats, "seats");
        remaining.clear();
        seats.forEach((classId, available) -> {
            if (classId != null && available != null) {
                remaining.put(classId, new AtomicInteger(Math.max(available, 0)));
            }
        });
        initialized = true;
    }

    public void clear() {
        remaining.clear();
        initialized = false;
    }

    public boolean isInitialized() {
        return initialized;
    }

    public int available(long classId) {
        AtomicInteger counter = remaining.get(classId);
        return counter == null ? 0 : counter.get();
    }

    /**
     * 尝试占用一个名额。
     *
     * @return 扣减后的余量；名额已满或教学班不在快照中时返回 -1
     */
    public int tryAcquire(long classId) {
        AtomicInteger counter = remaining.get(classId);
        if (counter == null) {
            return -1;
        }
        while (true) {
            int current = counter.get();
            if (current <= 0) {
                return -1;
            }
            if (counter.compareAndSet(current, current - 1)) {
                return current - 1;
            }
        }
    }

    /**
     * 回补名额，用于数据库事务失败补偿或模拟放号。
     */
    public int release(long classId, int count) {
        if (count <= 0) {
            return available(classId);
        }
        return remaining.computeIfAbsent(classId, ignored -> new AtomicInteger(0))
                .addAndGet(count);
    }
}
