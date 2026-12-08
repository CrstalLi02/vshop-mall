package com.crystal.vshop.service.product.product;

import com.crystal.vshop.repository.product.IProductRepository;
import com.crystal.vshop.model.product.ProductModel;
import com.crystal.vshop.model.product.ProductCommandEntity;
import com.crystal.vshop.model.product.SaleScopeEntity;
import com.crystal.vshop.model.product.SkuEntity;
import com.crystal.vshop.model.product.vo.ProductSourceEnumVO;
import com.crystal.vshop.model.product.vo.ProductStatusEnumVO;
import com.crystal.vshop.service.product.IProductService;
import com.crystal.vshop.service.product.product.strategy.IProductIntegrateStrategy;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 商品业务服务实现
 * <p>
 * 商品创建策略路由内聚在service 层：按策略 source() 组装路由表（参考 PaymentService
 * Map 注入路由模式），createProduct 依 command.sourceType（ProductSourceEnumVO）
 * 命中对应 IProductIntegrateStrategy 完成包装落库——接口不感知来源差异，
 * 新增商品来源 = 新增一个策略 Bean，零改动。
 * 上架/存在性断言收口在业务内（loadSaleableSku），库存两级扣减的编排由 flow 层串联。
 */
@Slf4j
@Service
public class ProductService implements IProductService {

    private final IProductRepository productRepository;
    private final Map<ProductSourceEnumVO, IProductIntegrateStrategy> strategyMap;

    /** 一级渠道值：当前部署所属销售平台（每个对接系统分配唯一值，商品按此归属隔离） */
    @Value("${trade.sale.channel:default}")
    private String saleChannel;

    /** 二级场景值：同一平台内的业务场景（本期预留，随渠道值一并下发） */
    @Value("${trade.sale.scene:default}")
    private String saleScene;

    /** 允许售卖的交付类型白名单（逗号分隔；空 = 不限制全部可卖） */
    @Value("${trade.sale.allowed-delivery-types:}")
    private String allowedDeliveryTypes;

    public ProductService(IProductRepository productRepository,
                          List<IProductIntegrateStrategy> integrateStrategies) {
        this.productRepository = productRepository;
        this.strategyMap = integrateStrategies.stream()
                .collect(Collectors.toMap(IProductIntegrateStrategy::source, Function.identity()));
        log.info("商品对接策略路由表装配完成. sources={}",
                strategyMap.keySet().stream().map(ProductSourceEnumVO::getCode).toList());
    }

    @Override
    public Long createProduct(ProductCommandEntity command) {
        // 来源未指定缺省本地库配置（与既有本地直建语义对齐）
        if (StringUtils.isBlank(command.getSourceType())) {
            command.setSourceType(ProductSourceEnumVO.LOCAL.getCode());
        }
        // 渠道归属收口：商品落当前部署的一级渠道值（多平台共用交易中台，互不干扰）
        command.setSaleChannel(currentSaleChannel());
        return integrate(command).getId();
    }

