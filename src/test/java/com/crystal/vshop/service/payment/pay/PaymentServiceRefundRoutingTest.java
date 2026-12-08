package com.crystal.vshop.service.payment.pay;

import com.crystal.vshop.repository.payment.IPaymentOrderRepository;
import com.crystal.vshop.model.payment.RefundCommandEntity;
import com.crystal.vshop.model.payment.RefundResultEntity;
import com.crystal.vshop.service.payment.pay.channel.IPayChannelStrategy;
import com.crystal.vshop.service.payment.pay.channel.impl.AliPayChannelStrategy;
import com.crystal.vshop.service.payment.pay.channel.impl.MockPayChannelStrategy;
import com.crystal.vshop.service.payment.pay.channel.impl.WechatPayChannelStrategy;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 支付渠道退款路由单测（纯业务，不依赖 Spring）
 * <p>
 * 验证核心资金安全约定：任意支付方式（mock/wechat/alipay）的退款都能正确路由——
 * 渠道已装配 → 命中对应渠道策略；渠道未装配 → 回落 Mock 策略兜底；
 * 非法渠道编码 → 拒绝。退款渠道由原支付单渠道决定（编排层 resolveChannelCode）。
 */
@ExtendWith(MockitoExtension.class)
class PaymentServiceRefundRoutingTest {

    @Mock
    private IPaymentOrderRepository paymentOrderRepository;

    @Mock
    private MockPayChannelStrategy mockStrategy;

    @Mock
    private AliPayChannelStrategy aliStrategy;

    @Mock
    private WechatPayChannelStrategy wechatStrategy;

    private RefundCommandEntity refundCommand(String channelCode) {
        return RefundCommandEntity.builder()
                .channelCode(channelCode)
                .outRefundNo("AS-20261128-001")
                .outTradeNo("T-20261128-001")
                .refundAmount(9900)
                .reason("测试退款")
                .build();
    }

    private RefundResultEntity refundResult(String channelCode) {
        return RefundResultEntity.builder()
                .channelCode(channelCode)
                .outRefundNo("AS-20261128-001")
                .channelRefundNo("CHN-REFUND-" + channelCode)
                .success(true)
                .build();
    }

    @Test
    @DisplayName("三渠道全装配：mock/alipay/wechat 退款各自命中对应策略")
    void refund_allChannelsAssembled_routedToOwnStrategy() {
        when(mockStrategy.channel()).thenReturn(com.crystal.vshop.model.payment.vo.PaymentChannelEnumVO.MOCK);
        when(aliStrategy.channel()).thenReturn(com.crystal.vshop.model.payment.vo.PaymentChannelEnumVO.ALIPAY);
        when(wechatStrategy.channel()).thenReturn(com.crystal.vshop.model.payment.vo.PaymentChannelEnumVO.WECHAT);

        when(mockStrategy.refund(any())).thenReturn(refundResult("mock"));
        when(aliStrategy.refund(any())).thenReturn(refundResult("alipay"));
        when(wechatStrategy.refund(any())).thenReturn(refundResult("wechat"));

        PaymentService paymentService = new PaymentService(paymentOrderRepository,
                List.of(mockStrategy, aliStrategy, wechatStrategy));

        assertEquals("mock", paymentService.refund(refundCommand("mock")).getChannelCode());
        assertEquals("alipay", paymentService.refund(refundCommand("alipay")).getChannelCode());
        assertEquals("wechat", paymentService.refund(refundCommand("wechat")).getChannelCode());

        verify(mockStrategy).refund(any());
        verify(aliStrategy).refund(any());
        verify(wechatStrategy).refund(any());
    }

    @Test
    @DisplayName("仅装配 Mock（dev 默认）：alipay/wechat 退款回落 Mock 兜底不落空")
    void refund_realChannelNotAssembled_fallbackToMock() {
        when(mockStrategy.channel()).thenReturn(com.crystal.vshop.model.payment.vo.PaymentChannelEnumVO.MOCK);
        when(mockStrategy.refund(any())).thenReturn(refundResult("mock"));

        PaymentService paymentService = new PaymentService(paymentOrderRepository, List.of(mockStrategy));

        RefundResultEntity aliFallback = paymentService.refund(refundCommand("alipay"));
        RefundResultEntity wechatFallback = paymentService.refund(refundCommand("wechat"));

        assertEquals("mock", aliFallback.getChannelCode());
        assertEquals("mock", wechatFallback.getChannelCode());
        verify(mockStrategy, org.mockito.Mockito.times(2)).refund(any());
    }

