package com.crystal.vshop.model.agent;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 订单视图对象（agent 域客服查询专用，跨域 port 出参）
 * <p>
 * 业务间零依赖：agent 域工具经 ITradeQueryAdapter 查询 trade 域能力，
 * 出参以本视图承载（infrastructure 实现做模型转换），金额单位保持"分"，
 * 元口径格式化在工具观察文本层完成。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderViewEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 订单号 */
    private String orderNo;

    /** 状态描述（如 待支付/已支付/已发货/已退款） */
    private String statusDesc;

    /** 商品件数 */
    private Integer productCount;

    /** 商品总价（单位：分） */
    private Integer totalPrice;

    /** 优惠总额（单位：分） */
    private Integer discountPrice;

    /** 应付总额（单位：分） */
    private Integer payPrice;

    /** 券抵扣金额（单位：分；未用券为 0） */
    private Integer couponAmount;

    /** 支付渠道编码（未支付为 null） */
    private String payChannelCode;

    /** 支付商户单号（支付回写；未发起支付为 null） */
    private String payMerchantOrderId;

    /** 支付时间（未支付为 null） */
    private Date payTime;

    /** 子单明细（SKU 快照） */
    private List<Item> items;

    /**
     * 子单明细视图
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Item implements Serializable {

        private static final long serialVersionUID = 1L;

        /** SKU 名称快照 */
        private String skuName;

        /** 下单单价快照（单位：分） */
        private Integer unitPrice;

        /** 购买数量 */
        private Integer count;

        /** 子单应付金额（单位：分） */
        private Integer payPrice;

    }

}
