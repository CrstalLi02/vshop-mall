package com.crystal.vshop.service.product;

import com.crystal.vshop.model.product.ProductModel;
import com.crystal.vshop.model.product.ProductCommandEntity;
import com.crystal.vshop.model.product.SaleScopeEntity;
import com.crystal.vshop.model.product.SkuEntity;

import java.util.List;

/**
 * 商品业务服务接口（商品库能力，交易过程的售卖侧视图）
 * <p>
 * 面向交易过程的标准商品能力：创建 → 售卖查询 → 上下架 → 可售断言。
 * 商品的来源差异（本地直建/外部系统包装）不在此暴露：创建时按
 * command.sourceType（ProductSourceEnumVO）路由对应策略，由实现类收口。
 */
public interface IProductService {

    /**
     * 创建商品（含 SKU 定价与库存），返回商品 ID
     * <p>
     * 按 command.sourceType（ProductSourceEnumVO）路由对应创建策略，
     * 未指定缺省 local；幂等由策略收口（同源同外部单号复用既有商品）
     */
    Long createProduct(ProductCommandEntity command);

    /**
     * 商品详情（含 SKU 列表）
     */
    ProductModel queryProduct(Long productId);

    /**
     * 分页查询上架商品（售卖侧，按当前部署销售范围过滤：渠道归属 + 交付类型白名单）
     */
    List<ProductModel> queryOnShelfPage(int page, int size);

    /**
     * 上架商品总数（售卖侧分页器，同销售范围过滤）
     */
    long queryOnShelfCount();

    /**
     * 分页查询全量商品（管理侧，含下架，不受销售范围过滤；beginTime/endTime 创建时间范围 yyyy-MM-dd，可空）
     */
    List<ProductModel> queryPageAll(int page, int size, String keyword, String beginTime, String endTime);

    /**
     * 商品总数（含下架，管理侧经营统计/分页器；时间范围口径与 queryPageAll 一致）
     */
    long countAllProducts(String keyword, String beginTime, String endTime);

    /**
     * 查询当前部署的销售范围（一二级渠道值 + 交付类型白名单）
     * <p>
     * 前端据此裁剪售卖面（建品向导类型、商城展示），后端在下单断言兜底
     */
    SaleScopeEntity querySaleScope();

    /**
     * 装载 SKU 并断言可售：商品存在且上架、SKU 存在
     * <p>
     * 断言失败抛 AppException（错误码 2001/2002/2003）
     */
    SkuEntity loadSaleableSku(Long skuId);

    /**
     * 上下架流转：商品售卖开关（下架商品立即退出可售断言）
     */
    void updateShelfStatus(Long productId, boolean onShelf);

    /**
     * 配置商品退款策略（管理侧）：
     * refundable 是否支持退款（null=不变更语义由调用方决定，此处 null 按支持处理）；
     * refundDays 支付后 N 天内可退（0=不限，null 默认 7）；refundMode auto 自动退款 / audit 管理员审批
     */
    void updateRefundConfig(Long productId, Boolean refundable, Integer refundDays, String refundMode);

}