    @Override
    public ProductModel queryProduct(Long productId) {
        if (productId == null) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "商品 ID 为空");
        }
        return productRepository.queryById(productId);
    }

    @Override
    public List<ProductModel> queryOnShelfPage(int page, int size) {
        SaleScopeEntity scope = querySaleScope();
        return productRepository.queryOnShelfPage(Math.max(page, 1), Math.min(Math.max(size, 1), 50),
                scope.getSaleChannel(), scope.getDeliveryTypes());
    }

    @Override
    public long queryOnShelfCount() {
        SaleScopeEntity scope = querySaleScope();
        return productRepository.queryOnShelfCount(scope.getSaleChannel(), scope.getDeliveryTypes());
    }

    @Override
    public List<ProductModel> queryPageAll(int page, int size, String keyword, String beginTime, String endTime) {
        // 管理侧全量：不受销售范围过滤（跨渠道运维视角）
        return productRepository.queryPageAll(Math.max(page, 1), Math.min(Math.max(size, 1), 100), keyword, beginTime, endTime);
    }

    @Override
    public long countAllProducts(String keyword, String beginTime, String endTime) {
        return productRepository.countAllProducts(keyword, beginTime, endTime);
    }

    @Override
    public SaleScopeEntity querySaleScope() {
        return SaleScopeEntity.builder()
                .saleChannel(currentSaleChannel())
                .scene(saleScene)
                .deliveryTypes(parseAllowedDeliveryTypes())
                .build();
    }

    @Override
    public SkuEntity loadSaleableSku(Long skuId) {
        SkuEntity sku = productRepository.querySkuById(skuId);
        if (sku == null) {
            throw new AppException(ResponseCode.SKU_NOT_EXIST.getCode(), ResponseCode.SKU_NOT_EXIST.getInfo());
        }
        ProductModel product = productRepository.queryById(sku.getProductId());
        if (product == null) {
            throw new AppException(ResponseCode.PRODUCT_NOT_EXIST.getCode(), ResponseCode.PRODUCT_NOT_EXIST.getInfo());
        }
        // 上架断言收口在业务模型
        product.assertOnShelf();
        // 销售范围断言（渠道隔离兜底）：商品渠道归属 + 交付类型白名单，越范围下单一律拒绝
        SaleScopeEntity scope = querySaleScope();
        if (!scope.getSaleChannel().equals(product.getSaleChannel())) {
            log.warn("商品渠道不在当前平台售卖范围. skuId={} productChannel={} saleChannel={}",
                    skuId, product.getSaleChannel(), scope.getSaleChannel());
            throw new AppException(ResponseCode.PRODUCT_NOT_IN_SALE_SCOPE.getCode(),
                    ResponseCode.PRODUCT_NOT_IN_SALE_SCOPE.getInfo());
        }
        if (!scope.allowsDeliveryType(sku.getDeliveryType())) {
            log.warn("商品交付类型不在当前平台售卖白名单. skuId={} deliveryType={} allowed={}",
                    skuId, sku.getDeliveryType(), scope.getDeliveryTypes());
            throw new AppException(ResponseCode.PRODUCT_NOT_IN_SALE_SCOPE.getCode(),
                    ResponseCode.PRODUCT_NOT_IN_SALE_SCOPE.getInfo());
        }
        return sku;
    }

    @Override
    public void updateShelfStatus(Long productId, boolean onShelf) {
        ProductModel product = productRepository.queryById(productId);
        if (product == null) {
            throw new AppException(ResponseCode.PRODUCT_NOT_EXIST.getCode(), ResponseCode.PRODUCT_NOT_EXIST.getInfo());
        }
        ProductStatusEnumVO target = onShelf ? ProductStatusEnumVO.ON_SHELF : ProductStatusEnumVO.OFF_SHELF;
        if (target == product.getStatus()) {
            log.info("商品状态无变化，幂等跳过. productId={} status={}", productId, target.getCode());
            return;
        }
        productRepository.updateShelfStatus(productId, target);
        log.info("商品上下架流转完成. productId={} status={}", productId, target.getCode());
    }

    @Override
    public void updateRefundConfig(Long productId, Boolean refundable, Integer refundDays, String refundMode) {
        ProductModel product = productRepository.queryById(productId);
        if (product == null) {
            throw new AppException(ResponseCode.PRODUCT_NOT_EXIST.getCode(), ResponseCode.PRODUCT_NOT_EXIST.getInfo());
        }
        if (refundMode != null && !"auto".equals(refundMode) && !"audit".equals(refundMode)) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(),
                    "非法退款方式: " + refundMode + "（仅支持 auto 自动退款 / audit 管理员审批）");
        }
        if (refundDays != null && refundDays < 0) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "退款时限不能为负数（0=不限）");
        }
        productRepository.updateRefundConfig(productId, refundable, refundDays, refundMode);
    }

    /**
     * 对接路由：按来源命中策略并执行（幂等收口在策略模板）
     */
    private ProductModel integrate(ProductCommandEntity command) {
        ProductSourceEnumVO source = ProductSourceEnumVO.matches(command.getSourceType());
        if (source == null) {
            throw new AppException(ResponseCode.PRODUCT_SOURCE_NOT_SUPPORT.getCode(),
                    "不支持的商品对接来源: " + command.getSourceType());
        }
        IProductIntegrateStrategy strategy = strategyMap.get(source);
        if (strategy == null) {
            throw new AppException(ResponseCode.PRODUCT_SOURCE_NOT_SUPPORT.getCode(),
                    "商品对接策略未装配: " + source.getCode());
        }
        return strategy.integrate(command);
    }

    /**
     * 当前部署的一级渠道值（空配置回落 default，与建表默认值对齐）
     */
    private String currentSaleChannel() {
        return StringUtils.isBlank(saleChannel) ? "default" : saleChannel.trim();
    }

    /**
     * 解析交付类型白名单（逗号分隔 → 去空白 → 小写归一，匹配 DeliveryTypeEnumVO.code）
     */
    private List<String> parseAllowedDeliveryTypes() {
        if (StringUtils.isBlank(allowedDeliveryTypes)) {
            return List.of();
        }
        return java.util.Arrays.stream(allowedDeliveryTypes.split(","))
                .map(String::trim)
                .filter(StringUtils::isNotBlank)
                .map(String::toLowerCase)
                .toList();
    }

}
