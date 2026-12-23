package com.juny.mall.comm.api;


/**
 * 错误码来源分类。对应错误码的第一位数字。
 * Created by jun.Y on 2026/12/11
 */
public enum ErrorCategory {
    /**
     * 客户端错误：参数、权限、限流。前端提示，不重试
     */
    CLIENT(1, 400),
    /**
     * 业务规则错误：库存不足、状态非法。透传 code，方案由 BFF 润色
     */
    BUSINESS(2, 200),
    /**
     * 系统内部错误：未捕获异常、DB 故障。告警，可重试
     */
    SYSTEM(3, 500),
    /**
     * 第三方/下游错误：支付、库存、短信。熔断降级，可重试
     */
    THIRD_PARTY(4, 502);

    private final int digit;
    private final int defaultHttpStatus;

    ErrorCategory(int digit, int defaultHttpStatus) {
        this.digit = digit;
        this.defaultHttpStatus = defaultHttpStatus;
    }

    public int getDigit() {
        return digit;
    }

    public int getDefaultHttpStatus() {
        return defaultHttpStatus;
    }

    public static ErrorCategory fromDigit(int digit) {
        for (ErrorCategory c : values()) {
            if (c.digit == digit) return c;
        }
        throw new IllegalArgumentException("unknown error category digit: " + digit);
    }
}
