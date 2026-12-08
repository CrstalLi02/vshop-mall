package com.crystal.vshop.repository.impl;

import com.crystal.vshop.repository.payment.IPayNotifyTaskRepository;
import com.crystal.vshop.model.payment.PayNotifyTaskEntity;
import com.crystal.vshop.model.payment.vo.PaymentNotifyTaskStatusEnumVO;
import com.crystal.vshop.mapper.PayNotifyTaskMapper;
import com.crystal.vshop.entity.PayNotifyTaskPO;
import com.alibaba.fastjson.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 支付通知留痕与重试repository 实现（适配 pay_notify_task 表，不含业务逻辑）
 */
@Slf4j
@Repository
public class PayNotifyTaskRepository implements IPayNotifyTaskRepository {

    @Resource
    private PayNotifyTaskMapper payNotifyTaskMapper;

    @Override
    public PayNotifyTaskEntity save(PayNotifyTaskEntity task) {
        PayNotifyTaskPO po = PayNotifyTaskPO.builder()
                .channelCode(task.getChannelCode())
                .payload(task.getPayload())
                .headers(task.getHeaders())
                .status(PaymentNotifyTaskStatusEnumVO.WAITING.getCode())
                .retryCount(0)
                .build();
        payNotifyTaskMapper.insert(po);

        task.setId(po.getId());
        task.setStatus(PaymentNotifyTaskStatusEnumVO.WAITING);
        task.setRetryCount(0);
        return task;
    }

    @Override
    public void markSuccess(Long id) {
        payNotifyTaskMapper.markSuccess(id);
    }

    @Override
    public void markFail(Long id, String errorMsg, int retryCount, int retryDelayMinutes, boolean abandon) {
        payNotifyTaskMapper.markFail(id, errorMsg, retryCount, retryDelayMinutes, abandon);
    }

    @Override
    public List<PayNotifyTaskEntity> queryWaiting(int limit) {
        List<PayNotifyTaskPO> poList = payNotifyTaskMapper.queryWaiting(limit);
        return poList.stream().map(this::toEntity).toList();
    }

    private PayNotifyTaskEntity toEntity(PayNotifyTaskPO po) {
        return PayNotifyTaskEntity.builder()
                .id(po.getId())
                .channelCode(po.getChannelCode())
                .payload(po.getPayload())
                .headers(po.getHeaders())
                .status(toStatus(po.getStatus()))
                .retryCount(po.getRetryCount())
                .nextRetryTime(po.getNextRetryTime())
                .errorMsg(po.getErrorMsg())
                .createTime(po.getCreateTime())
                .build();
    }

    private PaymentNotifyTaskStatusEnumVO toStatus(Integer code) {
        for (PaymentNotifyTaskStatusEnumVO status : PaymentNotifyTaskStatusEnumVO.values()) {
            if (status.getCode() == code) {
                return status;
            }
        }
        return PaymentNotifyTaskStatusEnumVO.WAITING;
    }

}
