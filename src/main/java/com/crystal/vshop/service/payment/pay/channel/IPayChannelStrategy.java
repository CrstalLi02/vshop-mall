package com.crystal.vshop.service.payment.pay.channel;

import com.crystal.vshop.model.payment.PaymentOrderModel;
import com.crystal.vshop.model.payment.NotifyResultEntity;
import com.crystal.vshop.model.payment.RefundCommandEntity;
import com.crystal.vshop.model.payment.RefundNotifyEntity;
import com.crystal.vshop.model.payment.RefundResultEntity;
import com.crystal.vshop.model.payment.vo.PaymentChannelEnumVO;

import java.util.Map;

/**
 * 支付渠道策略接口（业务策略，参考 group-buy-market IRefundOrderStrategy 模式）
 * <p>
 * 一个渠道一个策略实现（mock/wechat/alipay），实现内聚在service 层（本包）；
 * 渠道 SDK 等外部能力经 domain port（integration 定义，infrastructure 委托 gateway 实现）触达；
 * 业务服务 PaymentService 按 channel() 组装路由表并回落 Mock，不感知具体渠道 SDK。
 */
public interface IPayChannelStrategy {

    /**
     * 策略所属渠道（路由键，PaymentChannelEnumVO.code）
     */
    PaymentChannelEnumVO channel();

    /**
     * 渠道预支付：返回预支付参数（prepay_id / code_url / mockPayNo）
     */
    String prepay(PaymentOrderModel paymentOrder);

    /**
     * 跳转支付链接：返回可点击直达收银台的完整 URL（如支付宝 wap.pay），
     * 与扫码支付互为补充；不支持跳转的渠道（mock/wechat）返回 null
     */
    default String payUrl(PaymentOrderModel paymentOrder) {
        return null;
    }

    /**
     * 验签并解析渠道回调报文；验签失败抛 AppException（2202）
     *
     * @param payload 回调原始报文（支付宝为表单串，微信为 JSON body）
     * @param headers 回调 HTTP 头（微信 V3 验签材料；Mock/支付宝可为 null）
     */
    NotifyResultEntity parseNotify(String payload, Map<String, String> headers);

    /**
     * 渠道退款：按商户退款单号发起（outRefundNo 幂等，重复调用渠道返回同一结果）；
     * 渠道拒绝/异常由网关抛出，调用方（case 编排）留痕失败原因
     */
    RefundResultEntity refund(RefundCommandEntity refundCommand);

    /**
     * 验签并解析渠道退款异步通知（微信退款终态回推 REFUND.SUCCESS/ABNORMAL/CLOSED）；
     * 验签失败抛 AppException（2202）；无退款异步通知的渠道（mock/alipay 同步终态）抛 2203
     */
    RefundNotifyEntity parseRefundNotify(String payload, Map<String, String> headers);

    /**
     * 主动查询渠道交易状态（alipay.trade.query / 微信查单 API）：
     * 渠道未成交返回 success=false；交易成功返回 success=true + 渠道交易号，
     * 用于回调不可达场景（本地联调/沙箱/漏回调补偿）主动驱动支付闭环。
     * 不支持查询的渠道（mock）返回 null。
     */
    NotifyResultEntity queryTradeStatus(String outTradeNo);

}
