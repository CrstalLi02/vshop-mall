package com.crystal.vshop.model.product;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 下载令牌对象（Redis 令牌载荷：交付时生成，随邮件送达）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class FileTokenEntity {

    /** 交付物文件业务号 */
    private String fileNo;

    /** 交付订单号（下载时校验订单状态） */
    private String orderNo;

}
