package com.crystal.vshop.service.trade.logistics;

import com.crystal.vshop.integration.trade.IExpressTrackAdapter;
import com.crystal.vshop.repository.trade.IOrderRepository;
import com.crystal.vshop.model.trade.OrderModel;
import com.crystal.vshop.model.trade.DeliveryRecordEntity;
import com.crystal.vshop.model.trade.ExpressTrackEntity;
import com.crystal.vshop.service.trade.IExpressTrackService;
import com.crystal.vshop.model.product.vo.DeliveryTypeEnumVO;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 物流轨迹业务服务实现（内聚分包 service/logistics）
 * <p>
 * 编排：订单归属校验（防越权查他人轨迹）→ 发货记录取运单号（EXPRESS 交付）
 * → 渠道轨迹查询（Mock 模拟 / 快递鸟真实，经 IExpressTrackAdapter 适配层）。
 */
@Slf4j
@Service
public class ExpressTrackService implements IExpressTrackService {

    /** 模拟运单的默认快递公司编码（顺丰） */
    private static final String DEFAULT_EXPRESS_CODE = "SF";

    @Resource
    private IOrderRepository orderRepository;

    @Resource
    private IExpressTrackAdapter expressTrackAdapter;

    @Override
    public List<ExpressTrackEntity> queryByOrderNo(String userId, String orderNo) {
        // 1. 订单归属校验（防越权查他人物流）
        OrderModel order = orderRepository.queryByOrderNoAndUser(orderNo, userId);
        if (order == null) {
            throw new AppException(ResponseCode.ORDER_NOT_EXIST.getCode(), ResponseCode.ORDER_NOT_EXIST.getInfo());
        }
        if (!DeliveryTypeEnumVO.EXPRESS.getCode().equals(order.getDeliveryType())) {
            // 虚拟交付无物流轨迹
            return List.of();
        }

        // 2. 发货记录取运单号（发货补偿异步，未发货返回空轨迹）
        List<DeliveryRecordEntity> records = orderRepository.queryDeliveryRecords(order.getId());
        if (records == null || records.isEmpty()) {
            log.info("物流轨迹查询：订单未发货. orderNo={}", orderNo);
            return List.of();
        }

        // 3. 渠道轨迹查询（取最近一条发货记录）
        DeliveryRecordEntity record = records.get(records.size() - 1);
        List<ExpressTrackEntity> tracks = expressTrackAdapter.queryTracks(DEFAULT_EXPRESS_CODE, record.getDeliveryContent());
        log.info("物流轨迹查询完成. orderNo={} waybillNo={} trackCount={}",
                orderNo, record.getDeliveryContent(), tracks.size());
        return tracks;
    }

}
