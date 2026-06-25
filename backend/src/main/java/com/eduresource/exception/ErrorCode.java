package com.eduresource.exception;

import lombok.Getter;

@Getter
public enum ErrorCode {

    // Success
    SUCCESS(200, "成功"),

    // Auth errors (1xxx)
    USERNAME_ALREADY_EXISTS(1001, "用户名已存在"),
    EMAIL_ALREADY_REGISTERED(1002, "邮箱已注册"),

    // Login errors (2xxx)
    LOGIN_FAILED(2001, "用户名或密码错误"),
    TOKEN_EXPIRED(2002, "Token已过期"),
    ACCESS_DENIED(2003, "无权限访问"),

    // Resource errors (3xxx)
    RESOURCE_NOT_FOUND(3001, "资源不存在"),
    STATUS_ILLEGAL(3002, "状态不合法"),
    REVIEW_LOCK_CONFLICT(3003, "审核锁冲突：该资源已被其他管理员认领"),

    // Password errors (4xxx)
    PASSWORD_TOO_WEAK(4001, "密码强度不足"),
    TOKEN_INVALID(4002, "令牌无效"),
    CSRF_CHECK_FAILED(4003, "CSRF校验失败"),
    TOKEN_ALREADY_USED(4004, "令牌已被使用"),
    TOKEN_EXPIRED_RESET(4005, "令牌已过期"),

    // Rate limit
    RATE_LIMIT_EXCEEDED(4290, "请求过于频繁"),

    // File errors (5xxx)
    FILE_UPLOAD_FAILED(5001, "文件上传失败"),
    FILE_SIZE_EXCEEDED(5002, "文件大小超限（最大500MB）"),
    FILE_TYPE_NOT_SUPPORTED(5003, "文件类型不支持"),

    // Competition errors (6xxx)
    COMPETITION_NOT_FOUND(6001, "竞赛不存在"),
    COMPETITION_STATUS_ILLEGAL(6002, "竞赛状态不合法"),
    ALREADY_SUBMITTED(6003, "已提交过作品"),
    DEADLINE_EXCEEDED(6004, "超出截止时间"),
    SCORE_OUT_OF_RANGE(6005, "评分超出范围（0-100）"),

    // System errors (9xxx)
    INTERNAL_ERROR(9001, "服务器内部错误"),

    // Additional errors
    WORK_NOT_FOUND(3101, "作品不存在"),
    COMMENT_NOT_FOUND(3201, "评论不存在"),
    NOT_RESOURCE_OWNER(3301, "非资源所有者"),
    ALREADY_LIKED(3401, "已点赞"),
    USER_NOT_FOUND(1101, "用户不存在"),
    CATEGORY_NOT_FOUND(1201, "分类不存在"),
    TAG_NOT_FOUND(1301, "标签不存在");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
