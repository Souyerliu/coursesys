package com.example.coursesys.service.selection;

import com.example.coursesys.dto.response.SelectionOverviewResponse;
import com.example.coursesys.entity.TeachingClass;

import java.util.List;

public interface SelectionQueryService {

    SelectionOverviewResponse select(long studentId);

    List<TeachingClass> getClasses();

    TeachingClass getClassById(long classId);
}
