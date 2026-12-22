package com.example.coursesys.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学生单轮意愿值账户，对应 {@code student_round_account} 表。
 *
 * <p>第 1、2 轮各自独立发放，不跨轮结转。</p>
 */
@Data
public class StudentRoundAccount {
    private Long id;
    private Long roundId;
    private Long studentId;
    private Integer totalPoints;
    private Integer usedPoints;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
