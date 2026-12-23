package com.juny.mall.comm.api;


import com.fasterxml.jackson.annotation.JsonInclude;
import org.slf4j.MDC;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
        String code,
        String message,
        T data,
        String traceId,
        long timestamp
) {
    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>("000000",
                "成功", data,
                MDC.get("traceId"), System.currentTimeMillis());
    }

    public static <T> ApiResponse<T> fail(ErrorCode errorCode) {
        return new ApiResponse<>(errorCode.getCode(), errorCode.getMessage(),
                null, MDC.get("traceId"), System.currentTimeMillis());
    }
}