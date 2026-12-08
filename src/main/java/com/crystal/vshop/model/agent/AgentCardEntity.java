package com.crystal.vshop.model.agent;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Map;

/**
 * Agent 导购卡片对象（工具执行时经 ToolContext.onCard 推送给宿主）
 * <p>
 * 业务工具查询到商品/优惠券数据后，除文本观察外同步推送结构化卡片，
 * 由 flow 层透传、controller 层转 SSE "card" 事件，前端渲染可操作的导购卡片
 * （去购买 / 立即领取）。卡片只承载数据，写操作仍由用户点击触发——AI 不直接执行。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentCardEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 卡片类型：product 商品 / coupon 可领券 / my_coupon 我的券 */
    private String type;

    /** 卡片数据（字段与前端渲染约定，金额单位：分） */
    private Map<String, Object> data;

    public static AgentCardEntity product(Long productId, String productName, String deliveryType,
                                          Integer minPrice, Integer sales) {
        return AgentCardEntity.builder()
                .type("product")
                .data(Map.ofEntries(
                        Map.entry("productId", productId),
                        Map.entry("productName", null == productName ? "" : productName),
                        Map.entry("deliveryType", null == deliveryType ? "" : deliveryType),
                        Map.entry("minPrice", null == minPrice ? 0 : minPrice),
                        Map.entry("sales", null == sales ? 0 : sales)))
                .build();
    }

    public static AgentCardEntity coupon(Long couponId, String couponName, Integer deductAmount,
                                         Integer minSpend, Long validEnd, Integer remainingCount) {
        return AgentCardEntity.builder()
                .type("coupon")
                .data(Map.ofEntries(
                        Map.entry("couponId", couponId),
                        Map.entry("couponName", null == couponName ? "" : couponName),
                        Map.entry("deductAmount", null == deductAmount ? 0 : deductAmount),
                        Map.entry("minSpend", null == minSpend ? 0 : minSpend),
                        Map.entry("validEnd", null == validEnd ? "" : validEnd),
                        Map.entry("remainingCount", null == remainingCount ? 0 : remainingCount)))
                .build();
    }

    public static AgentCardEntity myCoupon(String couponName, Integer deductAmount,
                                           Integer minSpend, String statusDesc) {
        return AgentCardEntity.builder()
                .type("my_coupon")
                .data(Map.ofEntries(
                        Map.entry("couponName", null == couponName ? "" : couponName),
                        Map.entry("deductAmount", null == deductAmount ? 0 : deductAmount),
                        Map.entry("minSpend", null == minSpend ? 0 : minSpend),
                        Map.entry("statusDesc", null == statusDesc ? "" : statusDesc)))
                .build();
    }

}
