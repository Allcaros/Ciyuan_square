package com.dimension.square.common;

import lombok.Getter;

/**
 * 响应状态码枚举
 */
@Getter
public enum ResultCode {

    SUCCESS(200, "操作成功"),
    ERROR(500, "操作失败"),
    PARAM_ERROR(400, "参数错误"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "无权限访问"),
    NOT_FOUND(404, "资源不存在"),
    METHOD_NOT_ALLOWED(405, "请求方式不允许"),
    SERVER_ERROR(500, "服务器内部错误"),

    USER_NOT_FOUND(1001, "用户不存在"),
    USER_PASSWORD_ERROR(1002, "用户名或密码错误"),
    USER_ALREADY_EXISTS(1003, "用户已存在"),
    USER_NOT_LOGIN(1004, "用户未登录"),
    TOKEN_INVALID(1005, "Token无效或已过期"),
    USER_DISABLED(1006, "账号已禁用"),

    // 修复 I27：补常见业务码
    BUSINESS_ERROR(2001, "业务异常"),
    RESOURCE_NOT_FOUND(2002, "资源不存在"),
    RESOURCE_ALREADY_EXISTS(2003, "资源已存在"),
    RESOURCE_LIMIT_EXCEEDED(2004, "资源数量超限"),
    RESOURCE_OFFLINE(2005, "资源已下架"),
    CONFLICT(2006, "操作冲突"),
    TOO_MANY_REQUESTS(2007, "请求过于频繁");

    private final Integer code;
    private final String msg;

    ResultCode(Integer code, String msg) {
        this.code = code;
        this.msg = msg;
    }

}
