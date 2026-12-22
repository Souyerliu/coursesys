package com.example.coursesys.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CourseImportResponse {
    private int rawRecords;
    private int coursesUpserted;
    private int classesUpserted;
    private int meetingsUpserted;
    private int duplicateRowsSkipped;
    private int noTimeClasses;
    private long durationMs;
}
