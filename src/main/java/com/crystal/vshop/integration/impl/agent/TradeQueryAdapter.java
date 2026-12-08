package com.crystal.vshop.integration.impl.agent;

import com.crystal.vshop.integration.agent.ITradeQueryAdapter;
import com.crystal.vshop.model.agent.AftersaleViewEntity;
import com.crystal.vshop.model.agent.CouponViewEntity;
import com.crystal.vshop.model.agent.DeliveryRecordViewEntity;
import com.crystal.vshop.model.agent.OrderViewEntity;
import com.crystal.vshop.model.agent.UserCouponViewEntity;
import com.crystal.vshop.repository.trade.IAftersaleRepository;
import com.crystal.vshop.repository.trade.ICouponRepository;
import com.crystal.vshop.repository.trade.IOrderRepository;
import com.crystal.vshop.model.trade.OrderModel;
import com.crystal.vshop.model.trade.AftersaleEntity;
import com.crystal.vshop.model.trade.CouponEntity;
import com.crystal.vshop.model.trade.DeliveryRecordEntity;
import com.crystal.vshop.model.trade.UserCouponEntity;
import com.crystal.vshop.model.trade.vo.UserCouponStatusEnumVO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 交易查询 Port 实现（agent 域客服工具 → trade 域repository）
 * <p>
 * 委托 trade 域repository 接口查询并转换为 agent 域视图对象；
 * 所有订单/售后查询强制 userId 归属校验——客服工具的数据权限边界。
 */
@Slf4j
@Component
public class TradeQueryAdapter implements ITradeQueryAdapter {

    @Resource
    private IOrderRepository orderRepository;

    @Resource
    private IAftersaleRepository aftersaleRepository;

    @Resource
    private ICouponRepository couponRepository;

    @Override
    public OrderViewEntity queryOrderByNoAndUser(String orderNo, String userId) {
        OrderModel order = orderRepository.queryByOrderNoAndUser(orderNo, userId);
        return null == order ? null : toOrderView(order);
    }

    @Override
    public List<OrderViewEntity> queryOrderPageByUser(String userId, int page, int size) {
        List<OrderModel> orders = orderRepository.queryPageByUser(userId, page, size);
        if (null == orders || orders.isEmpty()) {
            return Collections.emptyList();
        }
        return orders.stream().map(this::toOrderView).collect(Collectors.toList());
    }

