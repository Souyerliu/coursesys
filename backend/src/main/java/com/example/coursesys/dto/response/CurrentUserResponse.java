package com.example.coursesys.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CurrentUserResponse {

    private Long id;
    private String username;
    private String role;
    private String displayName;
    private StudentProfileInfo studentProfile;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StudentProfileInfo {
        private String studentNo;
        private Integer gradeYear;
        private String college;
        private String major;
    }
}
