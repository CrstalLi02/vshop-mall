package com.crystal.vshop.service.trade.aftersale;

import com.crystal.vshop.integration.trade.IOrderNoGeneratorAdapter;
import com.crystal.vshop.integration.trade.IProductRefundPolicyAdapter;
import com.crystal.vshop.repository.trade.IAftersaleRepository;
import com.crystal.vshop.repository.trade.IOrderRepository;
import com.crystal.vshop.model.trade.OrderModel;
import com.crystal.vshop.model.trade.AftersaleEntity;
import com.crystal.vshop.model.trade.RefundPolicyEntity;
import com.crystal.vshop.model.trade.vo.AftersaleStatusEnumVO;
import com.crystal.vshop.model.trade.vo.OrderStatusEnumVO;
import com.crystal.vshop.service.trade.IAftersaleService;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

/**
 * 售后业务服务实现（仅退款；内聚分包 service/aftersale）
 * <p>
 * 退款策略（商品级配置，管理侧维护）：
 * · refundable=false 的商品（虚拟商品售出即消耗）直接拒绝退款（2121）；
 * · refund_days>0 时按支付时间校验时限，超期拒绝（2122）；
 * · refund_mode=audit 落「待审核」挂单等管理员审批，auto 直落「申请中」走渠道退款。
 * 状态机：AUDIT/APPLY → SUCCESS（退款成功闭环）/ FAILED（渠道拒绝/异常，可重新申请）/ REJECT（审批拒绝）；
 * 订单 REFUNDED 流转收口在 markSuccess（PAID/DELIVERED → REFUNDED，业务模型断言 + 条件更新幂等）。
 * 渠道退款执行属 payment 域，由 case 编排协调（跨域不内聚在本服务）。
 */
@Slf4j
@Service
public class AftersaleService implements IAftersaleService {

    /** 售后单号前缀 */
    private static final String AFTER_SALE_NO_PREFIX = "AS";

    /** 售后单查询默认条数 */
    private static final int DEFAULT_QUERY_LIMIT = 20;

    /** 一天的毫秒数（退款时限计算） */
    private static final long ONE_DAY_MILLIS = 24L * 60 * 60 * 1000;

    @Resource
    private IAftersaleRepository aftersaleRepository;

    @Resource
    private IOrderRepository orderRepository;

    @Resource
    private IOrderNoGeneratorAdapter orderNoGeneratorAdapter;

    @Resource
    private IProductRefundPolicyAdapter refundPolicyAdapter;

    /** 用户售后单查询条数上限（可配置） */
    @Value("${trade.aftersale.query-limit:20}")
    private int queryLimit;

    @Override
    public AftersaleEntity apply(String userId, String orderNo, String reason) {
        // 订单归属与状态校验（防越权/防非法状态退款）
        OrderModel order = orderRepository.queryByOrderNoAndUser(orderNo, userId);
        if (order == null) {
            throw new AppException(ResponseCode.ORDER_NOT_EXIST.getCode(), ResponseCode.ORDER_NOT_EXIST.getInfo());
        }
        if (order.getStatus() != OrderStatusEnumVO.PAID && order.getStatus() != OrderStatusEnumVO.DELIVERED) {
            throw new AppException(ResponseCode.ORDER_STATUS_ERROR.getCode(),
                    ResponseCode.ORDER_STATUS_ERROR.getInfo() + "（当前: " + order.getStatus().getDesc() + "，操作: 申请退款）");
        }

        // 防重复申请：同一订单同一时刻仅一张处理中售后单（历史 FAILED/REJECT 可重新申请）
        AftersaleEntity applying = aftersaleRepository.queryApplyingByOrderNo(orderNo);
        if (applying != null) {
            throw new AppException(ResponseCode.AFTER_SALE_REPEAT.getCode(), ResponseCode.AFTER_SALE_REPEAT.getInfo());
        }

        // 退款策略校验（商品级配置；策略缺失按默认「可退+7天+自动」兜底）
        RefundPolicyEntity policy = resolvePolicy(order);
        if (policy != null) {
            if (!policy.isRefundable()) {
                throw new AppException(ResponseCode.AFTER_SALE_NOT_REFUNDABLE.getCode(),
                        ResponseCode.AFTER_SALE_NOT_REFUNDABLE.getInfo());
            }
            if (policy.getRefundDays() > 0 && order.getPayTime() != null) {
                long deadline = order.getPayTime().getTime() + policy.getRefundDays() * ONE_DAY_MILLIS;
                if (System.currentTimeMillis() > deadline) {
                    throw new AppException(ResponseCode.AFTER_SALE_EXPIRED.getCode(),
                            ResponseCode.AFTER_SALE_EXPIRED.getInfo()
                                    + "（支付后 " + policy.getRefundDays() + " 天内可申请退款）");
                }
            }
        }

        // 退款额 = 订单应付额（整单退款；分摊/部分退款远期扩展）
        // 落单状态：audit 审批模式挂「待审核」等管理员审批；auto 自动模式直落「申请中」走渠道退款
        boolean auditMode = policy != null && policy.isAuditMode();
        AftersaleEntity aftersale = AftersaleEntity.builder()
                .afterSaleNo(orderNoGeneratorAdapter.nextNo(AFTER_SALE_NO_PREFIX))
                .orderNo(orderNo)
                .userId(userId)
                .refundAmount(order.getAmount().getPayPrice())
                .reason(reason)
                .status(auditMode ? AftersaleStatusEnumVO.AUDIT : AftersaleStatusEnumVO.APPLY)
                .build();
        AftersaleEntity saved = aftersaleRepository.save(aftersale);
        log.info("售后单申请落单. afterSaleNo={} orderNo={} userId={} refundAmount={} mode={}",
                saved.getAfterSaleNo(), orderNo, userId, saved.getRefundAmount(),
                auditMode ? "audit待审核" : "auto自动退款");
        return saved;
    }

