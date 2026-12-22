package com.example.coursesys.entity;

import com.example.coursesys.enums.EnrollmentSource;
import com.example.coursesys.enums.EnrollmentStatus;
import com.example.coursesys.enums.WithdrawalMode;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 最终选课记录（抽签中签或第三轮抢课），对应 {@code enrollment} 表。
 *
 * <p>{@code active_flag} 是数据库生成列，只用于查询，Mapper 的 insert/update 不要写该字段。</p>
 */
@Data
public class Enrollment {
    private Long id;
    private Long studentId;
    private Long classId;
    private String courseCode;
    private Long roundId;
    private EnrollmentSource source;
    private EnrollmentStatus status;
    private Integer activeFlag;
    private WithdrawalMode withdrawalMode;
    private LocalDateTime withdrawnAt;
    private Long releaseBatchId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
