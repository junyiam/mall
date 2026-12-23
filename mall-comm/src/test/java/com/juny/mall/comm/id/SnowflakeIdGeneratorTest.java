package com.juny.mall.comm.id;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Snowflake ID generator unit tests.
 * 本类是雪花算法的唯一权威测试，auth/user 等模块通过依赖 mall-comm 共享实现，
 * 不再各自维护重复测试。
 * Created by jun.Y on 2026/12/15
 */
class SnowflakeIdGeneratorTest {

    @Test
    void generatedIdsAreUniqueAndMonotonic() {
        SnowflakeIdGenerator generator = new SnowflakeIdGenerator(300L);
        Set<Long> ids = new HashSet<>();
        long previous = Long.MIN_VALUE;

        for (int i = 0; i < 100_000; i++) {
            long id = generator.nextId();
            assertTrue(ids.add(id), "duplicate id generated: " + id);
            assertTrue(id > previous, "ids must be monotonically increasing");
            previous = id;
        }
        assertEquals(100_000, ids.size());
    }

    @Test
    void rejectsWorkerIdOutOfRange() {
        assertThrows(IllegalArgumentException.class, () -> new SnowflakeIdGenerator(-1L));
        assertThrows(IllegalArgumentException.class, () -> new SnowflakeIdGenerator(1024L));
    }

    @Test
    void distinctWorkerIdsProduceDistinctIdSpaces() {
        SnowflakeIdGenerator first = new SnowflakeIdGenerator(300L);
        SnowflakeIdGenerator second = new SnowflakeIdGenerator(301L);
        Set<Long> ids = new HashSet<>();
        for (int i = 0; i < 10_000; i++) {
            assertTrue(ids.add(first.nextId()));
            assertTrue(ids.add(second.nextId()));
        }
    }
}
