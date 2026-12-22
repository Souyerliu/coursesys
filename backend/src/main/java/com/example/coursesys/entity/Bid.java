package com.example.coursesys.entity;

import com.example.coursesys.enums.BidStatus;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 第 1/2 轮志愿与抽签结果，对应 {@code bid} 表。
 *
 * <p>{@code active_flag} 是数据库生成列，只用于查询，Mapper 的 insert/update 不要写该字段。</p>
 */
@Data
public class Bid {
    private Long id;
    private Long roundId;
    private Long studentId;
    private Long classId;
    private String courseCode;
    private Integer points;
    private Integer weightSnapshot;
    private BidStatus status;
    private Integer activeFlag;
    private Integer resultRank;
    private LocalDateTime withdrawnAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
