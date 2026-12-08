package com.crystal.vshop.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 支付渠道展示项（收银台可见渠道，配置驱动）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PayChannelResponseDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 渠道编码（下单 payChannel 参数值） */
    private String code;

    /** 展示名称 */
    private String name;

}
