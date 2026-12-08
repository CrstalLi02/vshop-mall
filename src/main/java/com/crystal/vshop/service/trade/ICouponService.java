package com.crystal.vshop.service.trade;

import com.crystal.vshop.model.trade.CouponEntity;
import com.crystal.vshop.model.trade.UserCouponEntity;
import com.crystal.vshop.model.trade.vo.UserCouponStatusEnumVO;

import java.util.List;

/**
 * 优惠券业务服务接口
 * <p>
 * 职责：领券（防超发）、可领列表、我的券；用券抵扣在价格责任链（CouponPriceCalculator），
 * 核销收口在下单业务服务（OrderService.createOrder），本服务不参与下单链路。
 */
public interface ICouponService {

    /**
     * 领券（防超发：发完/停发/不在有效期抛 2111）
     */
    CouponEntity receive(String userId, Long couponId);

    /**
     * 可领取券列表（发放中 + 有效期 + 未发完）
     */
    List<CouponEntity> queryAvailable(int limit);

    /**
     * 我的券列表（可按状态过滤）
     */
    List<UserCouponEntity> queryMine(String userId, UserCouponStatusEnumVO status, int limit);

    /* ==================== 管理端（优惠券管理面板） ==================== */

    /**
     * 全量券分页（管理侧；keyword 模糊券名、status 可空=全部，含已核销统计）
     */
    List<CouponEntity> queryPageAll(int page, int size, String keyword, String status);

    /**
     * 全量券总数（keyword/status 口径与 queryPageAll 一致）
     */
    long countPageAll(String keyword, String status);

    /**
     * 新增券（校验金额/门槛/库存/有效期，issued_count 从 0 起发）
     */
    CouponEntity create(CouponEntity coupon);

    /**
     * 编辑券（按 ID 更新券面信息；总量不可低于已发放数，发放状态不在编辑范围）
     */
    CouponEntity update(CouponEntity coupon);

    /**
     * 启停券（改发放状态，不影响已领出券的核销）
     */
    boolean updateStatus(Long couponId, String status);

}
