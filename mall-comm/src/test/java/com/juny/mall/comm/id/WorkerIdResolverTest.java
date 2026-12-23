package com.juny.mall.comm.id;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * WorkerIdResolver 单元测试。
 * 环境变量 WORKER_ID/POD_NAME 在 JVM 内不可变，这里覆盖可纯 JVM 控制的
 * 系统属性通道、基数校验与兜底分支；POD_NAME 序号逻辑与属性通道共用同一套
 * 范围校验（parseAndValidate）。
 * Created by jun.Y on 2026/12/15
 */
class WorkerIdResolverTest {

    private static final String PROP_KEY = "mall.id.worker-id";

    @AfterEach
    void clearProperty() {
        System.clearProperty(PROP_KEY);
    }

    @Test
    void fallsBackToBaseWhenNothingConfigured() {
        // 环境变量在 JVM 内不可模拟，若运行环境注入了 WORKER_ID/POD_NAME 则跳过本用例
        Assumptions.assumeTrue(System.getenv("WORKER_ID") == null
                && System.getenv("POD_NAME") == null);
        // 无任何配置时，返回服务级基数
        assertEquals(500L, WorkerIdResolver.resolve(500L));
    }

    @Test
    void systemPropertyTakesPrecedence() {
        System.setProperty(PROP_KEY, "42");
        assertEquals(42L, WorkerIdResolver.resolve(300L));
    }

    @Test
    void rejectsInvalidBaseWorkerId() {
        assertThrows(IllegalArgumentException.class, () -> WorkerIdResolver.resolve(-1L));
        assertThrows(IllegalArgumentException.class, () -> WorkerIdResolver.resolve(1024L));
    }

    @Test
    void rejectsOutOfRangeSystemProperty() {
        System.setProperty(PROP_KEY, "1024");
        assertThrows(IllegalStateException.class, () -> WorkerIdResolver.resolve(300L));
    }

    @Test
    void rejectsNonNumericSystemProperty() {
        System.setProperty(PROP_KEY, "not-a-number");
        assertThrows(IllegalStateException.class, () -> WorkerIdResolver.resolve(300L));
    }
}
