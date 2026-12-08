package com.crystal.vshop;

import com.crystal.vshop.model.payment.PaymentOrderModel;
import com.crystal.vshop.model.payment.RefundCommandEntity;
import com.crystal.vshop.integration.gateway.payment.alipay.AliPayChannelGateway;
import lombok.extern.slf4j.Slf4j;
import org.junit.Before;
import org.junit.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 支付宝沙箱环境连通性测试（直连沙箱网关，验证凭据与网关封装）
 * <p>
 * 沙箱配置默认值已内置 config/payment.yml（来源 group-buy-market s-pay-mall 公开测试材料）；
 * 生产经 PAY_* 环境变量覆盖。沙箱钱包支付后回调不可达（内网），用主动查询接口驱动闭环。
 * 执行：mvn test -pl vshop-mall -DskipTests=false -Dtest=AliPaySandboxTest
 */
@Slf4j
public class AliPaySandboxTest {

    private static final String SANDBOX_GATEWAY = "https://openapi-sandbox.dl.alipaydev.com/gateway.do";
    private static final String SANDBOX_APP_ID = "9021000132689924";
    private static final String SANDBOX_MERCHANT_PRIVATE_KEY = "MIIEvQIBADANBgkqhkiG9w0BAQEFAASCBKcwggSjAgEAAoIBAQCm5vMsZacZu7ShMOoWwHpCojCSBIr5Ik0IruxcHxDkuF6c4fLyPSyIxA+wv8mwGcQH6T4xhP2X+q6HwP9OuhSpg4QGxZkpbspQ7VkDICfklE6v3XzSucAxfedWtMzw8GJuASSnkO142xbTmBgPXA75zXtzYcAr5YVhQZ/SndfNFy9B3qHXuI8e7NJ/qCAhtK/0xC/2AJZiw9TStwguFjkulDMzspvwA576Zy8q9pTO5QyY5uzvwkVuVbnMB9TiW945b/pmYznYY0EcXECNbVN9Bg8ibgOwwm3WEZheDOpJzoSXFPOESjENp/cRNgcpZzicRQI23556jiokUFbSl16JAgMBAAECggEAXAMCmL1JzBQBVsQCqZxfSpDjufwrKYHRejIFOBwgUheagV7HcuhqvtNn2wdAh4cM3Vem4+HvdHPM+CZcGejYL0PD63/QGllrzAWtht2ZYJiqcKXohLvGywIgIVr3iPTdLswOixqI8JHIGcrFqOIVl33Cyy9epFSana1yEMjYCcYSHT9+h/2ZvARAQuFWA0kcWwlbL96HjSiKvBZdB8pJXYveqrAt7efSHJVQPaqDPJE1izSI55F9Y9HyrGb6NlCA7Hwf6r7M+7FoSkcAK4HVkXUOHV3amtDQJ6Bu2DfJ5U/k4rcdrlTb7AegKNjFVocaW4vpMxHZ9kEHvFk/l9+UIQKBgQDuR8ucPNKWcwgNoWOpTnXY7P4glTSex6VpkHfEQtbsc/7UDOsejAwnWFU9gsGus+x2Pp4V+JbhDvS5eqQqRSS1bpjzo5rr5na9ejyFpyP/C/ZduJmZ1a1nQFUG69FX5I+YgAqyBFWFWsBRSjDZnISTG+6gX7YCd1LRtUrkEsFujQKBgQCzUE7TRe2DJ1Z2HJg1b4BtFijJxoEerX99zeGAcUDoM1rF2/p8rmxSWKAopeCTIE90fr7/RGnAiCO43XG75MYxcaAyHjy/+de9U2xHZuOA1JSFc6on16DmuauS33Vq0narc5dXCzJXX/Nk3uRQX6JRXPqQC5omCbNx9cuPVq2e7QKBgCewRbXMW7c7icfbbeIxc2eiceGzeIRJ9L9UlN5X07ymxXdEf5Ui9pNHH0uTj/cteOFpJKO8OEVcXF7YkqeHxMmDlm5efdt1E6oTxijs4g4FTA/oQ41gDfX4vTDd7oyZQWHBUga8uhHwP8BKf0B/1YU7Tc/goUxf26eabtL2XMmxAoGBAKvpoqkLsdq8LDiw0Xzpmcb8J77LgZ9X15NVf40VB5WXJr/rVwuSbmfEcEiIP/bOU17s5VD21iywWQ8zv4bUnu9ocJ2cP8IOVrg88uLB0fwB0yLe8ZOhN7H88HGvq3LutLdL6xyYr3r1kvRyfZJRHd3DtrXDadZuFox7it2xzGNBAoGASg0rCIauq273MoHIFoYQnDmGDm1Jr1Iivo6ggPTyhmu1YkeHIXTDc4jv80W0PefyaJ8AN2joZFiEZFJgBb0u82Qv6XYas/YbLceAtq9QMmnHgzZbN7K8L4UidM7/2iDHOJez/Px6qBcm8Ugee4rmEt41EojYvQTXpDERVjGLR5Q=";
    private static final String SANDBOX_ALIPAY_PUBLIC_KEY = "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAmgtSO8GV5YSl01AWgGWe2xKJ9oDfjzf5vNtJS6SSc5klmGMToVdsi3gmLipN04yzmnEEchmFxsuxKLLhdQuC4d9V74I6CVIZPPHtaSuz/T3EZTHtQIGwF705Yrq1bd63l70iTfkrS0Ry9f72SDZEBBLllXfFo+otChwRRN+UXDd8X/bplV3/cbRncV5yWRnHHCgzQiwpH3ilS+sOmMfdfac0bi/xB7HIU6nUX04VCjAR7itSr0OmU8HC6p20Ubvjs45R6VuR7FMI+OahCd3LDe/ayelScfQ4zavruk4HGx3TDH4hLDA3N+xid5Cu5erLDPHtFXfnQHI4n/opQaXo5wIDAQAB";

