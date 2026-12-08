package com.crystal.vshop.model.trade;

import com.crystal.vshop.model.product.vo.DeliveryTypeEnumVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 发货记录对象（虚拟商品产物）
 * <p>
 * 兑换码/权益凭证/物流单号，供用户查询与售后追溯。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class DeliveryRecordEntity {

    /** 自增主键 */
    private Long id;

    /** 订单 ID */
    private Long orderId;

    /** 发货类型（DeliveryTypeEnumVO.code） */
    private String deliveryType;

    /** 发货产物内容（兑换码/权益凭证/物流单号） */
    private String deliveryContent;

    /** 状态：SUCCESS/FAILED */
    private String status;

    /** 发货时间 */
    private Date deliverTime;

    public DeliveryTypeEnumVO deliveryType() {
        return DeliveryTypeEnumVO.matches(deliveryType);
    }

}
