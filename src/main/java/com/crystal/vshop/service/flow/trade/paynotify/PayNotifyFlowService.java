package com.crystal.vshop.service.flow.trade.paynotify;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import com.crystal.vshop.service.flow.IPayNotifyFlowService;
import com.crystal.vshop.service.flow.trade.paynotify.factory.DefaultPayNotifyFlowFactory;
import com.crystal.vshop.repository.payment.IPayNotifyTaskRepository;
import com.crystal.vshop.model.payment.NotifyResultEntity;
import com.crystal.vshop.model.payment.PayNotifyCommandEntity;
import com.crystal.vshop.model.payment.PayNotifyTaskEntity;
import com.crystal.vshop.common.exception.AppException;
import com.alibaba.fastjson.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 支付回调流程服务实现（wrench 策略树驱动 + 留痕/重试编排）
 * <p>
 * 编排职责：每次回调先落 pay_notify_task 留痕（WAITING），回调树执行成功闭环 SUCCESS；
 * 失败按指数退避（1/2/4/8/16 分钟）安排重试，超过上限标记失败放弃（人工介入）。
 * 重试复用同一回调树，验签幂等/状态机幂等/发货幂等三重保障下重放安全；
 * AppException 原样抛出由 Trigger 统一收口（渠道侧重试机制额外兜底）。
 */
@Slf4j
@Service
public class PayNotifyFlowService implements IPayNotifyFlowService {

    /** 重试退避基数（分钟）：2^retryCount 分钟，最大 16 分钟 */
    private static final long RETRY_BACKOFF_BASE_MINUTES = 1L;

    @Resource
    private DefaultPayNotifyFlowFactory payNotifyFlowFactory;

    @Resource
    private IPayNotifyTaskRepository payNotifyTaskRepository;

    @Resource(name = "payNotifyUpdatePayOrderNode")
    private com.crystal.vshop.service.flow.trade.paynotify.node.UpdatePayOrderNode updatePayOrderNode;

    @Value("${trade.pay.notify-retry-max:5}")
    private int retryMax;

    @Value("${trade.pay.notify-retry-scan-limit:50}")
    private int retryScanLimit;

    @Override
    public NotifyResultEntity payNotify(PayNotifyCommandEntity command) {
        // 留痕落库（WAITING），成功闭环，失败由定时任务重试
        PayNotifyTaskEntity task = payNotifyTaskRepository.save(PayNotifyTaskEntity.builder()
                .channelCode(command.getChannelCode())
                .payload(command.getPayload())
                .headers(command.getHeaders() == null ? null : JSON.toJSONString(command.getHeaders()))
                .build());
        log.info("支付回调留痕完成. taskId={} channel={}", task.getId(), command.getChannelCode());

        try {
            NotifyResultEntity result = executeTree(command);
            payNotifyTaskRepository.markSuccess(task.getId());
            return result;
        } catch (Exception e) {
            String errorMsg = e instanceof AppException appException
                    ? "code=" + appException.getCode() + " " + appException.getInfo()
                    : e.getClass().getSimpleName() + ": " + e.getMessage();
            payNotifyTaskRepository.markFail(task.getId(), truncate(errorMsg), 1,
                    retryDelayMinutes(1), false);
            log.error("支付回调处理失败，已落重试任务. taskId={} channel={} delayMinutes={}",
                    task.getId(), command.getChannelCode(), retryDelayMinutes(1), e);
            throw e;
        }
    }

    @Override
    public void retryWaitingNotifyTasks() {
        List<PayNotifyTaskEntity> tasks = payNotifyTaskRepository.queryWaiting(retryScanLimit);
        if (tasks.isEmpty()) {
            return;
        }
        log.info("定时任务-支付通知重试扫描. count={}", tasks.size());
        int success = 0, abandoned = 0;
        for (PayNotifyTaskEntity task : tasks) {
            try {
                executeTree(rebuildCommand(task));
                payNotifyTaskRepository.markSuccess(task.getId());
                success++;
                log.info("支付通知重试成功闭环. taskId={} channel={} retryCount={}",
                        task.getId(), task.getChannelCode(), task.getRetryCount());
            } catch (Exception e) {
                int nextCount = (task.getRetryCount() == null ? 0 : task.getRetryCount()) + 1;
                boolean abandon = nextCount > retryMax;
                String errorMsg = e instanceof AppException appException
                        ? "code=" + appException.getCode() + " " + appException.getInfo()
                        : e.getClass().getSimpleName() + ": " + e.getMessage();
                payNotifyTaskRepository.markFail(task.getId(), truncate(errorMsg), nextCount,
                        retryDelayMinutes(nextCount), abandon);
                if (abandon) {
                    abandoned++;
                    log.error("支付通知重试放弃（超过上限）. taskId={} channel={} retryCount={}",
                            task.getId(), task.getChannelCode(), nextCount);
                } else {
                    log.warn("支付通知重试失败（指数退避）. taskId={} delayMinutes={} nextCount={}",
                            task.getId(), retryDelayMinutes(nextCount), nextCount);
                }
            }
        }
        log.info("定时任务-支付通知重试完成. scanned={} success={} abandoned={}",
                tasks.size(), success, abandoned);
    }

