package com.crystal.vshop.service.product.product.strategy;

import com.crystal.vshop.model.product.ProductModel;
import com.crystal.vshop.model.product.ProductCommandEntity;
import com.crystal.vshop.model.product.vo.ProductSourceEnumVO;

/**
 * 通用商品对接策略（业务策略，参考 IPayChannelStrategy 路由模式）
 * <p>
 * 一个来源一个策略实现（local/api_token），实现内聚在service 层（本包）；
 * 外部系统调用经 domain port（integration 定义，infrastructure 实现）触达；
 * 业务服务 ProductService 按 source() 组装路由表，不感知具体来源的包装细节。
 * <p>
 * 幂等约定：同源同外部单号（outNo）重复对接必须复用既有商品，禁止重复创建。
 */
public interface IProductIntegrateStrategy {

    /**
     * 策略所属来源（路由键，ProductSourceEnumVO.code）
     */
    ProductSourceEnumVO source();

    /**
     * 对接商品：按商品所需校验并包装为标准商品落库
     * <p>
     * 幂等：同源同 outNo 已对接 → 直接复用返回既有商品模型，不重复创建
     *
     * @param command 商品命令（标准信息 + 对接信息，扩展信息由本策略自解释）
     * @return 商品模型（含 SKU 列表与对接信息）
     */
    ProductModel integrate(ProductCommandEntity command);

}
