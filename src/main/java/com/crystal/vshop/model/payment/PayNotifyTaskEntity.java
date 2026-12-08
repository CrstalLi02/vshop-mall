package com.crystal.vshop.model.payment;

import com.crystal.vshop.model.payment.vo.PaymentNotifyTaskStatusEnumVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 支付通知留痕与重试任务对象（对标 ruoyi pay_notify_task 思路）
 * <p>
 * 每次渠道回调先落一条留痕（WAITING），回调树执行成功闭环 SUCCESS；
 * 失败由定时任务按指数退避重试，超过上限标记 FAILED 放弃（人工介入）。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PayNotifyTaskEntity {

    /** 自增主键 */
    private Long id;

    /** 渠道编码（PaymentChannelEnumVO.code） */
    private String channelCode;

    /** 回调原始报文 */
    private String payload;

    /** 回调 HTTP 头 JSON（微信 V3 验签材料；可空） */
    private String headers;

    /** 任务状态 */
    private PaymentNotifyTaskStatusEnumVO status;

    /** 已重试次数 */
    private Integer retryCount;

    /** 下次重试时间 */
    private Date nextRetryTime;

    /** 最近失败原因 */
    private String errorMsg;

    /** 创建时间（首次回调时间） */
    private Date createTime;

}
