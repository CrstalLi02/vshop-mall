package com.crystal.vshop.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * API 渠道商品配置 PO（product_channel 表）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductChannelPO {

    /** 自增主键 */
    private Long id;

    /** 关联商品 SKU */
    private Long skuId;

    /** 渠道名称 */
    private String channelName;

    /** 渠道交付 API 地址（POST） */
    private String apiUrl;

    /** 渠道应用 ID（请求头 X-App-Id） */
    private String appId;

    /** 渠道凭据（请求头 X-App-Token） */
    private String appToken;

    /** 扩展配置 JSON（预留：超时/重试/参数模板） */
    private String extJson;

    /** ENABLE 启用 / DISABLE 停用 */
    private String status;

    /** 创建时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;

}
