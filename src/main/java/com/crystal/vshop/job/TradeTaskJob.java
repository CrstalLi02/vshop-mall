package com.crystal.vshop.job;

import cn.bugstack.wrench.task.job.model.TaskScheduleVO;
import cn.bugstack.wrench.task.job.provider.ITaskDataProvider;
import com.crystal.vshop.service.flow.trade.task.TradeTaskFlowService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 交易定时任务（wrench task-job controller 层作业）
 * <p>
 * 本类只做任务声明与调度装配（任务清单/cron/参数），实际业务逻辑收口在
 * flow 层 TradeTaskFlowService（扫描 + 逐单补偿编排）。
 * <p>
 * 任务 1 超时关单：扫描超时未支付订单，复用取消订单流程（状态断言 + Redis/DB 库存回补）；
 * 任务 2 发货补偿：扫描已支付未发货订单，重触发发货树（发货幂等可重入），
 *           兜底 MQ 丢失 / 支付回调同步发货失败 / 消费异常场景；
 * 任务 3 支付通知重试：扫描处理失败的留痕回调（pay_notify_task），指数退避重试回调树，
 *           兜底渠道回调丢失（网络抖动/验签暂态失败）且渠道侧不再重发的场景。
 */
@Slf4j
@Component
public class TradeTaskJob implements ITaskDataProvider {

    /** 超时未支付订单自动关单 */
    private static final long TASK_ID_ORDER_TIMEOUT_CANCEL = 1L;

    /** 已支付未发货订单补偿发货 */
    private static final long TASK_ID_DELIVERY_COMPENSATE = 2L;

    /** 支付通知留痕重试（回调树重放） */
    private static final long TASK_ID_PAY_NOTIFY_RETRY = 3L;

    @Resource
    private TradeTaskFlowService tradeTaskFlowService;

    @Value("${trade.job.order-timeout-cancel-cron:0 */5 * * * ?}")
    private String orderTimeoutCancelCron;

    @Value("${trade.job.order-timeout-minutes:30}")
    private int orderTimeoutMinutes;

    @Value("${trade.job.delivery-compensate-cron:0 */2 * * * ?}")
    private String deliveryCompensateCron;

    @Value("${trade.job.pay-notify-retry-cron:30 */1 * * * ?}")
    private String payNotifyRetryCron;

    @Override
    public List<TaskScheduleVO> queryAllValidTaskSchedule() {
        List<TaskScheduleVO> tasks = new ArrayList<>();

        TaskScheduleVO timeoutCancel = new TaskScheduleVO();
        timeoutCancel.setId(TASK_ID_ORDER_TIMEOUT_CANCEL);
        timeoutCancel.setDescription("超时未支付订单自动关单（库存回补一致性兜底）");
        timeoutCancel.setCronExpression(orderTimeoutCancelCron);
        timeoutCancel.setTaskParam(String.valueOf(orderTimeoutMinutes));
        timeoutCancel.setTaskLogic(() -> tradeTaskFlowService.execOrderTimeoutCancel(orderTimeoutMinutes));
        tasks.add(timeoutCancel);

        TaskScheduleVO deliveryCompensate = new TaskScheduleVO();
        deliveryCompensate.setId(TASK_ID_DELIVERY_COMPENSATE);
        deliveryCompensate.setDescription("已支付未发货订单补偿发货（MQ 丢失/发货失败一致性兜底）");
        deliveryCompensate.setCronExpression(deliveryCompensateCron);
        deliveryCompensate.setTaskLogic(tradeTaskFlowService::execDeliveryCompensate);
        tasks.add(deliveryCompensate);

        TaskScheduleVO payNotifyRetry = new TaskScheduleVO();
        payNotifyRetry.setId(TASK_ID_PAY_NOTIFY_RETRY);
        payNotifyRetry.setDescription("支付通知留痕重试（回调处理失败指数退避重放回调树）");
        payNotifyRetry.setCronExpression(payNotifyRetryCron);
        payNotifyRetry.setTaskLogic(tradeTaskFlowService::execPayNotifyRetry);
        tasks.add(payNotifyRetry);

        return tasks;
    }

    @Override
    public List<Long> queryAllInvalidTaskScheduleIds() {
        // 任务配置静态内置于本作业，不存在失效任务
        return List.of();
    }

}
