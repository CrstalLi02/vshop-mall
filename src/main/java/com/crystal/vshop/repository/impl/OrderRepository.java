package com.crystal.vshop.repository.impl;

import com.crystal.vshop.repository.trade.IOrderRepository;
import com.crystal.vshop.model.trade.OrderModel;
import com.crystal.vshop.model.trade.DeliveryRecordEntity;
import com.crystal.vshop.model.trade.OrderItemEntity;
import com.crystal.vshop.model.trade.OrderLogEntity;
import com.crystal.vshop.model.trade.vo.OrderAmountVO;
import com.crystal.vshop.model.trade.vo.OrderStatusEnumVO;
import com.crystal.vshop.mapper.ProductSkuMapper;
import com.crystal.vshop.mapper.TradeOrderMapper;
import com.crystal.vshop.mapper.TradeOrderItemMapper;
import com.crystal.vshop.mapper.TradeOrderLogMapper;
import com.crystal.vshop.mapper.TradeDeliveryMapper;
import com.crystal.vshop.entity.TradeDeliveryPO;
import com.crystal.vshop.entity.TradeOrderItemPO;
import com.crystal.vshop.entity.TradeOrderLogPO;
import com.crystal.vshop.entity.TradeOrderPO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 订单repository 实现（PO ↔ Entity 手写 builder 转换）
 * <p>
 * 落单事务边界收口在 saveOrder：订单 + 子单 + DB 权威扣库存原子完成，
 * 权威扣减失败抛异常整体回滚（防超卖兜底）。
 */
@Slf4j
@Repository
public class OrderRepository implements IOrderRepository {

    @Resource
    private TradeOrderMapper tradeOrderMapper;

    @Resource
    private TradeOrderItemMapper tradeOrderItemMapper;

    @Resource
    private TradeOrderLogMapper tradeOrderLogMapper;

    @Resource
    private TradeDeliveryMapper tradeDeliveryMapper;

    @Resource
    private ProductSkuMapper productSkuMapper;

    @Resource
    private com.crystal.vshop.mapper.UserMapper userMapper;

    @Resource
    private com.crystal.vshop.mapper.ProductMapper productMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveOrder(OrderModel order) {
        OrderAmountVO amount = order.getAmount();
        TradeOrderPO orderPO = TradeOrderPO.builder()
                .orderNo(order.getOrderNo())
                .userId(order.getUserId())
                .status(order.getStatus().getCode())
                .productCount(order.getProductCount())
                .totalPrice(amount.getTotalPrice())
                .discountPrice(amount.getDiscountPrice())
                .couponId(order.getCouponId())
                .couponAmount(order.getCouponAmount() == null ? 0 : order.getCouponAmount())
                .payPrice(amount.getPayPrice())
                .deliveryType(order.getDeliveryType())
                .receiverName(order.getReceiverName())
                .receiverPhone(order.getReceiverPhone())
                .receiverAddress(order.getReceiverAddress())
                .receiverEmail(order.getReceiverEmail())
                .remark(order.getRemark())
                .build();
        tradeOrderMapper.insert(orderPO);

        for (OrderItemEntity item : order.getItems()) {
            tradeOrderItemMapper.insert(TradeOrderItemPO.builder()
                    .orderId(orderPO.getId())
                    .skuId(item.getSkuId())
                    .skuName(item.getSkuName())
                    .count(item.getCount())
                    .unitPrice(item.getUnitPrice())
                    .discountPrice(item.getDiscountPrice())
                    .payPrice(item.getPayPrice())
                    .extJson(item.getExtJson())
                    .build());
        }

        // DB 权威扣库存（条件更新防超卖），失败抛异常整体回滚
        int deducted = 0;
        for (OrderItemEntity item : order.getItems()) {
            deducted += productSkuMapper.deductStock(item.getSkuId(), item.getCount());
        }
        if (deducted < order.getItems().size()) {
            throw new IllegalStateException("库存不足，落单回滚. orderNo=" + order.getOrderNo());
        }
        return orderPO.getId();
    }

    @Override
    public OrderModel queryByOrderNo(String orderNo) {
        return toModel(tradeOrderMapper.queryByOrderNo(orderNo));
    }

