package com.example.coursesys.dto.response;

import com.example.coursesys.enums.EnrollmentSource;
import com.example.coursesys.enums.EnrollmentStatus;
import com.example.coursesys.enums.WithdrawalMode;

import java.time.OffsetDateTime;

/**
 * 学生“我的课程”列表项（{@code GET /api/student/enrollments}）。
 *
 * @param enrollmentId   选课记录 ID
 * @param classId        教学班 ID
 * @param courseCode     课程号
 * @param courseName     课程名
 * @param jxbmc          教学班名称
 * @param teacher        主讲教师
 * @param roundNo        选课所属轮次
 * @param source         来源：抽签或抢课
 * @param status         选课状态
 * @param withdrawalMode 退课方式；未退课为 {@code null}
 * @param withdrawnAt    退课时间；未退课为 {@code null}
 */
public record EnrollmentView(long enrollmentId,
                             long classId,
                             String courseCode,
                             String courseName,
                             String jxbmc,
                             String teacher,
                             int roundNo,
                             EnrollmentSource source,
                             EnrollmentStatus status,
                             WithdrawalMode withdrawalMode,
                             OffsetDateTime withdrawnAt) {
}
