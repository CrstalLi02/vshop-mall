package com.crystal.vshop.integration.gateway.express;

import com.crystal.vshop.model.trade.ExpressTrackEntity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 模拟物流轨迹网关（trade.express.client=mock，默认装配）
 * <p>
 * 按运单号 + 当前时间生成模拟轨迹（揽收 → 运输 → 派送 → 签收，倒推时间轴），
 * 配合 ExpressDeliveryHandler 模拟运单完成演示闭环；
 * 激活快递鸟后由 KdNiaoExpressTrackGateway 接管（同 port 换实现）。
 */
@Slf4j
@Component
public class MockExpressTrackGateway {

    private static final String[] STATIONS = {
            "【杭州市】快件已揽收",
            "【杭州市】快件离开杭州转运中心，发往上海转运中心",
            "【上海市】快件到达上海转运中心",
            "【上海市】快件派送中，快递员正在为您派送",
            "【上海市】快件已签收，感谢使用"
    };

    /** 每段轨迹间隔分钟数（倒推时间轴） */
    private static final long STEP_MINUTES = 90;

    public List<ExpressTrackEntity> queryTracks(String expressCompanyCode, String waybillNo) {
        Date now = new Date();
        List<ExpressTrackEntity> tracks = new ArrayList<>();
        for (int i = STATIONS.length - 1; i >= 0; i--) {
            long offset = (long) (STATIONS.length - 1 - i) * STEP_MINUTES * 60 * 1000;
            tracks.add(ExpressTrackEntity.builder()
                    .acceptTime(new Date(now.getTime() - offset))
                    .acceptStation(STATIONS[i])
                    .state(i == STATIONS.length - 1 ? "3" : "2")
                    .build());
        }
        log.info("[模拟物流] 轨迹生成. waybillNo={} trackCount={}", waybillNo, tracks.size());
        return tracks;
    }

}
