package com.crystal.vshop.repository.payment;

import com.crystal.vshop.model.payment.PayNotifyTaskEntity;

import java.util.List;

/**
 * 支付通知留痕与重试repository 接口（domain 定义，infrastructure 适配 pay_notify_task 表）
 * <p>
 * 时间运算统一收口 DB 端（NOW()/DATE_ADD），规避 serverTimezone=UTC 下
 * Java Date 传参的时区偏移问题（对齐超时关单 DATE_SUB 方案）。
 */
public interface IPayNotifyTaskRepository {

    /**
     * 落留痕记录（新回调入场，状态 WAITING，返回含生成主键的对象）
     */
    PayNotifyTaskEntity save(PayNotifyTaskEntity task);

    /**
     * 标记成功闭环
     */
    void markSuccess(Long id);

    /**
     * 标记失败并安排下次重试；abandon=true 时直接失败放弃（不再重试）
     *
     * @param retryCount        累计重试次数（落库回写）
     * @param retryDelayMinutes 下次重试延迟（分钟，DB 端 DATE_ADD(NOW(), INTERVAL ? MINUTE)）
     */
    void markFail(Long id, String errorMsg, int retryCount, int retryDelayMinutes, boolean abandon);

    /**
     * 扫描待重试任务：status=WAITING 且 next_retry_time <= DB NOW()，按 next_retry_time 升序
     */
    List<PayNotifyTaskEntity> queryWaiting(int limit);

}
