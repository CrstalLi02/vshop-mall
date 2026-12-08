package com.crystal.vshop.mapper;

import com.crystal.vshop.entity.ProductSkuPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * SKU DAO
 */
@Mapper
public interface ProductSkuMapper {

    /** 按 SKU ID 查询 */
    ProductSkuPO queryById(@Param("skuId") Long skuId);

    /** 按商品查询 SKU 列表 */
    List<ProductSkuPO> queryByProductId(@Param("productId") Long productId);

    /**
     * 权威扣减库存（条件更新防超卖）：affected = 1 成功，0 库存不足
     */
    int deductStock(@Param("skuId") Long skuId, @Param("count") int count);

    /**
     * 回补库存
     */
    int restoreStock(@Param("skuId") Long skuId, @Param("count") int count);

    /**
     * 统计引用指定交付物文件（ext_json fileNo 快照）的 SKU 数（文件删除引用保护）
     */
    long countByExtFileNo(@Param("fileNo") String fileNo);

}
