package com.crystal.vshop.mapper;

import com.crystal.vshop.entity.ProductPO;
import com.crystal.vshop.entity.ProductSkuPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 商品 DAO
 */
@Mapper
public interface ProductMapper {

    /** 按商品ID查询 */
    ProductPO queryById(@Param("productId") Long productId);

    /** 按来源与外部单号查询（对接幂等检查） */
    ProductPO queryBySourceAndOutNo(@Param("sourceType") String sourceType, @Param("outNo") String outNo);

    /** 分页查询上架商品（按创建时间倒序；saleChannel/deliveryTypes 可空 = 不过滤） */
    List<ProductPO> queryOnShelfPage(@Param("offset") int offset, @Param("size") int size,
                                     @Param("saleChannel") String saleChannel,
                                     @Param("deliveryTypes") List<String> deliveryTypes);

    /** 上架商品总数（售卖侧分页器，过滤参数同上） */
    long countOnShelf(@Param("saleChannel") String saleChannel,
                      @Param("deliveryTypes") List<String> deliveryTypes);

    /** 分页查询全量商品（管理侧，含下架，按创建时间倒序；keyword 模糊匹配商品名、beginTime/endTime 创建时间范围（yyyy-MM-dd，含边界），均可空） */
    List<ProductPO> queryPageAll(@Param("offset") int offset, @Param("size") int size,
                                 @Param("keyword") String keyword,
                                 @Param("beginTime") String beginTime, @Param("endTime") String endTime);

    /** 商品总数（含下架；keyword/时间范围口径与 queryPageAll 一致，管理侧经营统计/分页器） */
    long countAllProducts(@Param("keyword") String keyword,
                          @Param("beginTime") String beginTime, @Param("endTime") String endTime);

    /** 新增商品 */
    void insert(ProductPO productPO);

    /** 新增 SKU */
    void insertSku(ProductSkuPO skuPO);

    /** 上下架状态流转 */
    int updateShelfStatus(@Param("productId") Long productId, @Param("status") String status);

    /** 配置商品退款策略（是否可退 / 时限天数 / auto自动退款 audit管理员审批） */
    int updateRefundConfig(@Param("productId") Long productId, @Param("refundable") Integer refundable,
                           @Param("refundDays") Integer refundDays, @Param("refundMode") String refundMode);

}
