package com.example.coursesys.common.api;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * 统一业务错误码（与设计文档 8.5 节一致）。
 */
@Getter
public enum ErrorCode {

    OK(HttpStatus.OK, "OK", "success"),

    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "参数格式或范围错误"),
    IMPORT_FORMAT_ERROR(HttpStatus.BAD_REQUEST, "IMPORT_FORMAT_ERROR", "课程 JSON 解析或映射失败"),

    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "未登录或 Token 无效/已过期"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "FORBIDDEN", "角色权限不足"),
    NOT_FOUND(HttpStatus.NOT_FOUND, "NOT_FOUND", "目标资源不存在"),

    ROUND_NOT_OPEN(HttpStatus.CONFLICT, "ROUND_NOT_OPEN", "当前轮次不是可写状态"),
    ROUND_STATE_CONFLICT(HttpStatus.CONFLICT, "ROUND_STATE_CONFLICT", "教务动作前置状态不满足"),
    CLASS_FULL(HttpStatus.CONFLICT, "CLASS_FULL", "教学班公开余量为 0"),
    COURSE_DUPLICATE(HttpStatus.CONFLICT, "COURSE_DUPLICATE", "已确认该课程，或同一轮已有该课程志愿"),
    TIME_CONFLICT(HttpStatus.CONFLICT, "TIME_CONFLICT", "与已确认课程或本轮有效志愿存在时间冲突"),
    INSUFFICIENT_POINTS(HttpStatus.CONFLICT, "INSUFFICIENT_POINTS", "本轮意愿值不足"),
    BID_NOT_FOUND(HttpStatus.CONFLICT, "BID_NOT_FOUND", "志愿不存在或不属于当前学生/轮次"),
    RESULT_NOT_PUBLISHED(HttpStatus.CONFLICT, "RESULT_NOT_PUBLISHED", "抽签结果尚未发布"),
    ALREADY_ENROLLED(HttpStatus.CONFLICT, "ALREADY_ENROLLED", "已在目标教学班有效选课"),

    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "系统内部异常");

    private final HttpStatus httpStatus;
    private final String code;
    private final String defaultMessage;

    ErrorCode(HttpStatus httpStatus, String code, String defaultMessage) {
        this.httpStatus = httpStatus;
        this.code = code;
        this.defaultMessage = defaultMessage;
    }
}
