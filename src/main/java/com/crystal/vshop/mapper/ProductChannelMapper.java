package com.crystal.vshop.mapper;

import com.crystal.vshop.entity.ProductChannelPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * API 渠道商品配置 DAO
 */
@Mapper
public interface ProductChannelMapper {

    /** 按 SKU 查询渠道交付配置（发货类型 channel_api 时使用） */
    ProductChannelPO queryBySkuId(@Param("skuId") Long skuId);

    /** 新增渠道配置（商品对接时随 SKU 落库） */
    void insert(ProductChannelPO productChannelPO);

}
