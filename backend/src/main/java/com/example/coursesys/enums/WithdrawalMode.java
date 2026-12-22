package com.example.coursesys.enums;

/**
 * 退课的名额处理方式，对应 {@code enrollment.withdrawal_mode}（设计文档 2.6、5.3.4）。
 */
public enum WithdrawalMode {
    /** 第一/二轮退课：名额立即回到公开余量。 */
    IMMEDIATE,
    /** 第三轮退课：名额进入待释放池，等待教务模拟 12:00 放号。 */
    PENDING
}
