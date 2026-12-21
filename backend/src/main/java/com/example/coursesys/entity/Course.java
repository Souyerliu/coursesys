package com.example.coursesys.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class Course {
    private String kch;
    private String kcmc;
    private String kkxy;
    private BigDecimal xf;
    private Integer rwzxs;
    private String xn;
    private String kcxzmc;
    private String kzmc;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