    @Test
    @DisplayName("非法渠道编码：退款路由直接拒绝（PAY_CHANNEL_NOT_SUPPORT）")
    void refund_illegalChannel_rejected() {
        when(mockStrategy.channel()).thenReturn(com.crystal.vshop.model.payment.vo.PaymentChannelEnumVO.MOCK);
        PaymentService paymentService = new PaymentService(paymentOrderRepository, List.of(mockStrategy));

        AppException ex = assertThrows(AppException.class,
                () -> paymentService.refund(refundCommand("unionpay")));
        assertEquals(ResponseCode.PAY_CHANNEL_NOT_SUPPORT.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("退款异步通知路由：微信命中微信策略；mock/alipay 策略抛 2203（同步终态无回调）")
    void refundNotify_wechatRouted_syncChannelsRejected() {
        when(mockStrategy.channel()).thenReturn(com.crystal.vshop.model.payment.vo.PaymentChannelEnumVO.MOCK);
        when(aliStrategy.channel()).thenReturn(com.crystal.vshop.model.payment.vo.PaymentChannelEnumVO.ALIPAY);
        when(wechatStrategy.channel()).thenReturn(com.crystal.vshop.model.payment.vo.PaymentChannelEnumVO.WECHAT);

        com.crystal.vshop.model.payment.RefundNotifyEntity notifyResult =
                com.crystal.vshop.model.payment.RefundNotifyEntity.builder()
                        .channelCode("wechat")
                        .outRefundNo("AS-20261128-001")
                        .channelRefundNo("WX-REFUND-001")
                        .refundStatus("SUCCESS")
                        .success(true)
                        .build();
        when(wechatStrategy.parseRefundNotify(any(), any())).thenReturn(notifyResult);
        when(mockStrategy.parseRefundNotify(any(), any())).thenThrow(
                new AppException(ResponseCode.PAY_CHANNEL_NOT_SUPPORT.getCode(), "该渠道无退款异步通知"));
        when(aliStrategy.parseRefundNotify(any(), any())).thenThrow(
                new AppException(ResponseCode.PAY_CHANNEL_NOT_SUPPORT.getCode(), "该渠道无退款异步通知"));

        PaymentService paymentService = new PaymentService(paymentOrderRepository,
                List.of(mockStrategy, aliStrategy, wechatStrategy));

        // 微信：命中微信策略，终态成功透传
        var result = paymentService.parseRefundNotify("wechat", "{}", java.util.Map.of());
        assertEquals(true, result.isSuccess());
        assertEquals("AS-20261128-001", result.getOutRefundNo());

        // mock/alipay：同步终态渠道无退款回调，2203 拒绝
        assertEquals(ResponseCode.PAY_CHANNEL_NOT_SUPPORT.getCode(),
                assertThrows(AppException.class,
                        () -> paymentService.parseRefundNotify("mock", "{}", java.util.Map.of())).getCode());
        assertEquals(ResponseCode.PAY_CHANNEL_NOT_SUPPORT.getCode(),
                assertThrows(AppException.class,
                        () -> paymentService.parseRefundNotify("alipay", "{}", java.util.Map.of())).getCode());
    }

    @Test
    @DisplayName("退款异步通知：微信未装配回落 Mock → 2203 拒绝（无回调渠道不可伪造通知）")
    void refundNotify_wechatNotAssembled_fallbackMockRejected() {
        when(mockStrategy.channel()).thenReturn(com.crystal.vshop.model.payment.vo.PaymentChannelEnumVO.MOCK);
        when(mockStrategy.parseRefundNotify(any(), any())).thenThrow(
                new AppException(ResponseCode.PAY_CHANNEL_NOT_SUPPORT.getCode(), "该渠道无退款异步通知"));

        PaymentService paymentService = new PaymentService(paymentOrderRepository, List.of(mockStrategy));

        AppException ex = assertThrows(AppException.class,
                () -> paymentService.parseRefundNotify("wechat", "{}", java.util.Map.of()));
        assertEquals(ResponseCode.PAY_CHANNEL_NOT_SUPPORT.getCode(), ex.getCode());
    }

}