    @Override
    public OrderModel queryByOrderNoAndUser(String orderNo, String userId) {
        TradeOrderPO orderPO = tradeOrderMapper.queryByOrderNo(orderNo);
        if (orderPO == null || !orderPO.getUserId().equals(userId)) {
            return null;
        }
        return toModel(orderPO);
    }

    @Override
    public List<OrderModel> queryPageByUser(String userId, int page, int size) {
        return tradeOrderMapper.queryPageByUser(userId, (page - 1) * size, size).stream()
                .map(this::toModel)
                .toList();
    }

    @Override
    public List<OrderModel> queryPageAll(int page, int size, String keyword, String status, String beginTime, String endTime) {
        return tradeOrderMapper.queryPageAll((page - 1) * size, size, keyword, status, beginTime, endTime).stream()
                .map(this::toModel)
                .toList();
    }

    @Override
    public long countPageAll(String keyword, String status, String beginTime, String endTime) {
        return tradeOrderMapper.countPageAll(keyword, status, beginTime, endTime);
    }

    /**
     * 经营统计原始模型（跨域只读：订单/子单 + 用户数 + 商品数，均由各自 DAO 模型 SQL 承载）
     */
    @Override
    public java.util.Map<String, Object> statistics(String startDate, int topSkuLimit) {
        java.util.Map<String, Object> result = new java.util.HashMap<>();
        result.put("statsTotal", tradeOrderMapper.statsTotal());
        result.put("statsToday", tradeOrderMapper.statsToday());
        result.put("dailyPay", tradeOrderMapper.statsDailyPay(startDate));
        result.put("dailyCreated", tradeOrderMapper.statsDailyCreated(startDate));
        result.put("statusDist", tradeOrderMapper.statsStatusDist());
        result.put("topSku", tradeOrderItemMapper.statsTopSku(topSkuLimit));
        result.put("userCount", userMapper.countUsers());
        result.put("productCount", productMapper.countAllProducts(null, null, null));
        return result;
    }

    @Override
    public java.util.List<java.util.Map<String, Object>> statusCounts(String beginTime, String endTime) {
        return tradeOrderMapper.statusCountByRange(
                beginTime == null || beginTime.isBlank() ? null : beginTime.trim(),
                endTime == null || endTime.isBlank() ? null : endTime.trim());
    }

    @Override
    public boolean updateStatus(String orderNo, OrderStatusEnumVO expectStatus, OrderStatusEnumVO targetStatus, java.util.Date eventTime) {
        return tradeOrderMapper.updateStatus(orderNo, expectStatus.getCode(), targetStatus.getCode(), eventTime) == 1;
    }

    @Override
    public void updatePayInfo(String orderNo, String channelCode, String payMerchantOrderId, java.util.Date payTime) {
        tradeOrderMapper.updatePayInfo(orderNo, channelCode, payMerchantOrderId, payTime);
    }

    @Override
    public void saveOrderLog(OrderLogEntity logEntity) {
        tradeOrderLogMapper.insert(TradeOrderLogPO.builder()
                .orderId(logEntity.getOrderId())
                .fromStatus(logEntity.getFromStatus())
                .toStatus(logEntity.getToStatus())
                .operator(logEntity.getOperator())
                .event(logEntity.getEvent())
                .createTime(logEntity.getCreateTime())
                .build());
    }

    @Override
    public void saveDeliveryRecord(DeliveryRecordEntity record) {
        tradeDeliveryMapper.insert(TradeDeliveryPO.builder()
                .orderId(record.getOrderId())
                .deliveryType(record.getDeliveryType())
                .deliveryContent(record.getDeliveryContent())
                .status(record.getStatus())
                .deliverTime(record.getDeliverTime())
                .build());
    }

    @Override
    public List<DeliveryRecordEntity> queryDeliveryRecords(Long orderId) {
        return tradeDeliveryMapper.queryByOrderId(orderId).stream()
                .map(po -> DeliveryRecordEntity.builder()
                        .id(po.getId())
                        .orderId(po.getOrderId())
                        .deliveryType(po.getDeliveryType())
                        .deliveryContent(po.getDeliveryContent())
                        .status(po.getStatus())
                        .deliverTime(po.getDeliverTime())
                        .build())
                .toList();
    }

