package com.crystal.vshop.integration.impl.product;

import com.crystal.vshop.integration.product.IApiTokenChannelAdapter;
import com.crystal.vshop.model.product.ProductCommandEntity;
import com.crystal.vshop.integration.gateway.apitoken.ApiTokenChannelGateway;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * API Token 渠道预检端口实现（业务 port 只在 integration 实现——同 repository 适配 dao）
 * <p>
 * 纯委托 ApiTokenChannelGateway 封装的外部售卖服务预检能力，不含业务逻辑；
 * 网关的 IllegalStateException 转译为业务异常（2005 渠道配置无效），阻断带病对接。
 */
@Slf4j
@Component
public class ApiTokenChannelAdapter implements IApiTokenChannelAdapter {

    @Resource
    private ApiTokenChannelGateway apiTokenChannelGateway;

    @Override
    public void verifyChannel(ProductCommandEntity.ChannelInfo channel) {
        try {
            apiTokenChannelGateway.verifyChannel(channel);
        } catch (IllegalStateException e) {
            throw new AppException(ResponseCode.PRODUCT_CHANNEL_INVALID.getCode(), e.getMessage());
        }
    }

}
