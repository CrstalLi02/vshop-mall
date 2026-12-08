package com.crystal.vshop.controller;

import com.crystal.vshop.dto.PaymentCashierResponseDTO;
import com.crystal.vshop.common.response.Response;
import com.crystal.vshop.service.flow.IPayNotifyFlowService;
import com.crystal.vshop.model.payment.PaymentOrderModel;
import com.crystal.vshop.model.payment.NotifyResultEntity;
import com.crystal.vshop.model.payment.PayNotifyCommandEntity;
import com.crystal.vshop.model.payment.vo.PaymentChannelEnumVO;
import com.crystal.vshop.common.AuthContext;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * 支付回调入站适配器（免登录白名单，验签/幂等保障）
 * <p>
 * 渠道异步回调统一入口：/api/v1/payment/notify/{channel}；
 * 响应 0000 即渠道侧确认成功（渠道重试机制兜底失败场景）。
 */
@Slf4j
@RestController
@CrossOrigin
@RequestMapping("/api/v1/payment")
public class PaymentController {

    @Resource
    private IPayNotifyFlowService payNotifyFlowService;

    @Resource
    private com.crystal.vshop.service.flow.IAftersaleFlowService aftersaleFlowService;

    @Resource
    private com.crystal.vshop.service.payment.IPaymentService paymentService;

    /**
     * 恢复收银台（登录态）：待支付订单重新唤起支付面板（订单列表「立即支付」/ 订单详情入口）。
     * 返回落库的 prepayInfo（扫码）+ 实时重签的 payUrl（跳转收银台）；他人支付单按不存在处理。
     * 调试：GET /api/v1/payment/cashier?orderNo=T2026xxxx
     */
    @GetMapping("/cashier")
    public Response<PaymentCashierResponseDTO> cashier(@RequestParam("orderNo") String orderNo) {
        try {
            PaymentOrderModel order = paymentService.refreshCashier(orderNo, AuthContext.getUserId());
            return Response.<PaymentCashierResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(PaymentCashierResponseDTO.builder()
                            .orderNo(order.getMerchantOrderId())
                            .channelCode(order.getChannelCode())
                            .status(String.valueOf(order.getStatus().getCode()))
                            .amount(order.getAmount())
                            .prepayInfo(order.getPrepayInfo())
                            .payUrl(order.getPayUrl())
                            .build())
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 主动查询交易状态并确认支付（对标参考项目 active_pay_notify）：
     * 渠道查单（alipay.trade.query / 微信查单）→ 已支付则直接驱动回调树闭环（支付单→订单→发货）。
     * 场景：沙箱/本地联调回调不可达、生产漏回调补偿。
     * 调试：POST /api/v1/payment/active-notify/alipay?orderNo=T2026xxxx
     */
    @PostMapping("/active-notify/{channel}")
    public Response<String> activeNotify(@PathVariable("channel") String channel,
                                         @org.springframework.web.bind.annotation.RequestParam("orderNo") String orderNo) {
        try {
            NotifyResultEntity queryResult = paymentService.queryTradeStatus(channel, orderNo);
            if (queryResult == null) {
                return Response.<String>builder()
                        .code(ResponseCode.PAY_CHANNEL_NOT_SUPPORT.getCode())
                        .info("该渠道不支持主动查询")
                        .build();
            }
            if (!queryResult.isSuccess()) {
                return Response.<String>builder()
                        .code(ResponseCode.SUCCESS.getCode())
                        .info("交易未支付（可支付后重试本接口）")
                        .data("TRADE_WAIT")
                        .build();
            }
            // 渠道已成交：驱动回调树闭环（幂等，重复调用安全）
            payNotifyFlowService.confirmPaySuccessFromQuery(channel, queryResult);
            return Response.<String>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data("TRADE_SUCCESS")
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 渠道异步回调统一入口（真实渠道验签 + 幂等保障；Mock 渠道经 /trade/order/mock-pay 复用同一回调树）
     * <p>
     * 渠道协议应答差异：虎皮椒要求应答体固定为 success（否则渠道重试 6 次），
     * 其余渠道沿用统一 Response 报文。
     * 调试：POST /api/v1/payment/notify/mock，body 为渠道原始报文（Mock 渠道即 mockPayNo）
     */
    @PostMapping("/notify/{channel}")
    public Object notify(@PathVariable("channel") String channel,
                         @RequestBody String payload,
                         HttpServletRequest request) {
        try {
            Map<String, String> headers = collectHeaders(request);
            log.info("支付渠道回调. channel={} payloadLen={} headers={}", channel,
                    payload == null ? 0 : payload.length(), headers.keySet());

            NotifyResultEntity result = payNotifyFlowService.payNotify(PayNotifyCommandEntity.builder()
                    .channelCode(channel)
                    .payload(payload)
                    .headers(headers)
                    .build());

            // 虎皮椒渠道协议应答：处理成功回固定文本 success
            if (PaymentChannelEnumVO.XUNHUPAY.getCode().equals(channel) && result.isSuccess()) {
                return "success";
            }
            return Response.<Boolean>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(result.isSuccess())
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 渠道退款异步通知入口（微信退款终态回推 REFUND.SUCCESS/ABNORMAL/CLOSED，免登录白名单验签保障）：
     * 验签解析 → 售后单终态推进（SUCCESS 闭环 / ABNORMAL、CLOSED 失败留痕），幂等可重入。
     * 调试：POST /api/v1/payment/refund-notify/wechat，body 为渠道原始报文
     */
    @PostMapping("/refund-notify/{channel}")
    public Response<Boolean> refundNotify(@PathVariable("channel") String channel,
                                          @RequestBody String payload,
                                          HttpServletRequest request) {
        try {
            Map<String, String> headers = collectHeaders(request);
            log.info("退款渠道回调. channel={} payloadLen={} headers={}", channel,
                    payload == null ? 0 : payload.length(), headers.keySet());

            aftersaleFlowService.refundNotify(channel, payload, headers);

            return Response.<Boolean>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(true)
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 收集回调 HTTP 头（微信 V3 验签需要 Wechatpay-* 系列头；全部透传避免渠道扩展遗漏）
     */
    private Map<String, String> collectHeaders(HttpServletRequest request) {
        Map<String, String> headers = new HashMap<>();
        for (String name : Collections.list(request.getHeaderNames())) {
            headers.put(name, request.getHeader(name));
        }
        return headers;
    }

    private <T> Response<T> buildErrorResponse(Exception e) {
        if (e instanceof AppException appException) {
            return Response.<T>builder()
                    .code(appException.getCode())
                    .info(appException.getInfo())
                    .build();
        }
        log.error("支付回调未知异常", e);
        return Response.<T>builder()
                .code(ResponseCode.UN_ERROR.getCode())
                .info(ResponseCode.UN_ERROR.getInfo())
                .build();
    }

}
