package com.crystal.vshop.service.flow.trade.task;

import com.crystal.vshop.service.flow.IDeliveryFlowService;
import com.crystal.vshop.service.flow.IPayNotifyFlowService;
import com.crystal.vshop.service.flow.ITradeOrderFlowService;
import com.crystal.vshop.model.trade.OrderModel;
import com.crystal.vshop.model.trade.DeliveryCommandEntity;
import com.crystal.vshop.service.trade.IOrderService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 交易定时任务编排服务（案例层收口业务逻辑，controller 层 job 只做任务声明与调度）
 * <p>
 * 三大一致性兜底任务的实际执行逻辑：
 * 任务 1 超时关单：扫描超时未支付订单，复用取消订单流程（状态断言 + Redis/DB 库存回补）；
 * 任务 2 发货补偿：扫描已支付未发货订单，重触发发货树（发货幂等可重入），
 *           兜底 MQ 丢失 / 支付回调同步发货失败 / 消费异常场景；
 * 任务 3 支付通知重试：扫描处理失败的留痕回调（pay_notify_task），指数退避重试回调树，
 *           兜底渠道回调丢失（网络抖动/验签暂态失败）且渠道侧不再重发的场景。
 */
@Slf4j
@Service
public class TradeTaskFlowService {

    private static final int SCAN_LIMIT = 100;

    @Resource
    private IOrderService orderService;

    @Resource
    private ITradeOrderFlowService tradeOrderFlowService;

    @Resource
    private IDeliveryFlowService deliveryFlowService;

    @Resource
    private IPayNotifyFlowService payNotifyFlowService;

    /**
     * 超时关单：复用取消订单流程（本人语义传订单归属 userId，业务模型状态断言挡非待支付单）
     */
    public void execOrderTimeoutCancel(int timeoutMinutes) {
        List<OrderModel> orders = orderService.queryTimeoutUnpaidOrderList(timeoutMinutes);
        if (orders.isEmpty()) {
            return;
        }
        log.info("定时任务-超时关单扫描. timeoutMinutes={} count={}", timeoutMinutes, orders.size());
        int closed = 0;
        for (OrderModel order : orders) {
            try {
                tradeOrderFlowService.cancelOrder(order.getOrderNo(), order.getUserId());
                closed++;
            } catch (Exception e) {
                log.error("定时任务-超时关单失败（下轮重试）. orderNo={}", order.getOrderNo(), e);
            }
        }
        log.info("定时任务-超时关单完成. scanned={} closed={}", orders.size(), closed);
    }

    /**
     * 发货补偿：重触发发货树（LoadOrderNode PAID 断言 + 发货幂等挡重复出码）
     */
    public void execDeliveryCompensate() {
        List<OrderModel> orders = orderService.queryPaidUnDeliveredOrderList(SCAN_LIMIT);
        if (orders.isEmpty()) {
            return;
        }
        log.info("定时任务-发货补偿扫描. count={}", orders.size());
        int delivered = 0;
        for (OrderModel order : orders) {
            try {
                deliveryFlowService.deliver(DeliveryCommandEntity.builder().orderNo(order.getOrderNo()).build());
                delivered++;
            } catch (Exception e) {
                log.error("定时任务-补偿发货失败（下轮重试）. orderNo={}", order.getOrderNo(), e);
            }
        }
        log.info("定时任务-发货补偿完成. scanned={} delivered={}", orders.size(), delivered);
    }

    /**
     * 支付通知重试：扫描 pay_notify_task 待重试记录，重放回调树（留痕/重试编排收口在flow 层）
     */
    public void execPayNotifyRetry() {
        payNotifyFlowService.retryWaitingNotifyTasks();
    }

}
