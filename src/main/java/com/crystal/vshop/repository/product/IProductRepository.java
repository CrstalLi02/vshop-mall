package com.crystal.vshop.repository.product;

import com.crystal.vshop.model.product.ProductModel;
import com.crystal.vshop.model.product.ProductCommandEntity;
import com.crystal.vshop.model.product.SkuEntity;
import com.crystal.vshop.model.product.vo.ProductStatusEnumVO;

import java.util.List;

/**
 * 商品repository 接口（domain 定义，infrastructure 实现）
 */
public interface IProductRepository {

    /**
     * 创建商品（含 SKU 列表、对接信息与渠道配置），返回商品 ID
     * <p>
     * 幂等兜底：outNo 撞唯一索引 uk_source_out_no 时捕获冲突回查复用（并发双保险）
     */
    Long createProduct(ProductCommandEntity command);

    /**
     * 按来源与外部单号查商品（幂等检查，未对接返回 null）
     */
    ProductModel queryBySourceAndOutNo(String sourceType, String outNo);

    /**
     * 上下架流转（条件更新，商品不存在 affected=0）
     */
    void updateShelfStatus(Long productId, ProductStatusEnumVO targetStatus);

    /**
     * 配置商品退款策略（是否可退 / 支付后 N 天内可退（0=不限）/ auto 自动退款 audit 管理员审批）
     */
    void updateRefundConfig(Long productId, Boolean refundable, Integer refundDays, String refundMode);

    /**
     * 按商品 ID 查模型（含 SKU 列表）；不存在返回 null
     */
    ProductModel queryById(Long productId);

    /**
     * 按 SKU ID 查 SKU 对象；不存在返回 null
     */
    SkuEntity querySkuById(Long skuId);

    /**
     * 分页查询上架商品（售卖侧，按销售范围过滤）
     *
     * @param saleChannel   一级渠道值（null = 不过滤渠道）
     * @param deliveryTypes 交付类型白名单（null/空 = 不过滤类型）
     */
    List<ProductModel> queryOnShelfPage(int page, int size, String saleChannel, List<String> deliveryTypes);

    /**
     * 上架商品总数（售卖侧分页器，按销售范围过滤，参数语义同上）
     */
    long queryOnShelfCount(String saleChannel, List<String> deliveryTypes);

    /**
     * 分页查询全量商品（管理侧，含下架；beginTime/endTime 创建时间范围 yyyy-MM-dd，可空）
     */
    List<ProductModel> queryPageAll(int page, int size, String keyword, String beginTime, String endTime);

    /**
     * 商品总数（含下架，管理侧经营统计/分页器；时间范围口径与 queryPageAll 一致）
     */
    long countAllProducts(String keyword, String beginTime, String endTime);

}
