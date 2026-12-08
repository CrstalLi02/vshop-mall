package com.crystal.vshop.integration.agent;

import com.crystal.vshop.model.agent.AftersaleViewEntity;
import com.crystal.vshop.model.agent.CouponViewEntity;
import com.crystal.vshop.model.agent.DeliveryRecordViewEntity;
import com.crystal.vshop.model.agent.OrderViewEntity;
import com.crystal.vshop.model.agent.UserCouponViewEntity;

import java.util.List;

/**
 * 交易查询 Port（agent 域客服工具 → trade 域能力）
 * <p>
 * 业务间零依赖：agent 域不 import trade 域模型/服务，跨域查询经本 port 收口，
 * 由 infrastructure/integration 实现（委托 trade 域repository，做视图转换）。
 * 所有方法强制 userId 归属过滤——客服工具的数据权限边界。
 */
public interface ITradeQueryAdapter {

    /**
     * 按订单号查订单详情（归属校验：非本人返回 null）
     */
    OrderViewEntity queryOrderByNoAndUser(String orderNo, String userId);

    /**
     * 我的订单分页（创建时间倒序）
     */
    List<OrderViewEntity> queryOrderPageByUser(String userId, int page, int size);

    /**
     * 查订单发货记录（先做订单归属校验，非本人返回空表）
     */
    List<DeliveryRecordViewEntity> queryDeliveryRecords(String orderNo, String userId);

    /**
     * 按售后单号查售后进度（归属校验：非本人返回 null）
     */
    AftersaleViewEntity queryAftersaleByNoAndUser(String afterSaleNo, String userId);

    /**
     * 我的售后单列表（申请时间倒序）
     */
    List<AftersaleViewEntity> queryAftersaleListByUser(String userId, int limit);

    /**
     * 我的优惠券列表（status 为 UserCouponStatusEnumVO 枚举名，null/空查全部）
     */
    List<UserCouponViewEntity> queryUserCoupons(String userId, String status, int limit);

    /**
     * 当前可领券列表（发放中 + 有效期窗口内 + 未发完）
     */
    List<CouponViewEntity> queryAvailableCoupons(int limit);

}
