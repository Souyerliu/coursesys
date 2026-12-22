package com.example.coursesys.service.concurrency;

import com.example.coursesys.dto.response.GrabResponse;

public interface GrabService {

    GrabResponse grab(long studentId, long classId);
}
