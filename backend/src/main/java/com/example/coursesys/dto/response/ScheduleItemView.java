package com.example.coursesys.dto.response;

import java.util.List;

/**
 * 学生课程表条目（{@code GET /api/student/schedule}，设计文档 8.3）。
 *
 * @param classId    教学班 ID
 * @param courseCode 课程号
 * @param courseName 课程名
 * @param jxbmc      教学班名称
 * @param teacher    主讲教师
 * @param meetings   上课时间片
 */
public record ScheduleItemView(long classId,
                               String courseCode,
                               String courseName,
                               String jxbmc,
                               String teacher,
                               List<MeetingView> meetings) {

    /**
     * 单个上课时间片。{@code weekMask}、{@code periodMask} 用于前端准确绘制周课表，
     * 其余文本字段用于直接展示。
     *
     * @param weekday     星期，0 表示无固定时间，1-7 表示周一至周日
     * @param weekdayText 星期展示文本
     * @param weekMask    周次位图
     * @param periodMask  节次位图
     * @param weekText    周次展示文本
     * @param periodText  节次展示文本
     * @param timeText    完整时间展示文本
     * @param location    上课地点
     */
    public record MeetingView(Integer weekday,
                              String weekdayText,
                              Long weekMask,
                              Long periodMask,
                              String weekText,
                              String periodText,
                              String timeText,
                              String location) {
    }
}
