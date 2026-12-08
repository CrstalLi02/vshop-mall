package com.crystal.vshop.mapper;

import com.crystal.vshop.entity.CouponPO;
import com.crystal.vshop.entity.UserCouponPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 优惠券 DAO（coupon + user_coupon）
 */
@Mapper
public interface CouponMapper {

    /** 按券 ID 查询券面信息 */
    CouponPO queryCouponById(@Param("couponId") Long couponId);

    /** 可领取券：ENABLE + 有效期窗口 + 未发完 */
    List<CouponPO> queryAvailableCoupons(@Param("limit") int limit);

    /** 领券防超发：条件更新已发放数量，命中返回 1 */
    int increaseIssuedCount(@Param("couponId") Long couponId);

    /** 写入用户持券记录 */
    void insertUserCoupon(@Param("userId") String userId, @Param("couponId") Long couponId);

    /** 按用户查询持券列表（可按状态过滤，联表装配券面信息） */
    List<UserCouponPO> queryByUser(@Param("userId") String userId,
                                   @Param("statusCode") Integer statusCode,
                                   @Param("limit") int limit);

    /** 归属过滤查询（仅持有人本人） */
    UserCouponPO queryUserCoupon(@Param("userCouponId") Long userCouponId, @Param("userId") String userId);

    /** 核销：UNUSED → USED + 回写订单号，命中返回 1 */
    int markUsed(@Param("userCouponId") Long userCouponId, @Param("orderNo") String orderNo);

    /* ==================== 管理端（优惠券管理面板） ==================== */

    /** 全量券分页（管理侧；keyword 模糊券名、status 可空=全部，used_count 子查询统计已核销） */
    List<CouponPO> queryPageAll(@Param("offset") int offset, @Param("size") int size,
                                @Param("keyword") String keyword, @Param("status") String status);

    /** 全量券总数（keyword/status 口径与 queryPageAll 一致） */
    long countPageAll(@Param("keyword") String keyword, @Param("status") String status);

    /** 新增券（issued_count 从 0 起发） */
    void insert(CouponPO couponPO);

    /** 编辑券（按 ID 动态更新券面信息；不改发放状态与发放计数） */
    int updateCoupon(CouponPO couponPO);

    /** 启停券（改发放状态，不影响已领出券的可用性——可用性由有效期与核销约束） */
    int updateStatus(@Param("couponId") Long couponId, @Param("status") String status);

}
