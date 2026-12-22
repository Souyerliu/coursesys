package com.example.coursesys.service.concurrency;

import com.example.coursesys.dto.response.EnrollmentView;
import com.example.coursesys.dto.response.EnrollmentWithdrawResponse;
import com.example.coursesys.dto.response.ScheduleItemView;

import java.util.List;

public interface EnrollmentService {

    List<EnrollmentView> listEnrollments(long studentId);

    EnrollmentWithdrawResponse withdraw(long studentId, long enrollmentId);

    List<ScheduleItemView> listSchedule(long studentId);
}
