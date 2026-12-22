package com.example.coursesys.service.concurrency;

import com.example.coursesys.dto.response.ReleasePendingResponse;

public interface ReleaseService {

    ReleasePendingResponse releasePending(long operatorId);
}
