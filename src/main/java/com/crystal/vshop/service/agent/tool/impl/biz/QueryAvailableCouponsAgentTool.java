package com.crystal.vshop.service.agent.tool.impl.biz;

import com.crystal.vshop.integration.agent.ITradeQueryAdapter;
import com.crystal.vshop.model.agent.AgentCardEntity;
import com.crystal.vshop.model.agent.CouponViewEntity;
import com.crystal.vshop.service.agent.tool.AbstractAgentTool;
import com.crystal.vshop.service.agent.tool.ToolContext;
import com.crystal.vshop.service.agent.tool.ToolInputSchema;
import com.crystal.vshop.service.agent.tool.ToolSupport;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * query_available_coupons 工具：查当前可领券活动（公开数据）
 */
@Component("query_available_coupons")
public class QueryAvailableCouponsAgentTool extends AbstractAgentTool {

    private static final int LIMIT = 10;

    @Resource
    private ITradeQueryAdapter tradeQueryAdapter;

    @Override
    public String name() {
        return "query_available_coupons";
    }

    @Override
    public String description() {
        return "查询当前可以领取的优惠券活动（面额/门槛/有效期/剩余数量），无参数。";
    }

    @Override
    public ToolInputSchema inputSchema() {
        return ToolInputSchema.empty();
    }

    @Override
    public String execute(String arguments, ToolContext context) {
        List<CouponViewEntity> coupons = tradeQueryAdapter.queryAvailableCoupons(LIMIT);
        if (coupons.isEmpty()) {
            return "当前没有可领取的优惠券活动";
        }
        for (CouponViewEntity coupon : coupons) {
            context.emitCard(AgentCardEntity.coupon(
                    coupon.getCouponId(),
                    coupon.getCouponName(),
                    coupon.getDeductAmount(),
                    coupon.getMinSpend(),
                    null == coupon.getValidEnd() ? null : coupon.getValidEnd().getTime(),
                    coupon.getRemainingCount()));
        }
        StringBuilder sb = new StringBuilder("可领取的优惠券:\n");
        for (CouponViewEntity coupon : coupons) {
            sb.append("- ").append(coupon.getCouponName())
                    .append(" | 抵扣 ").append(ToolSupport.yuan(coupon.getDeductAmount()))
                    .append(" | 门槛 满 ").append(ToolSupport.yuan(coupon.getMinSpend()))
                    .append(" | 剩余 ").append(coupon.getRemainingCount()).append(" 张")
                    .append(" | 有效期 ").append(ToolSupport.time(coupon.getValidStart()))
                    .append(" ~ ").append(ToolSupport.time(coupon.getValidEnd())).append('\n');
        }
        return ToolSupport.clip(sb.toString(), 3000);
    }

}
