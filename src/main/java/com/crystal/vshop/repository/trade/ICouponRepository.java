package com.crystal.vshop.repository.trade;

import com.crystal.vshop.model.trade.CouponEntity;
import com.crystal.vshop.model.trade.UserCouponEntity;
import com.crystal.vshop.model.trade.vo.UserCouponStatusEnumVO;

import java.util.List;

/**
 * 优惠券repository 接口（domain 定义，infrastructure 适配 coupon/user_coupon 表）
 */
public interface ICouponRepository {

    /**
     * 按券 ID 查询券面信息
     */
    CouponEntity queryCouponById(Long couponId);

    /**
     * 查询可领取券列表（发放中 + 有效期窗口内 + 未发完）
     */
    List<CouponEntity> queryAvailableCoupons(int limit);

    /**
     * 领券（防超发：条件更新 issued_count，发完/停发返回 false）
     */
    boolean receiveCoupon(String userId, Long couponId);

    /**
     * 查询用户券列表（可按状态过滤，statusCode 为 null 查全部）
     */
    List<UserCouponEntity> queryByUser(String userId, UserCouponStatusEnumVO statusCode, int limit);

    /**
     * 按用户券 ID 查询（归属校验：仅返回持有人本人的券）
     */
    UserCouponEntity queryUserCoupon(Long userCouponId, String userId);

    /**
     * 核销（下单成功闭环调用）：UNUSED → USED 并回写核销订单号；非 UNUSED 返回 false
     */
    boolean markUsed(Long userCouponId, String orderNo);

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
     * 新增券（issued_count 从 0 起发；返回带 ID 的对象）
     */
    CouponEntity create(CouponEntity coupon);

    /**
     * 编辑券（按 ID 更新券面信息；不改发放状态与发放计数，返回更新后对象）
     */
    CouponEntity update(CouponEntity coupon);

    /**
     * 启停券（改发放状态，不影响已领出券的核销）
     */
    boolean updateStatus(Long couponId, String status);

}
