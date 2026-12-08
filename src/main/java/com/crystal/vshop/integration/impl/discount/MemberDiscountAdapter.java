package com.crystal.vshop.integration.impl.discount;

import com.crystal.vshop.integration.trade.IMemberDiscountAdapter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 会员折扣查询端口实现（当前统一无折扣）
 * <p>
 * member 域沉淀后替换为真实会员等级折扣实现，价格责任链零改动。
 */
@Slf4j
@Component
public class MemberDiscountAdapter implements IMemberDiscountAdapter {

    @Override
    public int discountRate(String userId) {
        // 会员体系尚未沉淀：统一无折扣（100 = 原价）
        return 100;
    }

}
