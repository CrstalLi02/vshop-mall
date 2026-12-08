package com.crystal.vshop.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 商品持久化对象（product）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductPO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 自增主键 */
    private Long id;

    /** 商品名称 */
    private String productName;

    /** 商品描述 */
    private String description;

    /** 默认发货类型：virtual_code/virtual_rights/express */
    private String deliveryType;

    /** 状态：ON_SHELF/OFF_SHELF */
    private String status;

    /** 对接来源：local/api_token */
    private String sourceType;

    /** 销售平台渠道（一级渠道值，对接系统分配唯一值；default=未分配） */
    private String saleChannel;

    /** 外部商品唯一标识（幂等键，本地直建为 null） */
    private String outNo;

    /** 商品级扩展信息 JSON（对接策略自解释） */
    private String extJson;

    /** 是否支持退款：0不支持（虚拟商品售出即消耗）1支持 */
    private Integer refundable;

    /** 退款时限（支付成功后 N 天内可申请，0=不限） */
    private Integer refundDays;

    /** 退款方式：auto 自动退款 / audit 管理员审批 */
    private String refundMode;

    /** 创建时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;

}
