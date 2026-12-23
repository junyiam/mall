package com.juny.mall.product.infrastructure.rpc.client;


import com.juny.mall.comm.auth.AuthConstants;
import com.juny.mall.comm.exception.SystemException;
import com.juny.mall.inventory.api.InventoryApi;
import com.juny.mall.inventory.api.dto.request.GetSnapshotRequest;
import com.juny.mall.inventory.api.dto.request.InitializeStockRequest;
import com.juny.mall.inventory.api.dto.response.InventorySnapshotResponse;
import com.juny.mall.product.api.enums.ProductErrorCode;
import com.juny.mall.product.application.port.InventoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboReference;
import org.apache.dubbo.rpc.RpcContext;
import org.apache.dubbo.rpc.RpcException;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

/**
 * 库存中心 Dubbo 客户端。
 * <p>
 * 商品服务调用库存中心只做两件事：
 * <ul>
 *   <li>{@link #initializeStock}：商品创建 SKU 后初始化库存</li>
 *   <li>{@link #getSnapshot}：商品详情页展示可用库存</li>
 * </ul>
 * 锁定、释放、确认由订单服务调用，商品服务不涉及。
 * <p>
 * <b>异常处理策略</b>：
 * <ul>
 *   <li>下游返回 {@code INVENTORY_ALREADY_INITIALIZED}（207004）视为幂等成功，
 *       {@code initializeStock} 不抛异常——重复初始化是合法场景</li>
 *   <li>Dubbo 超时 → {@code SystemException(INVENTORY_SERVICE_TIMEOUT, 402001)}</li>
 *   <li>Dubbo 无 Provider / 网络错误 → {@code SystemException(INVENTORY_SERVICE_UNAVAILABLE, 402003)}</li>
 *   <li>{@code getSnapshot} 失败降级返回全 0，不影响商品详情展示</li>
 * </ul>
 * <p>
 * Created by jun.Y on 2026/12/18
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InventoryApiClient implements InventoryPort {

    /**
     * 库存已初始化的业务错误码，来自 InventoryErrorCode.INVENTORY_ALREADY_INITIALIZED
     */
    private static final String ERROR_CODE_ALREADY_INITIALIZED = "207004";

    @DubboReference(version = "1.0.0", timeout = 2000, retries = 0,
            cluster = "failfast", check = false)
    private InventoryApi inventoryApi;

    /**
     * 初始化 SKU 库存。
     * <p>
     * 同一 {@code skuId + warehouseId} 已存在时，下游返回 207004，
     * 本方法视为幂等成功，不抛异常。
     *
     * @param skuId        SKU ID
     * @param initialStock 初始可售库存，0 表示初始无库存
     * @param warehouseId  仓库ID，商品服务创建 SKU 时传 0L 表示默认仓
     * @throws SystemException 库存服务超时（402001）或不可用（402003）
     */
    @Override
    public void initializeStock(Long skuId, int initialStock, Long warehouseId) {
        try {
            inventoryApi.initializeStock(
                    new InitializeStockRequest(skuId, initialStock, warehouseId));
            log.info("inventory initialized, skuId={}, stock={}, warehouseId={}",
                    skuId, initialStock, warehouseId);
        } catch (RpcException e) {
            // 下游返回业务错误时，从 attachment 读取错误码
            String remoteCode = RpcContext.getServerContext()
                    .getAttachment(AuthConstants.ATTACHMENT_ERROR_CODE);

            // 207004 库存已初始化：幂等成功，不抛异常
            if (ERROR_CODE_ALREADY_INITIALIZED.equals(remoteCode)) {
                log.info("inventory already initialized, skuId={}, warehouseId={}",
                        skuId, warehouseId);
                return;
            }

            log.error("inventory initializeStock failed, skuId={}, warehouseId={}, "
                            + "remoteCode={}, traceId={}",
                    skuId, warehouseId, remoteCode,
                    MDC.get(AuthConstants.MDC_TRACE_ID), e);

            if (e.isTimeout()) {
                throw new SystemException(ProductErrorCode.INVENTORY_SERVICE_TIMEOUT, e);
            }
            throw new SystemException(ProductErrorCode.INVENTORY_SERVICE_UNAVAILABLE, e);
        } finally {
            RpcContext.removeClientAttachment();
            RpcContext.removeServerContext();
        }
    }

    /**
     * 查询 SKU 库存快照。
     * <p>
     * 下游的 {@code InventoryQueryAppService.getSnapshot} 在库存记录不存在时
     * 返回全 0 的响应，不抛异常。所以本方法只会在框架层失败（超时、无 Provider）时
     * 进入 catch，降级返回全 0——商品详情页显示"无货"而非报错，用户体验优于报错。
     *
     * @param skuId       SKU ID
     * @param warehouseId 仓库ID
     * @return 库存快照，失败时返回全 0
     */
    @Override
    public InventorySnapshotResponse getSnapshot(Long skuId, Long warehouseId) {
        try {
            InventorySnapshotResponse response = inventoryApi.getSnapshot(
                    new GetSnapshotRequest(skuId, warehouseId));
            return response != null
                    ? response
                    : new InventorySnapshotResponse(skuId, warehouseId == null ? 0L : warehouseId, 0, 0, 0);
        } catch (RpcException e) {
            log.warn("inventory getSnapshot failed, skuId={}, warehouseId={}, traceId={}",
                    skuId, warehouseId, MDC.get(AuthConstants.MDC_TRACE_ID), e);
            // 降级返回全 0，商品详情页显示"无货"而非报错
            return new InventorySnapshotResponse(skuId, warehouseId == null ? 0L : warehouseId, 0, 0, 0);
        } finally {
            RpcContext.removeClientAttachment();
            RpcContext.removeServerContext();
        }
    }
}