    @Override
    public List<DeliveryRecordViewEntity> queryDeliveryRecords(String orderNo, String userId) {
        OrderModel order = orderRepository.queryByOrderNoAndUser(orderNo, userId);
        if (null == order) {
            return Collections.emptyList();
        }
        List<DeliveryRecordEntity> records = orderRepository.queryDeliveryRecords(order.getId());
        if (null == records || records.isEmpty()) {
            return Collections.emptyList();
        }
        return records.stream()
                .map(record -> DeliveryRecordViewEntity.builder()
                        .deliveryType(record.deliveryType() == null ? record.getDeliveryType() : record.deliveryType().getDesc())
                        .deliveryContent(record.getDeliveryContent())
                        .status(record.getStatus())
                        .deliverTime(record.getDeliverTime())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    public AftersaleViewEntity queryAftersaleByNoAndUser(String afterSaleNo, String userId) {
        AftersaleEntity aftersale = aftersaleRepository.queryByAfterSaleNo(afterSaleNo);
        if (null == aftersale || !Objects.equals(aftersale.getUserId(), userId)) {
            return null;
        }
        return toAftersaleView(aftersale);
    }

    @Override
    public List<AftersaleViewEntity> queryAftersaleListByUser(String userId, int limit) {
        List<AftersaleEntity> list = aftersaleRepository.queryByUserId(userId, limit);
        if (null == list || list.isEmpty()) {
            return Collections.emptyList();
        }
        return list.stream().map(this::toAftersaleView).collect(Collectors.toList());
    }

    @Override
    public List<UserCouponViewEntity> queryUserCoupons(String userId, String status, int limit) {
        UserCouponStatusEnumVO statusCode = parseCouponStatus(status);
        List<UserCouponEntity> list = couponRepository.queryByUser(userId, statusCode, limit);
        if (null == list || list.isEmpty()) {
            return Collections.emptyList();
        }
        return list.stream()
                .map(coupon -> UserCouponViewEntity.builder()
                        .couponName(coupon.getCouponName())
                        .deductAmount(coupon.getDeductAmount())
                        .minSpend(coupon.getMinSpend())
                        .statusDesc(coupon.getStatus() == null ? String.valueOf(coupon.getStatus()) : coupon.getStatus().getDesc())
                        .receiveTime(coupon.getReceiveTime())
                        .useTime(coupon.getUseTime())
                        .usedOrderNo(coupon.getUsedOrderNo())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    public List<CouponViewEntity> queryAvailableCoupons(int limit) {
        List<CouponEntity> list = couponRepository.queryAvailableCoupons(limit);
        if (null == list || list.isEmpty()) {
            return Collections.emptyList();
        }
        return list.stream()
                .map(coupon -> CouponViewEntity.builder()
                        .couponId(coupon.getId())
                        .couponName(coupon.getCouponName())
                        .deductAmount(coupon.getDeductAmount())
                        .minSpend(coupon.getMinSpend())
                        .validStart(coupon.getValidStart())
                        .validEnd(coupon.getValidEnd())
                        .remainingCount(coupon.getTotalCount() - coupon.getIssuedCount())
                        .build())
                .collect(Collectors.toList());
    }

    /** 订单模型 → 订单视图 */
    private OrderViewEntity toOrderView(OrderModel order) {
        List<OrderViewEntity.Item> items = (null == order.getItems() || order.getItems().isEmpty())
                ? Collections.emptyList()
                : order.getItems().stream()
                .map(item -> OrderViewEntity.Item.builder()
                        .skuName(item.getSkuName())
                        .unitPrice(item.getUnitPrice())
                        .count(item.getCount())
                        .payPrice(item.getPayPrice())
                        .build())
                .collect(Collectors.toList());
        return OrderViewEntity.builder()
                .orderNo(order.getOrderNo())
                .statusDesc(order.getStatus() == null ? "未知" : order.getStatus().getDesc())
                .productCount(order.getProductCount())
                .totalPrice(null == order.getAmount() ? null : order.getAmount().getTotalPrice())
                .discountPrice(null == order.getAmount() ? null : order.getAmount().getDiscountPrice())
                .payPrice(null == order.getAmount() ? null : order.getAmount().getPayPrice())
                .couponAmount(order.getCouponAmount())
                .payChannelCode(order.getPayChannelCode())
                .payMerchantOrderId(order.getPayMerchantOrderId())
                .payTime(order.getPayTime())
                .items(items)
                .build();
    }

    /** 售后对象 → 售后视图 */
    private AftersaleViewEntity toAftersaleView(AftersaleEntity aftersale) {
        return AftersaleViewEntity.builder()
                .afterSaleNo(aftersale.getAfterSaleNo())
                .orderNo(aftersale.getOrderNo())
                .statusDesc(aftersale.getStatus() == null ? "未知" : aftersale.getStatus().getDesc())
                .refundAmount(aftersale.getRefundAmount())
                .reason(aftersale.getReason())
                .failReason(aftersale.getFailReason())
                .refundTime(aftersale.getRefundTime())
                .build();
    }

    /** 券状态枚举名解析：null/空查全部；非法名抛异常由工具箱转为观察文本 */
    private UserCouponStatusEnumVO parseCouponStatus(String status) {
        if (null == status || status.isBlank()) {
            return null;
        }
        return UserCouponStatusEnumVO.valueOf(status.strip().toUpperCase());
    }

}