    @Override
    public List<OrderModel> queryTimeoutUnpaidOrderList(int timeoutMinutes, int limit) {
        return tradeOrderMapper.queryTimeoutUnpaidOrderList(timeoutMinutes, limit).stream()
                .map(this::toModel)
                .toList();
    }

    @Override
    public List<OrderModel> queryPaidUnDeliveredOrderList(int limit) {
        return tradeOrderMapper.queryPaidUnDeliveredOrderList(limit).stream()
                .map(this::toModel)
                .toList();
    }

    // ---------------- 内部转换 ----------------

    private OrderModel toModel(TradeOrderPO orderPO) {
        if (orderPO == null) {
            return null;
        }
        List<OrderItemEntity> items = tradeOrderItemMapper.queryByOrderId(orderPO.getId()).stream()
                .map(itemPO -> OrderItemEntity.builder()
                        .skuId(itemPO.getSkuId())
                        .skuName(itemPO.getSkuName())
                        .count(itemPO.getCount())
                        .unitPrice(itemPO.getUnitPrice())
                        .discountPrice(itemPO.getDiscountPrice())
                        .payPrice(itemPO.getPayPrice())
                        .extJson(itemPO.getExtJson())
                        .build())
                .toList();
        fillProductNames(items);

        return OrderModel.builder()
                .id(orderPO.getId())
                .orderNo(orderPO.getOrderNo())
                .userId(orderPO.getUserId())
                .status(OrderStatusEnumVO.valueOfCode(orderPO.getStatus()))
                .productCount(orderPO.getProductCount())
                .amount(OrderAmountVO.builder()
                        .totalPrice(orderPO.getTotalPrice())
                        .discountPrice(orderPO.getDiscountPrice())
                        .payPrice(orderPO.getPayPrice())
                        .couponId(orderPO.getCouponId())
                        .couponAmount(orderPO.getCouponAmount())
                        .build())
                .couponId(orderPO.getCouponId())
                .couponAmount(orderPO.getCouponAmount())
                .payChannelCode(orderPO.getPayChannelCode())
                .payMerchantOrderId(orderPO.getPayMerchantOrderId())
                .payTime(orderPO.getPayTime())
                .deliveryType(orderPO.getDeliveryType())
                .receiverName(orderPO.getReceiverName())
                .receiverPhone(orderPO.getReceiverPhone())
                .receiverAddress(orderPO.getReceiverAddress())
                .receiverEmail(orderPO.getReceiverEmail())
                .deliveryTime(orderPO.getDeliveryTime())
                .closeTime(orderPO.getCloseTime())
                .remark(orderPO.getRemark())
                .items(items)
                .build();
    }

    /**
     * 子单回填所属商品名称（订单列表/详情展示「PDF 版」等规格名对应的具体商品）。
     * SKU 快照不含商品名，按 skuId → sku.productId → product.productName 链路补齐；
     * 同订单多子单按 productId 去重查询，避免 N+1；查询失败静默降级（不影响订单主流程）。
     */
    private void fillProductNames(List<OrderItemEntity> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        try {
            java.util.Map<Long, String> productNameCache = new java.util.HashMap<>();
            for (OrderItemEntity item : items) {
                if (item.getSkuId() == null) {
                    continue;
                }
                String productName = productNameCache.computeIfAbsent(item.getSkuId(), skuId -> {
                    com.crystal.vshop.entity.ProductSkuPO skuPO = productSkuMapper.queryById(skuId);
                    if (skuPO == null || skuPO.getProductId() == null) {
                        return null;
                    }
                    com.crystal.vshop.entity.ProductPO productPO = productMapper.queryById(skuPO.getProductId());
                    return productPO == null ? null : productPO.getProductName();
                });
                if (productName != null) {
                    item.setProductName(productName);
                }
            }
        } catch (Exception e) {
            log.warn("订单子单回填商品名称失败（降级为仅 SKU 名）", e);
        }
    }

}
