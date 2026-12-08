package com.crystal.vshop.service.payment.pay;

import com.crystal.vshop.repository.payment.IPaymentOrderRepository;
import com.crystal.vshop.model.payment.PaymentOrderModel;
import com.crystal.vshop.model.payment.NotifyResultEntity;
import com.crystal.vshop.model.payment.RefundCommandEntity;
import com.crystal.vshop.model.payment.RefundNotifyEntity;
import com.crystal.vshop.model.payment.RefundResultEntity;
import com.crystal.vshop.model.payment.vo.PaymentChannelEnumVO;
import com.crystal.vshop.model.payment.vo.PaymentStatusEnumVO;
import com.crystal.vshop.service.payment.IPaymentService;
import com.crystal.vshop.service.payment.pay.channel.IPayChannelStrategy;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
/**
 * 支付业务服务实现
 * <p>
 * 渠道策略路由内聚在service 层：按策略 channel() 组装路由表（参考 group-buy-market
 * Map 注入路由模式），未命中真实渠道时回落 Mock，保证 dev/test 全链路可用；
 * 渠道 SDK 细节经 domain port（infrastructure 委托 gateway 实现）触达。
 * 回调幂等由业务模型状态机断言 + repository条件更新双保险。
 */
@Slf4j
@Service
public class PaymentService implements IPaymentService {

    private final IPaymentOrderRepository paymentOrderRepository;
    private final Map<PaymentChannelEnumVO, IPayChannelStrategy> strategyMap;
    private final IPayChannelStrategy fallbackStrategy;

    public PaymentService(IPaymentOrderRepository paymentOrderRepository,
                          List<IPayChannelStrategy> strategies) {
        this.paymentOrderRepository = paymentOrderRepository;
        this.strategyMap = strategies.stream()
                .collect(Collectors.toMap(IPayChannelStrategy::channel, Function.identity()));
        this.fallbackStrategy = strategyMap.get(PaymentChannelEnumVO.MOCK);
        if (this.fallbackStrategy == null) {
            throw new IllegalStateException("Mock 支付渠道策略缺失");
        }
        log.info("支付渠道策略路由表装配完成. channels={}",
                strategyMap.keySet().stream().map(PaymentChannelEnumVO::getCode).toList());
    }

