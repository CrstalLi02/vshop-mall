package com.crystal.vshop.mapper;

import com.crystal.vshop.entity.PayNotifyTaskPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 支付通知留痕与重试任务 DAO（时间运算统一 DB 端，规避时区偏移）
 */
@Mapper
public interface PayNotifyTaskMapper {

    /** 新增留痕记录（WAITING） */
    void insert(PayNotifyTaskPO taskPO);

    /** 标记成功（终态 1） */
    int markSuccess(@Param("id") Long id);

    /**
     * 标记失败：abandon=true 写终态 2，否则保持 0 并更新重试次数与下次重试时间
     * （next_retry_time = DB 端 DATE_ADD(NOW(), INTERVAL retryDelayMinutes MINUTE)）
     */
    int markFail(@Param("id") Long id,
                 @Param("errorMsg") String errorMsg,
                 @Param("retryCount") Integer retryCount,
                 @Param("retryDelayMinutes") int retryDelayMinutes,
                 @Param("abandon") boolean abandon);

    /** 查询待处理/重试任务（next_retry_time 已到期的 WAITING 记录，限时条数） */
    List<PayNotifyTaskPO> queryWaiting(@Param("limit") int limit);

}
