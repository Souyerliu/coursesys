package com.example.coursesys.enums;

/**
 * 选课记录状态，对应 {@code enrollment.status}（设计文档 5.3.4）。
 */
public enum EnrollmentStatus {
    /** 已确认选课：当前有效录取，占用教学班名额。 */
    CONFIRMED,
    /** 已退课：保留历史记录，不再占用名额。 */
    WITHDRAWN
}
