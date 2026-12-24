package com.juny.mall.order.provider.infrastructure.rpc.client;


import com.juny.mall.comm.auth.AuthConstants;
import com.juny.mall.comm.exception.BizException;
import com.juny.mall.comm.exception.SystemException;
import com.juny.mall.order.provider.application.port.ProductQueryPort;
import com.juny.mall.order.provider.exception.OrderErrorCode;
import com.juny.mall.product.api.ProductApi;
import com.juny.mall.product.api.dto.request.GetSkuRequest;
import com.juny.mall.product.api.dto.response.SkuDetailResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboReference;
import org.apache.dubbo.rpc.RpcContext;
import org.apache.dubbo.rpc.RpcException;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 商品查询 Dubbo 客户端。
 * <p>
 * 调用 mall-product 的 {@code getProduct}（按 productId）无法直接按 skuId 查——
 * 需要 mall-product-api 提供 {@code getSku} 接口。
 * <p>
 * Created by jun.Y on 2026/12/24
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProductQueryApiClient implements ProductQueryPort {

    @DubboReference(version = "1.0.0", timeout = 1500, retries = 1,
            check = false)
    private ProductApi productApi;

    @Override
    public ProductSkuSnapshot getSku(Long skuId) {
        if (skuId == null || skuId <= 0) {
            throw new BizException(OrderErrorCode.ORDER_PARAM_INVALID);
        }
        try {
            SkuDetailResponse sku = productApi.getSku(new GetSkuRequest(skuId));
            if (sku == null) {
                log.info("sku not found, skuId={}", skuId);
                return null;
            }
            return toSnapshot(sku);
        } catch (RpcException e) {
            log.error("product getSku failed, skuId={}, traceId={}",
                    skuId, MDC.get(AuthConstants.MDC_TRACE_ID), e);

            String remoteCode = RpcContext.getServerContext()
                    .getAttachment(AuthConstants.ATTACHMENT_ERROR_CODE);
            if (remoteCode != null) {
                log.warn("product getSku returned business error code={}, skuId={}",
                        remoteCode, skuId);
            }
            if (e.isTimeout()) {
                throw new SystemException(
                        OrderErrorCode.PRODUCT_SERVICE_TIMEOUT, e);
            }
            throw new SystemException(
                    OrderErrorCode.PRODUCT_SERVICE_UNAVAILABLE, e);
        } catch (BizException | SystemException e) {
            throw e;
        } catch (Exception e) {
            log.error("product getSku unexpected error, skuId={}", skuId, e);
            throw new SystemException(
                    OrderErrorCode.PRODUCT_SERVICE_UNAVAILABLE, e);
        } finally {
            RpcContext.removeClientAttachment();
            RpcContext.removeServerContext();
        }
    }

    /**
     * 防腐层翻译：{@code mall-product-api} 的 {@code SkuDetailResponse}
     * → 订单域的 {@code ProductSkuSnapshot}。
     * <p>
     * 字段翻译：
     * <ul>
     *   <li>{@code skuId}/{@code skuName}/{@code skuImage}/{@code price} 直接映射</li>
     *   <li>{@code attributes} 为 null 时归一化为空 Map</li>
     *   <li>{@code marketPrice} 和 {@code status} 不进入快照——
     *       订单明细只需要销售价和展示信息，划线价和状态不是订单快照的必需字段</li>
     * </ul>
     */
    private ProductSkuSnapshot toSnapshot(SkuDetailResponse sku) {
        Map<String, String> attrs = sku.attributes() == null
                ? Map.of() : sku.attributes();
        return new ProductSkuSnapshot(
                sku.skuId(),
                sku.skuName(),
                sku.skuImage(),
                attrs,
                sku.price());
    }
}
