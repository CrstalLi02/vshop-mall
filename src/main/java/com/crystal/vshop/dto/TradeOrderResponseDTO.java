package com.crystal.vshop.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

/**
 * 订单详情/分页响应
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TradeOrderResponseDTO {

    /** 自增订单 ID */
    private Long orderId;

    /** 业务订单号 */
    private String orderNo;

    /** 买家用户 ID（管理侧可见，用户侧接口冗余为本人） */
    private String userId;

    /** 状态：CREATED/PAID/DELIVERED/COMPLETED/CANCELED/CLOSED */
    private String status;

    /** 商品总件数 */
    private Integer productCount;

    /** 商品总价（分） */
    private Integer totalPrice;

    /** 优惠总额（分） */
    private Integer discountPrice;

    /** 应付总额（分） */
    private Integer payPrice;

    /** 优惠券 ID（优惠快照） */
    private Long couponId;

    /** 券抵扣金额（分） */
    private Integer couponAmount;

    /** 支付渠道编码 */
    private String payChannelCode;

    /** 支付时间 */
    private Date payTime;

    /** 发货类型 */
    private String deliveryType;

    /** 发货时间 */
    private Date deliveryTime;

    /** 收件人快照（实物发货，虚拟商品为 null） */
    private String receiverName;

    /** 收件电话快照（实物发货） */
    private String receiverPhone;

    /** 收货地址快照（实物发货） */
    private String receiverAddress;

    /** 收件邮箱快照（EMAIL 商品发货邮箱） */
    private String receiverEmail;

    /** 订单商品退款策略（首 SKU 关联商品配置；缺失为 null 前端按可退兜底） */
    private RefundPolicyDTO refundPolicy;

    /** 子单列表 */
    private List<ItemDTO> items;

    /** 发货记录（虚拟产物：兑换码/权益凭证） */
    private List<DeliveryDTO> deliveries;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class RefundPolicyDTO {

        /** 是否支持退款 */
        private Boolean refundable;

        /** 退款时限（支付后 N 天内可申请，0=不限） */
        private Integer refundDays;

        /** 退款方式：auto 自动退款 / audit 管理员审批 */
        private String refundMode;

    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ItemDTO {

        private Long skuId;
        private String skuName;
        /** 所属商品名称（查询侧回填，订单列表/详情展示规格名对应的具体商品） */
        private String productName;
        private Integer count;
        private Integer unitPrice;
        private Integer payPrice;

    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class DeliveryDTO {

        private String deliveryType;
        private String deliveryContent;
        private String status;
        private Date deliverTime;

    }

}
