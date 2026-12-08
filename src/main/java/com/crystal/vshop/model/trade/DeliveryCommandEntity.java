package com.crystal.vshop.model.trade;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 发货命令对象（回调树末端触发 / 管理侧手动补发共用）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class DeliveryCommandEntity {

    /** 业务订单号 */
    private String orderNo;

}
