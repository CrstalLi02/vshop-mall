package com.crystal.vshop.service.flow;

import com.crystal.vshop.model.payment.NotifyResultEntity;
import com.crystal.vshop.model.payment.PayNotifyCommandEntity;

/**
 * 支付回调流程服务接口（免登录入口）
 */
public interface IPayNotifyFlowService {

    /**
     * 渠道回调：留痕落库 → 验签解析 → 支付单幂等流转 → 订单流转 → 触发发货；
     * 失败落重试任务（定时任务指数退避重试），异常继续抛出由渠道侧重试兜底
     */
    NotifyResultEntity payNotify(PayNotifyCommandEntity command);

    /**
     * 定时任务入口：扫描待重试通知任务（WAITING 且到达 next_retry_time）重新执行回调树；
     * 单条失败指数退避（1/2/4/8/16 分钟），超过上限标记失败放弃
     */
    void retryWaitingNotifyTasks();

    /**
     * 主动查询确认支付（回调不可达场景：沙箱联调/漏回调补偿）：
     * 渠道查单结果（已验真，免验签）直接驱动回调树后半段——支付单幂等流转 → 订单流转 → 发货
     */
    NotifyResultEntity confirmPaySuccessFromQuery(String channelCode, NotifyResultEntity queryResult);

}
