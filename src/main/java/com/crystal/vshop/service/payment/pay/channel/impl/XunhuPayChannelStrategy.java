package com.crystal.vshop.service.payment.pay.channel.impl;

import com.crystal.vshop.integration.payment.IXunhuPayGatewayAdapter;
import com.crystal.vshop.model.payment.PaymentOrderModel;
import com.crystal.vshop.model.payment.NotifyResultEntity;
import com.crystal.vshop.model.payment.RefundCommandEntity;
import com.crystal.vshop.model.payment.RefundNotifyEntity;
import com.crystal.vshop.model.payment.RefundResultEntity;
import com.crystal.vshop.model.payment.vo.PaymentChannelEnumVO;
import com.crystal.vshop.service.payment.pay.channel.IPayChannelStrategy;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 虎皮椒支付渠道策略
 * <p>
 * 业务策略接口 IPayChannelStrategy 的虎皮椒实现，经 IXunhuPayGatewayAdapter
 * 触达 infrastructure 封装的模型收银能力（微信/支付宝扫码 + 手机端跳转）；
 * 激活条件 trade.pay.channel=xunhupay（渠道策略配置化，未激活不装配）。
 * <p>
 * 渠道限制：虎皮椒 V3 仅暴露下单 + 异步回调两个接口，无查单/退款 API——
 * 退款（2203）与主动查询（null，前端引导「交易未支付」）按不支持处理。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "trade.pay.channel", havingValue = "xunhupay")
public class XunhuPayChannelStrategy implements IPayChannelStrategy {

    @Resource
    private IXunhuPayGatewayAdapter xunhuPayGatewayAdapter;

    @Override
    public PaymentChannelEnumVO channel() {
        return PaymentChannelEnumVO.XUNHUPAY;
    }

    @Override
    public String prepay(PaymentOrderModel paymentOrder) {
        return xunhuPayGatewayAdapter.prepay(paymentOrder);
    }

    @Override
    public String payUrl(PaymentOrderModel paymentOrder) {
        return xunhuPayGatewayAdapter.payUrl(paymentOrder);
    }

    @Override
    public NotifyResultEntity parseNotify(String payload, Map<String, String> headers) {
        return xunhuPayGatewayAdapter.parseNotify(payload);
    }

    @Override
    public RefundResultEntity refund(RefundCommandEntity refundCommand) {
        // 虎皮椒 V3 无退款 API（文档仅下单 + 回调），退款能力不支持
        throw new AppException(ResponseCode.PAY_CHANNEL_NOT_SUPPORT.getCode(), "虎皮椒渠道不支持线上退款");
    }

    @Override
    public RefundNotifyEntity parseRefundNotify(String payload, Map<String, String> headers) {
        // 虎皮椒 V3 无退款 API，自然无退款异步通知
        throw new AppException(ResponseCode.PAY_CHANNEL_NOT_SUPPORT.getCode(), "虎皮椒渠道无退款异步通知");
    }

    @Override
    public NotifyResultEntity queryTradeStatus(String outTradeNo) {
        // 虎皮椒 V3 无查单 API，主动查询不支持（返回 null 由调用方转「该渠道不支持主动查询」）
        return null;
    }
}
