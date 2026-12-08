package com.crystal.vshop.model.payment.vo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 支付渠道静态路由单测（PaymentService 策略路由键）
 */
class PaymentChannelEnumVOTest {

    @Test
    @DisplayName("渠道编码静态路由：mock/wechat/alipay/ltzf 全量命中")
    void matches_allChannels() {
        assertEquals(PaymentChannelEnumVO.MOCK, PaymentChannelEnumVO.matches("mock"));
        assertEquals(PaymentChannelEnumVO.WECHAT, PaymentChannelEnumVO.matches("wechat"));
        assertEquals(PaymentChannelEnumVO.ALIPAY, PaymentChannelEnumVO.matches("alipay"));
        assertEquals(PaymentChannelEnumVO.LTZF, PaymentChannelEnumVO.matches("ltzf"));
    }

    @Test
    @DisplayName("非法渠道返回 null（由调用方转 2201）")
    void matches_illegal_null() {
        assertNull(PaymentChannelEnumVO.matches("paypal"));
        assertNull(PaymentChannelEnumVO.matches(null));
    }

}
