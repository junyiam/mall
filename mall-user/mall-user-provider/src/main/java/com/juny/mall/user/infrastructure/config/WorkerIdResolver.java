package com.juny.mall.user.infrastructure.config;


/**
 *
 * Created by jun.Y on 2026/12/13
 */
public class WorkerIdResolver {

    private WorkerIdResolver() {
    }

    /**
     * mall-user 的 workerId 基数为 500，允许 100 个实例（500~599）。
     * 优先级：WORKER_ID 环境变量 > POD_NAME 序号 + 基数。
     */
    public static long resolve(long baseWorkerId) {
        String env = System.getenv("WORKER_ID");
        if (env != null && !env.isBlank()) {
            return Long.parseLong(env.trim());
        }
        String podName = System.getenv("POD_NAME");
        if (podName != null && podName.contains("-")) {
            String suffix = podName.substring(podName.lastIndexOf('-' ) + 1);
            if (suffix.matches("\\d+")) {
                return baseWorkerId + Long.parseLong(suffix);
            }
        }
        return baseWorkerId;
    }
}