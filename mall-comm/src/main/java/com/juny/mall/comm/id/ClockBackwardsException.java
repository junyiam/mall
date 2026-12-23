package com.juny.mall.comm.id;

/**
 * 时钟回拨异常。
 * 超过容忍窗口的时钟回拨会抛出此异常，调用方应快速失败并告警，
 * 不可静默重试——重试会在同一回拨窗口内反复失败，掩盖真正的时钟问题。
 */
public class ClockBackwardsException extends RuntimeException {

    public ClockBackwardsException(String message) {
        super(message);
    }

    public ClockBackwardsException(String message, Throwable cause) {
        super(message, cause);
    }
}