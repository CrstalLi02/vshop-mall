package com.crystal.vshop.integration.impl.trade;

import com.crystal.vshop.integration.trade.IExpressTrackAdapter;
import com.crystal.vshop.model.trade.ExpressTrackEntity;
import com.crystal.vshop.integration.gateway.express.KdNiaoExpressTrackGateway;
import com.crystal.vshop.integration.gateway.express.MockExpressTrackGateway;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 物流轨迹端口适配（infrastructure 实现 domain port，委托 express 网关）
 * <p>
 * 按 trade.express.client 选择网关：mock（默认）/ kd_niao（快递鸟真实查询）。
 */
@Component
public class ExpressTrackGatewayAdapter implements IExpressTrackAdapter {

    @Value("${trade.express.client:mock}")
    private String expressClient;

    @Resource
    private MockExpressTrackGateway mockExpressTrackGateway;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private KdNiaoExpressTrackGateway kdNiaoExpressTrackGateway;

    @Override
    public List<ExpressTrackEntity> queryTracks(String expressCompanyCode, String waybillNo) {
        if ("kd_niao".equals(expressClient) && kdNiaoExpressTrackGateway != null) {
            return kdNiaoExpressTrackGateway.queryTracks(expressCompanyCode, waybillNo);
        }
        return mockExpressTrackGateway.queryTracks(expressCompanyCode, waybillNo);
    }

}
