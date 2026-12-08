package com.crystal.vshop.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 销售范围响应（一二级渠道值体系的对外快照）
 * <p>
 * 前端据此裁剪售卖面：建品向导只显示白名单内交付类型、商城只展示白名单商品；
 * 空白名单 = 不限制全部类型。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SaleScopeResponseDTO {

    /** 一级渠道值（当前部署所属平台，如 vshop） */
    private String saleChannel;

    /** 二级场景值（预留） */
    private String scene;

    /** 允许售卖的交付类型白名单（DeliveryTypeEnumVO.code；空 = 不限制） */
    private List<String> deliveryTypes;

}
