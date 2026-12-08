package com.crystal.vshop.repository.impl;

import com.crystal.vshop.repository.trade.IAftersaleRepository;
import com.crystal.vshop.model.trade.AftersaleEntity;
import com.crystal.vshop.model.trade.vo.AftersaleStatusEnumVO;
import com.crystal.vshop.mapper.TradeAftersaleMapper;
import com.crystal.vshop.entity.TradeAftersalePO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 售后单repository 实现（适配 trade_aftersale 表；PO ↔ Entity 转换）
 */
@Slf4j
@Component
public class TradeAftersaleRepository implements IAftersaleRepository {

    @Resource
    private TradeAftersaleMapper tradeAftersaleMapper;

    @Override
    public AftersaleEntity save(AftersaleEntity aftersale) {
        TradeAftersalePO po = TradeAftersalePO.builder()
                .afterSaleNo(aftersale.getAfterSaleNo())
                .orderNo(aftersale.getOrderNo())
                .userId(aftersale.getUserId())
                .refundAmount(aftersale.getRefundAmount())
                .reason(aftersale.getReason())
                .status(aftersale.getStatus().getCode())
                .build();
        tradeAftersaleMapper.insert(po);
        aftersale.setId(po.getId());
        return aftersale;
    }

    @Override
    public AftersaleEntity queryByAfterSaleNo(String afterSaleNo) {
        return toEntity(tradeAftersaleMapper.queryByAfterSaleNo(afterSaleNo));
    }

    @Override
    public AftersaleEntity queryApplyingByOrderNo(String orderNo) {
        return toEntity(tradeAftersaleMapper.queryApplyingByOrderNo(orderNo));
    }

    @Override
    public List<AftersaleEntity> queryByUserId(String userId, int limit) {
        return tradeAftersaleMapper.queryByUserId(userId, limit).stream().map(this::toEntity).toList();
    }

    @Override
    public List<AftersaleEntity> queryPageAll(int page, int size, String keyword, Integer status, String beginTime, String endTime) {
        return tradeAftersaleMapper.queryPageAll((Math.max(page, 1) - 1) * Math.max(size, 1), Math.max(size, 1),
                        keyword == null || keyword.isBlank() ? null : keyword.trim(), status,
                        beginTime == null || beginTime.isBlank() ? null : beginTime.trim(),
                        endTime == null || endTime.isBlank() ? null : endTime.trim())
                .stream().map(this::toEntity).toList();
    }

    @Override
    public long countPageAll(String keyword, Integer status, String beginTime, String endTime) {
        return tradeAftersaleMapper.countPageAll(keyword == null || keyword.isBlank() ? null : keyword.trim(), status,
                beginTime == null || beginTime.isBlank() ? null : beginTime.trim(),
                endTime == null || endTime.isBlank() ? null : endTime.trim());
    }

    @Override
    public void markSuccess(String afterSaleNo, String refundNo) {
        tradeAftersaleMapper.markSuccess(afterSaleNo, refundNo);
    }

    @Override
    public void markProcessing(String afterSaleNo, String refundNo) {
        tradeAftersaleMapper.markProcessing(afterSaleNo, refundNo);
    }

    @Override
    public void markFailed(String afterSaleNo, String failReason) {
        tradeAftersaleMapper.markFailed(afterSaleNo, failReason);
    }

    @Override
    public int markReject(String afterSaleNo, String failReason) {
        return tradeAftersaleMapper.markReject(afterSaleNo, failReason);
    }

    private AftersaleEntity toEntity(TradeAftersalePO po) {
        if (po == null) {
            return null;
        }
        return AftersaleEntity.builder()
                .id(po.getId())
                .afterSaleNo(po.getAfterSaleNo())
                .orderNo(po.getOrderNo())
                .userId(po.getUserId())
                .refundAmount(po.getRefundAmount())
                .reason(po.getReason())
                .status(AftersaleStatusEnumVO.valueOfCode(po.getStatus()))
                .refundNo(po.getRefundNo())
                .failReason(po.getFailReason())
                .refundTime(po.getRefundTime())
                .build();
    }

}