    private AliPayChannelGateway gateway;

    @Before
    public void init() {
        gateway = new AliPayChannelGateway();
        ReflectionTestUtils.setField(gateway, "appId", SANDBOX_APP_ID);
        ReflectionTestUtils.setField(gateway, "privateKey", SANDBOX_MERCHANT_PRIVATE_KEY);
        ReflectionTestUtils.setField(gateway, "alipayPublicKey", SANDBOX_ALIPAY_PUBLIC_KEY);
        ReflectionTestUtils.setField(gateway, "gatewayUrl", SANDBOX_GATEWAY);
        ReflectionTestUtils.setField(gateway, "notifyUrl", "");
    }

    /**
     * 当面付扫码预支付（与主链路一致）：真实签名请求沙箱网关，返回二维码串
     */
    @Test
    public void test_prepay_precreate() {
        PaymentOrderModel paymentOrder = PaymentOrderModel.builder()
                .merchantOrderId("SBX-" + System.currentTimeMillis())
                .userId("sandbox-tester")
                .amount(1)
                .channelCode("alipay")
                .build();

        String qrCode = gateway.prepay(paymentOrder);
        log.info("沙箱预支付二维码串: {}", qrCode);
        assertNotNull("沙箱预支付应返回二维码串", qrCode);
        assertTrue("二维码串应为 https 收款码", qrCode.startsWith("https://"));
    }

    /**
     * 主动查询交易状态：未支付订单应返回 success=false（不抛出），验证查询通道
     */
    @Test
    public void test_query_trade_status_unpaid() {
        String outTradeNo = "SBX-QUERY-" + System.currentTimeMillis();
        com.crystal.vshop.model.payment.NotifyResultEntity result =
                gateway.queryTradeStatus(outTradeNo);
        log.info("沙箱交易查询结果: success={} merchantOrderId={}",
                result.isSuccess(), result.getMerchantOrderId());
        assertNotNull(result);
        assertTrue("未支付订单查询应返回 success=false", !result.isSuccess());
    }

}
