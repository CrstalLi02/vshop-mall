package com.crystal.vshop.integration.trade;

import com.crystal.vshop.model.trade.ExpressTrackEntity;

import java.util.List;

/**
 * 物流轨迹网关端口（domain 定义，infrastructure 实现——同 repository 适配 dao）
 * <p>
 * 快递轨迹查询能力出口：默认 Mock 模拟轨迹（模拟运单可演示），
 * 激活快递鸟（trade.express.client=kd_niao）后走真实模型查询。
 * 与支付渠道 port 同构：换实现不动 domain/case。
 */
public interface IExpressTrackAdapter {

    /**
     * 查询物流轨迹（时间升序）
     *
     * @param expressCompanyCode 快递公司编码（SF/YTO/ZTO 等，快递鸟标准编码）
     * @param waybillNo          运单号
     * @return 轨迹列表（无轨迹返回空列表；查询异常抛出由调用方收口）
     */
    List<ExpressTrackEntity> queryTracks(String expressCompanyCode, String waybillNo);

}
