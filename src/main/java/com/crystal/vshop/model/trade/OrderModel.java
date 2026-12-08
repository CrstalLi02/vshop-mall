package com.crystal.vshop.model.trade;

import com.crystal.vshop.model.trade.OrderItemEntity;
import com.crystal.vshop.model.trade.OrderLogEntity;
import com.crystal.vshop.model.trade.vo.OrderAmountVO;
import com.crystal.vshop.model.trade.vo.OrderStatusEnumVO;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

/**
 * 订单业务模型（主单 + 子单 + 状态机流转）
 * <p>
 * 所有状态流转（pay/deliver/cancel/close）的合法性断言收口在业务模型方法内，
 * 非法流转抛 AppException（2103），回调重复投递由幂等断言挡住。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class OrderModel {

    /** 自增主键（数据库生成） */
    private Long id;

    /** 业务订单号（对外唯一标识，幂等键） */
    private String orderNo;

    /** 下单用户 */
    private String userId;

    /** 订单状态 */
    private OrderStatusEnumVO status;

    /** 商品总件数 */
    private Integer productCount;

    /** 金额三元组（单位：分） */
    private OrderAmountVO amount;

    /** 优惠券 ID（优惠快照，未用券为 null） */
    private Long couponId;

    /** 券抵扣金额（分，未用券为 0） */
    private Integer couponAmount;

    /** 关联支付单 ID（payment 域商户单号，支付成功回写） */
    private String payMerchantOrderId;

    /** 支付渠道编码 */
    private String payChannelCode;

    /** 支付时间 */
    private Date payTime;

    /** 发货类型（DeliveryTypeEnumVO.code，取自 SKU） */
    private String deliveryType;

    /** 收件人快照（EXPRESS 商品下单时从地址快照，虚拟商品为 null） */
    private String receiverName;

    /** 收件电话快照 */
    private String receiverPhone;

    /** 收货地址快照（省市区+详细拼接） */
    private String receiverAddress;

    /** 收件邮箱快照（EMAIL 商品下单时快照，发货邮件送达地址；其余商品为 null） */
    private String receiverEmail;

    /** 发货时间 */
    private Date deliveryTime;

    /** 取消/关闭时间 */
    private Date closeTime;

    /** 备注 */
    private String remark;

    /** 子单列表 */
    private List<OrderItemEntity> items;

    /**
     * 支付成功流转：CREATED → PAID（幂等：已支付直接放行，由调用方感知）
     *
     * @return true 本次流转生效；false 幂等跳过（重复回调）
     */
    public boolean pay(String channelCode, String payMerchantOrderId, String operator) {
        if (status == OrderStatusEnumVO.PAID || status == OrderStatusEnumVO.DELIVERED
                || status == OrderStatusEnumVO.COMPLETED) {
            return false;
        }
        assertStatus(OrderStatusEnumVO.CREATED, "支付");
        this.status = OrderStatusEnumVO.PAID;
        this.payChannelCode = channelCode;
        this.payMerchantOrderId = payMerchantOrderId;
        this.payTime = new Date();
        return true;
    }

    /**
     * 发货流转：PAID → DELIVERED（幂等：已发货直接放行）
     *
     * @return true 本次流转生效；false 幂等跳过
     */
    public boolean deliver() {
        if (status == OrderStatusEnumVO.DELIVERED || status == OrderStatusEnumVO.COMPLETED) {
            return false;
        }
        assertStatus(OrderStatusEnumVO.PAID, "发货");
        this.status = OrderStatusEnumVO.DELIVERED;
        this.deliveryTime = new Date();
        return true;
    }

    /**
     * 取消流转：CREATED → CANCELED
     */
    public boolean cancel(String operator) {
        assertStatus(OrderStatusEnumVO.CREATED, "取消");
        this.status = OrderStatusEnumVO.CANCELED;
        this.closeTime = new Date();
        return true;
    }

    /**
     * 退款流转：PAID/DELIVERED → REFUNDED（虚拟商品仅退款，发货产物不收回）
     * 幂等：已退款直接放行
     *
     * @return true 本次流转生效；false 幂等跳过
     */
    public boolean refund() {
        if (status == OrderStatusEnumVO.REFUNDED) {
            return false;
        }
        if (status != OrderStatusEnumVO.PAID && status != OrderStatusEnumVO.DELIVERED) {
            throw new AppException(ResponseCode.ORDER_STATUS_ERROR.getCode(),
                    ResponseCode.ORDER_STATUS_ERROR.getInfo() + "（当前: " + status.getDesc() + "，操作: 退款）");
        }
        this.status = OrderStatusEnumVO.REFUNDED;
        return true;
    }

    /**
     * 状态合法性断言：不满足抛 2103
     */
    public void assertStatus(OrderStatusEnumVO expected, String action) {
        if (this.status != expected) {
            throw new AppException(ResponseCode.ORDER_STATUS_ERROR.getCode(),
                    ResponseCode.ORDER_STATUS_ERROR.getInfo() + "（当前: " + status.getDesc() + "，操作: " + action + "）");
        }
    }

}
