package com.example.coursesys.enums;

/**
 * 选课记录来源，对应 {@code enrollment.source}（设计文档 5.3.4）。
 */
public enum EnrollmentSource {
    /** 前两轮抽签中签。 */
    LOTTERY,
    /** 第三轮抢课。 */
    FCFS
}
