package com.crystal.vshop.integration.impl;

import com.crystal.vshop.integration.trade.IProductRefundPolicyAdapter;
import com.crystal.vshop.model.trade.RefundPolicyEntity;
import com.crystal.vshop.mapper.ProductMapper;
import com.crystal.vshop.mapper.ProductSkuMapper;
import com.crystal.vshop.entity.ProductPO;
import com.crystal.vshop.entity.ProductSkuPO;
import jakarta.annotation.Resource;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

/**
 * 商品退款策略端口实现（trade 域端口 → product 表适配）
 * <p>
 * SKU → 商品两级回溯：SKU 携带 productId，商品行承载策略三要素；
 * 列缺省（历史数据）按「支持退款 + 7 天 + 自动退款」兜底。
 */
@Component
public class ProductRefundPolicyAdapter implements IProductRefundPolicyAdapter {

    @Resource
    private ProductMapper productMapper;

    @Resource
    private ProductSkuMapper productSkuMapper;

    @Override
    public RefundPolicyEntity queryBySkuId(Long skuId) {
        ProductSkuPO sku = productSkuMapper.queryById(skuId);
        return sku == null ? null : toPolicy(productMapper.queryById(sku.getProductId()));
    }

    @Override
    public RefundPolicyEntity queryByProductId(Long productId) {
        return toPolicy(productMapper.queryById(productId));
    }

    private RefundPolicyEntity toPolicy(ProductPO product) {
        if (product == null) {
            return null;
        }
        return RefundPolicyEntity.builder()
                .refundable(product.getRefundable() == null || product.getRefundable() == 1)
                .refundDays(product.getRefundDays() == null ? 7 : product.getRefundDays())
                .refundMode(StringUtils.isBlank(product.getRefundMode()) ? "auto" : product.getRefundMode())
                .build();
    }

}
