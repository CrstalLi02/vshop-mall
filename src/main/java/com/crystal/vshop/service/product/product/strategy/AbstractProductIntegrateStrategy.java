package com.crystal.vshop.service.product.product.strategy;

import com.crystal.vshop.repository.product.IProductRepository;
import com.crystal.vshop.model.product.ProductModel;
import com.crystal.vshop.model.product.ProductCommandEntity;
import com.crystal.vshop.model.product.vo.ProductSourceEnumVO;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

/**
 * 商品对接策略抽象骨架（模板方法：幂等收口）
 * <p>
 * 幂等双保险之一（check）：同源同外部单号已对接 → 复用返回，不再进入包装落库；
 * 之二（guard）：repository落库依赖 product 表唯一索引 uk_source_out_no，
 * 并发撞号由repository捕获冲突后回查复用（见 ProductRepository#createProduct）。
 * 子类只关心「按商品所需校验并包装」，不重复实现幂等。
 */
@Slf4j
public abstract class AbstractProductIntegrateStrategy implements IProductIntegrateStrategy {

    @Resource
    protected IProductRepository productRepository;

    @Override
    public ProductModel integrate(ProductCommandEntity command) {
        // 幂等：外部商品以 outNo 为准（本地直建可空，空不做复用）
        if (StringUtils.isNotBlank(command.getOutNo())) {
            ProductModel existing = productRepository.queryBySourceAndOutNo(source().getCode(), command.getOutNo());
            if (existing != null) {
                log.info("商品已对接，幂等复用. source={} outNo={} productId={}",
                        source().getCode(), command.getOutNo(), existing.getId());
                return existing;
            }
        }

        ProductCommandEntity wrapped = wrap(command);
        Long productId = productRepository.createProduct(wrapped);
        log.info("商品对接完成. source={} outNo={} productId={}",
                source().getCode(), wrapped.getOutNo(), productId);
        return productRepository.queryById(productId);
    }

    /**
     * 按商品所需校验并包装标准商品命令（子类实现）
     * <p>
     * 约定：子类负责补齐 source()/deliveryType 等路由语义与扩展信息合法性；
     * 返回的命令直接交由repository落库（含扩展信息与渠道配置）。
     */
    protected abstract ProductCommandEntity wrap(ProductCommandEntity command);

    /**
     * 标准售卖信息断言（商品名/SKU 规格名/售价/库存，全来源通用）
     */
    protected void assertStandardInfo(ProductCommandEntity command) {
        if (StringUtils.isBlank(command.getProductName())
                || command.getSkus() == null || command.getSkus().isEmpty()) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "商品名或 SKU 列表为空");
        }
        for (ProductCommandEntity.SkuItem sku : command.getSkus()) {
            if (StringUtils.isBlank(sku.getSkuName()) || sku.getPrice() == null || sku.getPrice() <= 0) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "SKU 规格名或售价非法");
            }
            if (sku.getStock() == null || sku.getStock() < 0) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "SKU 库存非法");
            }
        }
    }

}
