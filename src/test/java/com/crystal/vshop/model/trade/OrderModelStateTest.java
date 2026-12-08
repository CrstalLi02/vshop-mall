package com.crystal.vshop.model.trade;

import com.crystal.vshop.model.trade.vo.OrderStatusEnumVO;
import com.crystal.vshop.common.exception.AppException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 订单业务模型状态机单测（纯业务，不依赖 Spring）
 * <p>
 * 覆盖：支付幂等、取消后支付拒绝、发货幂等、取消非法状态拒绝。
 */
class OrderModelStateTest {

    private OrderModel order(OrderStatusEnumVO status) {
        return OrderModel.builder()
                .orderNo("T-TEST-001")
                .userId("u1")
                .status(status)
                .build();
    }

    @Test
    @DisplayName("CREATED → PAID：首次流转生效")
    void pay_firstTime_changed() {
        assertTrue(order(OrderStatusEnumVO.CREATED).pay("mock", "T-TEST-001", "u1"));
    }

    @Test
    @DisplayName("重复回调支付：幂等跳过返回 false")
    void pay_repeat_idempotent() {
        OrderModel o = order(OrderStatusEnumVO.CREATED);
        assertTrue(o.pay("mock", "T-TEST-001", "u1"));
        assertFalse(o.pay("mock", "T-TEST-001", "u1"));
        assertEquals(OrderStatusEnumVO.PAID, o.getStatus());
    }

    @Test
    @DisplayName("已发货订单重复支付回调：幂等跳过")
    void pay_afterDelivered_idempotent() {
        assertFalse(order(OrderStatusEnumVO.DELIVERED).pay("mock", "T-TEST-001", "u1"));
        assertFalse(order(OrderStatusEnumVO.COMPLETED).pay("mock", "T-TEST-001", "u1"));
    }

    @Test
    @DisplayName("CANCELED 订单支付：抛 2103 状态错误")
    void pay_afterCanceled_throws() {
        assertThrows(AppException.class, () -> order(OrderStatusEnumVO.CANCELED).pay("mock", "T-TEST-001", "u1"));
    }

    @Test
    @DisplayName("PAID → DELIVERED：发货流转生效；重复发货幂等")
    void deliver_stateMachine() {
        OrderModel o = order(OrderStatusEnumVO.CREATED);
        o.pay("mock", "T-TEST-001", "u1");
        assertTrue(o.deliver());
        assertFalse(o.deliver());
        assertEquals(OrderStatusEnumVO.DELIVERED, o.getStatus());
    }

    @Test
    @DisplayName("PAID 订单取消：抛 2103（仅 CREATED 可取消）")
    void cancel_afterPaid_throws() {
        OrderModel o = order(OrderStatusEnumVO.CREATED);
        o.pay("mock", "T-TEST-001", "u1");
        assertThrows(AppException.class, () -> o.cancel("u1"));
    }

    @Test
    @DisplayName("CREATED → CANCELED：取消流转生效")
    void cancel_firstTime_changed() {
        OrderModel o = order(OrderStatusEnumVO.CREATED);
        assertTrue(o.cancel("u1"));
        assertEquals(OrderStatusEnumVO.CANCELED, o.getStatus());
    }

}
