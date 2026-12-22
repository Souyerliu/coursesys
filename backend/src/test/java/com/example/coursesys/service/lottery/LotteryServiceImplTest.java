package com.example.coursesys.service.lottery;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class LotteryServiceImplTest {

    @Test
    void higherPointsShouldProduceSmallerWeightedKeyForSameRandomValue() {
        double high = LotteryServiceImpl.weightedKey(100, 0.5d);
        double low = LotteryServiceImpl.weightedKey(10, 0.5d);

        assertTrue(high < low, "意愿值更高的志愿应获得更小的 key，从而更优先中签");
    }

    @Test
    void weightedKeyIsPositiveAndHandlesZeroRandomSafely() {
        assertTrue(LotteryServiceImpl.weightedKey(1, 0.0d) > 0);
        assertTrue(LotteryServiceImpl.weightedKey(1, 1.0d) == 0.0d);
    }
}
