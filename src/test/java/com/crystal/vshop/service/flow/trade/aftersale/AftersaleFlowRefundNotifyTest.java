package com.crystal.vshop.service.flow.trade.aftersale;

import com.crystal.vshop.model.payment.RefundNotifyEntity;
import com.crystal.vshop.service.payment.IPaymentService;
import com.crystal.vshop.model.trade.AftersaleEntity;
import com.crystal.vshop.model.trade.vo.AftersaleStatusEnumVO;
import com.crystal.vshop.service.trade.IAftersaleService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 售后退款回调编排单测（纯流程编排，不依赖 Spring）
 * <p>
 * 验证微信退款终态回推的推进规则：SUCCESS 闭环（订单 REFUNDED 随 markSuccess 收口）、
 * ABNORMAL/CLOSED 失败留痕（可重新申请）、PROCESSING 继续等待、终态单幂等跳过。
 */
@ExtendWith(MockitoExtension.class)
class AftersaleFlowRefundNotifyTest {

    @Mock
    private IAftersaleService aftersaleService;

    @Mock
    private IPaymentService paymentService;

    @InjectMocks
    private AftersaleFlowService aftersaleFlowService;

    private static final String AFTER_SALE_NO = "AS20261129120001";
    private static final String ORDER_NO = "T20261129120001";

    private RefundNotifyEntity notify(String refundStatus, boolean success) {
        return RefundNotifyEntity.builder()
                .channelCode("wechat")
                .outRefundNo(AFTER_SALE_NO)
                .channelRefundNo("WX-REFUND-001")
                .refundStatus(refundStatus)
                .success(success)
                .errorMessage(success ? null : "微信退款终态失败: " + refundStatus)
                .build();
    }

    private AftersaleEntity aftersale(AftersaleStatusEnumVO status) {
        return AftersaleEntity.builder()
                .afterSaleNo(AFTER_SALE_NO)
                .orderNo(ORDER_NO)
                .userId("user001")
                .refundAmount(9900)
                .status(status)
                .build();
    }

    @Test
    @DisplayName("退款成功回调：售后单 SUCCESS 闭环（订单 REFUNDED 在 markSuccess 内收口）")
    void refundNotify_success_markedSuccess() {
        when(paymentService.parseRefundNotify(eq("wechat"), anyString(), any())).thenReturn(notify("SUCCESS", true));
        when(aftersaleService.queryByAfterSaleNo(AFTER_SALE_NO)).thenReturn(aftersale(AftersaleStatusEnumVO.PROCESSING));

        aftersaleFlowService.refundNotify("wechat", "{}", Map.of());

        verify(aftersaleService).markSuccess(AFTER_SALE_NO, "WX-REFUND-001");
        verify(aftersaleService, never()).markFailed(anyString(), anyString());
    }

    @Test
    @DisplayName("退款失败回调（ABNORMAL/CLOSED）：售后单 FAILED 留痕，不推进订单")
    void refundNotify_abnormal_markedFailed() {
        when(paymentService.parseRefundNotify(eq("wechat"), anyString(), any())).thenReturn(notify("ABNORMAL", false));
        when(aftersaleService.queryByAfterSaleNo(AFTER_SALE_NO)).thenReturn(aftersale(AftersaleStatusEnumVO.PROCESSING));

        aftersaleFlowService.refundNotify("wechat", "{}", Map.of());

        verify(aftersaleService).markFailed(eq(AFTER_SALE_NO), anyString());
        verify(aftersaleService, never()).markSuccess(anyString(), anyString());
    }

    @Test
    @DisplayName("退款中回调（PROCESSING）：不动单，继续等待渠道终态")
    void refundNotify_processing_noStateChange() {
        when(paymentService.parseRefundNotify(eq("wechat"), anyString(), any())).thenReturn(notify("PROCESSING", false));
        when(aftersaleService.queryByAfterSaleNo(AFTER_SALE_NO)).thenReturn(aftersale(AftersaleStatusEnumVO.PROCESSING));

        aftersaleFlowService.refundNotify("wechat", "{}", Map.of());

        verify(aftersaleService, never()).markSuccess(anyString(), anyString());
        verify(aftersaleService, never()).markFailed(anyString(), anyString());
    }

    @Test
    @DisplayName("重复回调幂等：售后单已 SUCCESS/FAILED 终态直接跳过")
    void refundNotify_terminalStatus_idempotentSkip() {
        when(paymentService.parseRefundNotify(eq("wechat"), anyString(), any())).thenReturn(notify("SUCCESS", true));
        when(aftersaleService.queryByAfterSaleNo(AFTER_SALE_NO)).thenReturn(aftersale(AftersaleStatusEnumVO.SUCCESS));

        aftersaleFlowService.refundNotify("wechat", "{}", Map.of());

        verify(aftersaleService, never()).markSuccess(anyString(), anyString());
        verify(aftersaleService, never()).markFailed(anyString(), anyString());

        // FAILED 单（历史失败）同样跳过——重新申请走新售后单号
        when(paymentService.parseRefundNotify(eq("wechat"), anyString(), any())).thenReturn(notify("CLOSED", false));
        when(aftersaleService.queryByAfterSaleNo(AFTER_SALE_NO)).thenReturn(aftersale(AftersaleStatusEnumVO.FAILED));
        aftersaleFlowService.refundNotify("wechat", "{}", Map.of());
        verify(aftersaleService, never()).markSuccess(anyString(), anyString());
    }

    @Test
    @DisplayName("退款单号未匹配售后单：留痕放行（幂等确认，渠道停止重试）")
    void refundNotify_noMatchedAftersale_ackAndSkip() {
        when(paymentService.parseRefundNotify(eq("wechat"), anyString(), any())).thenReturn(notify("SUCCESS", true));
        when(aftersaleService.queryByAfterSaleNo(AFTER_SALE_NO)).thenReturn(null);

        aftersaleFlowService.refundNotify("wechat", "{}", Map.of());

        verify(aftersaleService, never()).markSuccess(anyString(), anyString());
        verify(aftersaleService, never()).markFailed(anyString(), anyString());
    }

}
