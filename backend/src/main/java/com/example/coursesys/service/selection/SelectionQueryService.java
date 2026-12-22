package com.example.coursesys.service.selection;

import com.example.coursesys.dto.response.SelectionOverviewResponse;

public interface SelectionQueryService {

    SelectionOverviewResponse select(long studentId);
}