    /**
     * 解析订单商品退款策略（P1 单 SKU，取首子单；无子单/策略缺失返回 null 跳过校验）
     */
    private RefundPolicyEntity resolvePolicy(OrderModel order) {
        if (order.getItems() == null || order.getItems().isEmpty()) {
            return null;
        }
        return refundPolicyAdapter.queryBySkuId(order.getItems().get(0).getSkuId());
    }

    @Override
    public void markSuccess(String afterSaleNo, String refundNo) {
        AftersaleEntity aftersale = aftersaleRepository.queryByAfterSaleNo(afterSaleNo);
        if (aftersale == null) {
            throw new AppException(ResponseCode.AFTER_SALE_NOT_EXIST.getCode(), ResponseCode.AFTER_SALE_NOT_EXIST.getInfo());
        }
        // 幂等：已 SUCCESS 直接放行（重复回调/重复编排）
        if (aftersale.getStatus() == AftersaleStatusEnumVO.SUCCESS) {
            log.info("售后单已退款，幂等跳过. afterSaleNo={}", afterSaleNo);
            return;
        }

        aftersaleRepository.markSuccess(afterSaleNo, refundNo);

        // 订单流转 REFUNDED（PAID/DELIVERED → REFUNDED，条件更新幂等）
        OrderModel order = orderRepository.queryByOrderNo(aftersale.getOrderNo());
        if (order != null && order.getStatus() != OrderStatusEnumVO.REFUNDED) {
            OrderStatusEnumVO expect = order.getStatus() == OrderStatusEnumVO.PAID
                    ? OrderStatusEnumVO.PAID : OrderStatusEnumVO.DELIVERED;
            boolean changed = orderRepository.updateStatus(aftersale.getOrderNo(), expect,
                    OrderStatusEnumVO.REFUNDED, new Date());
            log.info("订单退款流转. orderNo={} {} -> REFUNDED changed={}", aftersale.getOrderNo(), expect, changed);
        }
        log.info("售后单退款成功闭环. afterSaleNo={} refundNo={}", afterSaleNo, refundNo);
    }

    @Override
    public void markProcessing(String afterSaleNo, String refundNo) {
        AftersaleEntity aftersale = aftersaleRepository.queryByAfterSaleNo(afterSaleNo);
        if (aftersale == null) {
            throw new AppException(ResponseCode.AFTER_SALE_NOT_EXIST.getCode(), ResponseCode.AFTER_SALE_NOT_EXIST.getInfo());
        }
        // 幂等：已 SUCCESS（同步终态先到）/已 PROCESSING 直接放行（重复编排）
        if (aftersale.getStatus() == AftersaleStatusEnumVO.SUCCESS
                || aftersale.getStatus() == AftersaleStatusEnumVO.PROCESSING) {
            log.info("售后单已{}，幂等跳过. afterSaleNo={}",
                    aftersale.getStatus() == AftersaleStatusEnumVO.SUCCESS ? "退款" : "在退款中", afterSaleNo);
            return;
        }
        aftersaleRepository.markProcessing(afterSaleNo, refundNo);
        log.info("售后单退款受理，等待渠道终态. afterSaleNo={} channelRefundNo={}", afterSaleNo, refundNo);
    }

    @Override
    public void markFailed(String afterSaleNo, String failReason) {
        aftersaleRepository.markFailed(afterSaleNo, failReason);
        log.warn("售后单退款失败留痕. afterSaleNo={} reason={}", afterSaleNo, failReason);
    }

    @Override
    public void markReject(String afterSaleNo, String rejectReason) {
        AftersaleEntity aftersale = aftersaleRepository.queryByAfterSaleNo(afterSaleNo);
        if (aftersale == null) {
            throw new AppException(ResponseCode.AFTER_SALE_NOT_EXIST.getCode(), ResponseCode.AFTER_SALE_NOT_EXIST.getInfo());
        }
        int affected = aftersaleRepository.markReject(afterSaleNo, rejectReason);
        if (affected == 0) {
            throw new AppException(ResponseCode.AFTER_SALE_STATUS_ERROR.getCode(),
                    ResponseCode.AFTER_SALE_STATUS_ERROR.getInfo()
                            + "（当前: " + (aftersale.getStatus() == null ? "未知" : aftersale.getStatus().getDesc())
                            + "，操作: 拒绝）");
        }
        log.info("售后单审批拒绝. afterSaleNo={} reason={}", afterSaleNo, rejectReason);
    }

    @Override
    public AftersaleEntity queryByAfterSaleNo(String afterSaleNo) {
        return aftersaleRepository.queryByAfterSaleNo(afterSaleNo);
    }

    @Override
    public List<AftersaleEntity> queryByUserId(String userId, int limit) {
        return aftersaleRepository.queryByUserId(userId, Math.min(limit <= 0 ? DEFAULT_QUERY_LIMIT : limit, queryLimit));
    }

    @Override
    public List<AftersaleEntity> queryPageAll(int page, int size, String keyword, Integer status, String beginTime, String endTime) {
        return aftersaleRepository.queryPageAll(Math.max(page, 1), Math.min(Math.max(size, 1), 100), keyword, status, beginTime, endTime);
    }

    @Override
    public long countPageAll(String keyword, Integer status, String beginTime, String endTime) {
        return aftersaleRepository.countPageAll(keyword, status, beginTime, endTime);
    }

}