    @Override
    public NotifyResultEntity confirmPaySuccessFromQuery(String channelCode, NotifyResultEntity queryResult) {
        // 查单结果经渠道 HTTPS API 取回并验真，免回调验签；从回调树第二节点切入复用级联（幂等可重入）
        DefaultPayNotifyFlowFactory.DynamicContext dynamicContext =
                DefaultPayNotifyFlowFactory.DynamicContext.builder().build();
        dynamicContext.setNotifyResult(queryResult);
        try {
            NotifyResultEntity result = updatePayOrderNode.apply(
                    PayNotifyCommandEntity.builder().channelCode(channelCode).build(), dynamicContext);
            log.info("主动查询确认支付完成. channel={} merchantOrderId={} channelTradeNo={}",
                    channelCode, queryResult.getMerchantOrderId(), queryResult.getChannelTradeNo());
            return result;
        } catch (com.crystal.vshop.common.exception.AppException e) {
            throw e;
        } catch (Exception e) {
            log.error("主动查询确认支付异常. channel={} merchantOrderId={}",
                    channelCode, queryResult.getMerchantOrderId(), e);
            throw new com.crystal.vshop.common.exception.AppException(
                    com.crystal.vshop.common.enums.ResponseCode.UN_ERROR.getCode(),
                    com.crystal.vshop.common.enums.ResponseCode.UN_ERROR.getInfo(), e);
        }
    }

    /**
     * 执行回调树（验签解析 → 支付单流转 → 订单流转 → 发货），幂等可重入
     */
    private NotifyResultEntity executeTree(PayNotifyCommandEntity command) {
        try {
            StrategyHandler<PayNotifyCommandEntity, DefaultPayNotifyFlowFactory.DynamicContext, NotifyResultEntity> handler =
                    payNotifyFlowFactory.strategyHandler();
            return handler.apply(command, DefaultPayNotifyFlowFactory.DynamicContext.builder().build());
        } catch (com.crystal.vshop.common.exception.AppException e) {
            log.error("支付回调业务异常. channel={} code={}", command.getChannelCode(), e.getCode());
            throw e;
        } catch (Exception e) {
            log.error("支付回调未知异常. channel={}", command.getChannelCode(), e);
            throw new com.crystal.vshop.common.exception.AppException(
                    com.crystal.vshop.common.enums.ResponseCode.UN_ERROR.getCode(),
                    com.crystal.vshop.common.enums.ResponseCode.UN_ERROR.getInfo());
        }
    }

    /**
     * 从留痕任务重建回调命令（headers JSON 反序列化，恢复微信 V3 验签材料）
     */
    @SuppressWarnings("unchecked")
    private PayNotifyCommandEntity rebuildCommand(PayNotifyTaskEntity task) {
        Map<String, String> headers = null;
        if (task.getHeaders() != null && !task.getHeaders().isBlank()) {
            headers = (Map<String, String>) JSON.parseObject(task.getHeaders(), Map.class);
        }
        return PayNotifyCommandEntity.builder()
                .channelCode(task.getChannelCode())
                .payload(task.getPayload())
                .headers(headers)
                .build();
    }

    /**
     * 指数退避延迟（分钟）：2^(count-1) 分钟（1/2/4/8/16...），上限 16 分钟；
     * 落库由 SQL 端 DATE_ADD(NOW(), INTERVAL ? MINUTE) 执行，规避时区偏移
     */
    private int retryDelayMinutes(int retryCount) {
        return (int) Math.min((long) Math.pow(2, retryCount - 1) * RETRY_BACKOFF_BASE_MINUTES, 16);
    }

    private String truncate(String msg) {
        return msg == null ? null : msg.substring(0, Math.min(msg.length(), 500));
    }

}
