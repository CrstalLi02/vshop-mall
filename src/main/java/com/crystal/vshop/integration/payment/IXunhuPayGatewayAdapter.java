package com.crystal.vshop.integration.payment;

import com.crystal.vshop.model.payment.PaymentOrderModel;
import com.crystal.vshop.model.payment.NotifyResultEntity;

/**
 * 虎皮椒渠道网关端口（domain 定义，infrastructure 实现——同 repository 适配 dao）
 * <p>
 * 虎皮椒（xunhupay，模型微信/支付宝收银，个人免签）能力出口：
 * 扫码预支付（payment/do.html 返回 url_qrcode）、手机端跳转链接（返回 url）、
 * MD5 签名回调验签解析。渠道协议仅暴露下单 + 异步回调两个接口，无查单/退款 API。
 * <p>
 * 官方文档：https://www.xunhupay.com/doc/api/pay.html
 */
public interface IXunhuPayGatewayAdapter {

    /**
     * 渠道预支付：返回 PC 端收款二维码地址（url_qrcode，有效期五分钟，可直接展示扫码）
     */
    String prepay(PaymentOrderModel paymentOrder);

    /**
     * 手机端跳转支付链接：返回可直达收银台的完整 URL（url，系统自动判断微信/支付宝环境），
     * 与扫码支付互为补充（不落库，收银台实时重签）
     */
    String payUrl(PaymentOrderModel paymentOrder);

    /**
     * 验签并解析虎皮椒异步回调报文（form-urlencoded，status=OD 已支付）；
     * 验签失败抛 AppException（2202）
     */
    NotifyResultEntity parseNotify(String payload);
}
