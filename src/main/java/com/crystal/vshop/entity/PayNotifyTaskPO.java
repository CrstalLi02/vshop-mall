package com.crystal.vshop.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 支付通知留痕与重试任务 PO（pay_notify_task 表）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PayNotifyTaskPO {

    /** 自增主键 */
    private Long id;

    /** 渠道编码（mock/wechat/alipay） */
    private String channelCode;

    /** 回调原始报文 */
    private String payload;

    /** 回调 HTTP 头 JSON（微信 V3 验签材料） */
    private String headers;

    /** 0待处理/重试 1成功 2失败放弃 */
    private Integer status;

    /** 已重试次数 */
    private Integer retryCount;

    /** 下次重试时间（DB 端指数退避计算） */
    private Date nextRetryTime;

    /** 最近失败原因 */
    private String errorMsg;

    /** 创建时间（首次回调时间） */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;

}
