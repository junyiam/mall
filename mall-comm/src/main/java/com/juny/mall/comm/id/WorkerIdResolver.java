package com.juny.mall.comm.id;

/**
 * workerId 解析器。
 * <p>
 * 解析优先级：
 * <ol>
 *   <li>系统属性 {@code mall.id.worker-id}</li>
 *   <li>环境变量 {@code WORKER_ID}（K8s Secret 或 Deployment 注入）</li>
 *   <li>K8s StatefulSet 的 {@code POD_NAME} 序号 + {@code baseWorkerId}</li>
 *   <li>解析失败返回 {@code baseWorkerId}</li>
 * </ol>
 * <p>
 * 各服务传入自己的 {@code baseWorkerId}，确保 workerId 全局唯一：
 * <pre>
 * mall-product-provider  → 100
 * mall-order-provider    → 200
 * mall-auth              → 300
 * mall-bff-admin         → 400
 * mall-user              → 500
 * </pre>
 * 新增服务前需向架构组申请未占用的百位段。
 */
public final class WorkerIdResolver {

    private static final long MAX_WORKER_ID = 1023L;

    private WorkerIdResolver() {
        throw new UnsupportedOperationException("utility class must not be instantiated");
    }

    /**
     * 按优先级解析 workerId。
     *
     * @param baseWorkerId 服务级基数，取值为 100 的整数倍
     * @return 解析出的 workerId，保证在 [0, 1023] 范围内
     */
    public static long resolve(long baseWorkerId) {
        if (baseWorkerId < 0 || baseWorkerId > MAX_WORKER_ID) {
            throw new IllegalArgumentException(
                    "baseWorkerId must be in [0, " + MAX_WORKER_ID + "], got " + baseWorkerId);
        }

        // ① 系统属性（与 application.yaml 的 mall.id.worker-id 配置键同名）
        String prop = System.getProperty("mall.id.worker-id");
        if (prop != null && !prop.isBlank()) {
            return parseAndValidate(prop.trim(), "system property mall.id.worker-id");
        }

        // ② 环境变量 WORKER_ID
        String env = System.getenv("WORKER_ID");
        if (env != null && !env.isBlank()) {
            return parseAndValidate(env.trim(), "env WORKER_ID");
        }

        // ③ K8s POD_NAME 序号 + 基数
        String podName = System.getenv("POD_NAME");
        if (podName != null && podName.contains("-")) {
            String suffix = podName.substring(podName.lastIndexOf('-') + 1);
            if (suffix.matches("\\d+")) {
                long ordinal = Long.parseLong(suffix);
                long resolved = baseWorkerId + ordinal;
                if (resolved > MAX_WORKER_ID) {
                    throw new IllegalStateException(
                            "resolved workerId " + resolved + " from POD_NAME "
                                    + podName + " exceeds max " + MAX_WORKER_ID);
                }
                return resolved;
            }
        }

        // ④ 兜底
        return baseWorkerId;
    }

    private static long parseAndValidate(String value, String source) {
        long id;
        try {
            id = Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw new IllegalStateException(
                    "invalid workerId from " + source + ": " + value, e);
        }
        if (id < 0 || id > MAX_WORKER_ID) {
            throw new IllegalStateException(
                    "workerId from " + source + " out of range [0," + MAX_WORKER_ID
                            + "]: " + id);
        }
        return id;
    }
}