package com.crystal.vshop.integration.product;

import com.crystal.vshop.model.product.ProductCommandEntity;

/**
 * API Token 渠道预检端口（domain 定义，infrastructure 实现——同 repository 适配 dao）
 * <p>
 * 对接 API 售卖服务商品（api_token 来源）时的外部可达性/凭据校验出口：
 * 由 infrastructure/integration/product 实现真实 HTTP 预检（GET 渠道地址携凭据），
 * 凭据无效抛 AppException（2005）阻断对接，避免带病商品售卖后发货必失败。
 */
public interface IApiTokenChannelAdapter {

    /**
     * 预检渠道：地址可达 + 凭据有效
     *
     * @param channel 渠道坐标（apiUrl/appId/appToken/extJson 协议约定）
     * @throws com.crystal.vshop.common.exception.AppException 渠道不可达或凭据无效（2005）
     */
    void verifyChannel(ProductCommandEntity.ChannelInfo channel);

}
