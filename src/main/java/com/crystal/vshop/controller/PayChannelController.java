package com.crystal.vshop.controller;

import com.crystal.vshop.dto.PayChannelResponseDTO;
import com.crystal.vshop.common.response.Response;
import com.crystal.vshop.common.enums.ResponseCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.Map;
import java.util.List;

/**
 * 支付渠道展示入站适配器
 * <p>
 * 收银台可见渠道由 trade.pay.visible-channels 配置驱动（环境键 TRADE_PAY_CHANNELS），
 * 前端按本接口下发列表渲染支付方式——配置裁剪展示，不影响渠道装配与资金安全。
 * 游客可访问（逛店可见收银方式）。
 */
@Slf4j
@RestController
@CrossOrigin
@RequestMapping("/api/v1/trade")
public class PayChannelController {

    /** 渠道编码 → 展示名（未知编码原样回显） */
    private static final Map<String, String> CHANNEL_NAMES = Map.of(
            "mock", "余额模拟支付",
            "alipay", "支付宝",
            "wechat", "微信支付",
            "ltzf", "蓝兔支付",
            "xunhupay", "虎皮椒支付"
    );

    @Value("${trade.pay.visible-channels:mock,alipay,wechat}")
    private String visibleChannels;

    /**
     * 可用支付方式列表（免登录）
     * <p>
     * 调试：GET /api/v1/trade/pay-channels
     */
    @GetMapping("/pay-channels")
    public Response<List<PayChannelResponseDTO>> payChannels() {
        List<PayChannelResponseDTO> channels = Arrays.stream(visibleChannels.split(","))
                .map(String::trim)
                .filter(code -> !code.isEmpty())
                .map(code -> PayChannelResponseDTO.builder()
                        .code(code)
                        .name(CHANNEL_NAMES.getOrDefault(code, code))
                        .build())
                .toList();
        return Response.<List<PayChannelResponseDTO>>builder()
                .code(ResponseCode.SUCCESS.getCode())
                .info(ResponseCode.SUCCESS.getInfo())
                .data(channels)
                .build();
    }

}