    @Override
    public PaymentOrderModel createPaymentOrder(String merchantOrderId, String userId, int amount, String channelCode) {
        if (StringUtils.isBlank(merchantOrderId) || StringUtils.isBlank(userId)
                || amount <= 0 || PaymentChannelEnumVO.matches(channelCode) == null) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "支付单参数非法");
        }

        // merchantOrderId 幂等：已存在直接复用（WAITING 重新 prepay，SUCCESS 由调用方感知）
        PaymentOrderModel exist = paymentOrderRepository.queryByMerchantOrderId(merchantOrderId);
        if (exist != null) {
            if (exist.getStatus() == PaymentStatusEnumVO.SUCCESS) {
                throw new AppException(ResponseCode.ORDER_STATUS_ERROR.getCode(), "订单已支付，无需重复支付");
            }
            log.info("支付单已存在，复用. merchantOrderId={}", merchantOrderId);
            return exist;
        }

        PaymentOrderModel order = PaymentOrderModel.builder()
                .merchantOrderId(merchantOrderId)
                .userId(userId)
                .amount(amount)
                .channelCode(channelCode)
                .status(PaymentStatusEnumVO.WAITING)
                .build();

        PaymentOrderModel saved = paymentOrderRepository.saveOrder(order);

        // 渠道预支付 + 回写预支付参数
        // 渠道未装配（未激活真实渠道）时回落 Mock 执行，渠道码必须记实际执行渠道，
        // 否则会出现 channel_code=alipay 而预支付参数为 MOCKPAY-* 的不一致，回调/主动查询也会路由错渠道
        IPayChannelStrategy strategy = route(channelCode);
        String actualChannelCode = strategyMap.entrySet().stream()
                .filter(e -> e.getValue() == strategy)
                .map(e -> e.getKey().getCode())
                .findFirst()
                .orElse(PaymentChannelEnumVO.MOCK.getCode());
        if (!actualChannelCode.equals(channelCode)) {
            log.info("支付渠道未装配，回落 Mock 执行. requested={} actual={}", channelCode, actualChannelCode);
        }
        String prepayInfo = strategy.prepay(saved);
        saved.setChannelCode(actualChannelCode);
        paymentOrderRepository.updatePrepayInfo(saved.getId(), actualChannelCode, prepayInfo);
        saved.setPrepayInfo(prepayInfo);

        // 跳转支付链接（可选能力，仅支付宝等渠道支持）：生成失败不阻断下单，仅降级为扫码
        try {
            saved.setPayUrl(strategy.payUrl(saved));
        } catch (Exception e) {
            log.warn("跳转支付链接生成失败，降级扫码支付. merchantOrderId={} err={}", merchantOrderId, e.getMessage());
        }

        log.info("支付单创建完成. merchantOrderId={} channel={} amount={} prepayInfo={}",
                merchantOrderId, actualChannelCode, amount, prepayInfo);
        return saved;
    }

    @Override
    public NotifyResultEntity parseNotify(String channelCode, String payload, Map<String, String> headers) {
        if (PaymentChannelEnumVO.matches(channelCode) == null) {
            throw new AppException(ResponseCode.PAY_CHANNEL_NOT_SUPPORT.getCode(), ResponseCode.PAY_CHANNEL_NOT_SUPPORT.getInfo());
        }
        NotifyResultEntity result = route(channelCode).parseNotify(payload, headers);
        if (result == null || StringUtils.isBlank(result.getMerchantOrderId())) {
            throw new AppException(ResponseCode.PAY_NOTIFY_INVALID.getCode(), ResponseCode.PAY_NOTIFY_INVALID.getInfo());
        }
        return result;
    }

    @Override
    public RefundNotifyEntity parseRefundNotify(String channelCode, String payload, Map<String, String> headers) {
        if (PaymentChannelEnumVO.matches(channelCode) == null) {
            throw new AppException(ResponseCode.PAY_CHANNEL_NOT_SUPPORT.getCode(), ResponseCode.PAY_CHANNEL_NOT_SUPPORT.getInfo());
        }
        // 未装配渠道回落 Mock 策略 → Mock 抛 2203（无退款异步通知），语义正确
        RefundNotifyEntity result = route(channelCode).parseRefundNotify(payload, headers);
        if (result == null || StringUtils.isBlank(result.getOutRefundNo())) {
            throw new AppException(ResponseCode.PAY_NOTIFY_INVALID.getCode(), ResponseCode.PAY_NOTIFY_INVALID.getInfo());
        }
        return result;
    }

    @Override
    public PaymentOrderModel markPaymentSuccess(String merchantOrderId, String channelTradeNo) {
        PaymentOrderModel order = paymentOrderRepository.queryByMerchantOrderId(merchantOrderId);
        if (order == null) {
            throw new AppException(ResponseCode.PAY_ORDER_NOT_EXIST.getCode(), ResponseCode.PAY_ORDER_NOT_EXIST.getInfo());
        }
        // 状态机流转断言在业务模型（幂等：重复回调返回 false 直接放行）
        boolean changed = order.success(channelTradeNo);
        if (!changed) {
            log.info("支付单幂等跳过. merchantOrderId={} status={}", merchantOrderId, order.getStatus().getDesc());
            return order;
        }
        // 条件更新双保险（并发回调仅一笔生效）
        boolean updated = paymentOrderRepository.updateStatusToSuccess(order.getId(), channelTradeNo, order.getPayTime());
        log.info("支付单流转成功. merchantOrderId={} updated={}", merchantOrderId, updated);
        return order;
    }

    @Override
    public PaymentOrderModel queryByMerchantOrderId(String merchantOrderId) {
        return paymentOrderRepository.queryByMerchantOrderId(merchantOrderId);
    }

    @Override
    public PaymentOrderModel refreshCashier(String merchantOrderId, String requestUserId) {
        PaymentOrderModel order = paymentOrderRepository.queryByMerchantOrderId(merchantOrderId);
        // 归属校验：他人支付单一律按不存在处理（防越权枚举单号）
        if (order == null || !order.getUserId().equals(requestUserId)) {
            throw new AppException(ResponseCode.PAY_ORDER_NOT_EXIST.getCode(), ResponseCode.PAY_ORDER_NOT_EXIST.getInfo());
        }
        // 待支付单实时重签跳转链接（payUrl 不落库）；已支付/关闭单仅回传状态由前端引导
        if (order.getStatus() == PaymentStatusEnumVO.WAITING) {
            try {
                order.setPayUrl(route(order.getChannelCode()).payUrl(order));
            } catch (Exception e) {
                log.warn("恢复收银台跳转链接生成失败，降级扫码. merchantOrderId={} err={}", merchantOrderId, e.getMessage());
            }
        }
        log.info("恢复收银台. merchantOrderId={} channel={} status={} hasPayUrl={}",
                merchantOrderId, order.getChannelCode(), order.getStatus(), order.getPayUrl() != null);
        return order;
    }

    @Override
    public RefundResultEntity refund(RefundCommandEntity refundCommand) {
        RefundResultEntity result = route(refundCommand.getChannelCode()).refund(refundCommand);
        log.info("渠道退款受理. channel={} outRefundNo={} outTradeNo={} amount={} success={} channelRefundNo={}",
                refundCommand.getChannelCode(), refundCommand.getOutRefundNo(), refundCommand.getOutTradeNo(),
                refundCommand.getRefundAmount(), result.isSuccess(), result.getChannelRefundNo());
        return result;
    }

    @Override
    public NotifyResultEntity queryTradeStatus(String channelCode, String outTradeNo) {
        NotifyResultEntity result = route(channelCode).queryTradeStatus(outTradeNo);
        log.info("渠道交易状态查询. channel={} outTradeNo={} success={} channelTradeNo={}",
                channelCode, outTradeNo,
                result == null ? "不支持" : result.isSuccess(),
                result == null ? "-" : result.getChannelTradeNo());
        return result;
    }

    /**
     * 渠道路由：命中已装配策略；未装配（未激活真实渠道）回落 Mock 兜底
     */
    private IPayChannelStrategy route(String channelCode) {
        PaymentChannelEnumVO channel = PaymentChannelEnumVO.matches(channelCode);
        if (channel == null) {
            throw new AppException(ResponseCode.PAY_CHANNEL_NOT_SUPPORT.getCode(), ResponseCode.PAY_CHANNEL_NOT_SUPPORT.getInfo());
        }
        IPayChannelStrategy strategy = strategyMap.get(channel);
        if (strategy == null) {
            log.info("支付渠道未装配，回落 Mock 策略. channel={}", channelCode);
            return fallbackStrategy;
        }
        return strategy;
    }

}
