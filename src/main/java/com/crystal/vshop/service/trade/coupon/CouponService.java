package com.crystal.vshop.service.trade.coupon;

import com.crystal.vshop.repository.trade.ICouponRepository;
import com.crystal.vshop.model.trade.CouponEntity;
import com.crystal.vshop.model.trade.UserCouponEntity;
import com.crystal.vshop.model.trade.vo.UserCouponStatusEnumVO;
import com.crystal.vshop.service.trade.ICouponService;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 优惠券业务服务实现（内聚分包 service/coupon）
 * <p>
 * 领券防超发由repository条件更新（issued_count &lt; total_count）保证并发安全。
 */
@Slf4j
@Service
public class CouponService implements ICouponService {

    private static final int DEFAULT_LIMIT = 20;

    @Resource
    private ICouponRepository couponRepository;

    @Override
    public CouponEntity receive(String userId, Long couponId) {
        CouponEntity coupon = couponRepository.queryCouponById(couponId);
        if (coupon == null) {
            throw new AppException(ResponseCode.COUPON_NOT_EXIST.getCode(), ResponseCode.COUPON_NOT_EXIST.getInfo());
        }
        boolean received = couponRepository.receiveCoupon(userId, couponId);
        if (!received) {
            throw new AppException(ResponseCode.COUPON_NOT_AVAILABLE.getCode(), "优惠券已领完或停发");
        }
        log.info("用户领券成功. userId={} couponId={} couponName={}", userId, couponId, coupon.getCouponName());
        return coupon;
    }

    @Override
    public List<CouponEntity> queryAvailable(int limit) {
        return couponRepository.queryAvailableCoupons(limit <= 0 ? DEFAULT_LIMIT : limit);
    }

    @Override
    public List<UserCouponEntity> queryMine(String userId, UserCouponStatusEnumVO status, int limit) {
        return couponRepository.queryByUser(userId, status, limit <= 0 ? DEFAULT_LIMIT : limit);
    }

    /* ==================== 管理端（优惠券管理面板） ==================== */

    @Override
    public List<CouponEntity> queryPageAll(int page, int size, String keyword, String status) {
        return couponRepository.queryPageAll(Math.max(page, 1), Math.min(Math.max(size, 1), 100), keyword, status);
    }

    @Override
    public long countPageAll(String keyword, String status) {
        return couponRepository.countPageAll(keyword, status);
    }

    @Override
    public CouponEntity create(CouponEntity coupon) {
        // 参数校验：名称/金额/库存/有效期（门槛 0=无门槛允许为空）
        validateCoupon(coupon);
        CouponEntity created = couponRepository.create(coupon);
        log.info("新增优惠券. id={} name={} deduct={} minSpend={} total={}",
                created.getId(), created.getCouponName(), created.getDeductAmount(), created.getMinSpend(), created.getTotalCount());
        return created;
    }

    @Override
    public CouponEntity update(CouponEntity coupon) {
        validateCoupon(coupon);
        if (coupon.getId() == null) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "缺少券 ID");
        }
        CouponEntity exist = couponRepository.queryCouponById(coupon.getId());
        if (exist == null) {
            throw new AppException(ResponseCode.COUPON_NOT_EXIST.getCode(), ResponseCode.COUPON_NOT_EXIST.getInfo());
        }
        int issued = exist.getIssuedCount() == null ? 0 : exist.getIssuedCount();
        if (coupon.getTotalCount() < issued) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(),
                    "发放总量不可低于已发放数量（已发 " + issued + " 张）");
        }
        CouponEntity updated = couponRepository.update(coupon);
        log.info("编辑优惠券. id={} name={} deduct={} minSpend={} total={}",
                updated.getId(), updated.getCouponName(), updated.getDeductAmount(), updated.getMinSpend(), updated.getTotalCount());
        return updated;
    }

    /** 券面参数校验（create/update 共用）：名称/金额/库存/有效期，门槛 0=无门槛允许为空 */
    private void validateCoupon(CouponEntity coupon) {
        if (coupon == null || coupon.getCouponName() == null || coupon.getCouponName().isBlank()) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "券名称不能为空");
        }
        if (coupon.getCouponName().length() > 64) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "券名称过长（≤64 字）");
        }
        if (coupon.getDeductAmount() == null || coupon.getDeductAmount() <= 0) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "抵扣金额必须大于 0");
        }
        if (coupon.getTotalCount() == null || coupon.getTotalCount() <= 0) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "发放总量必须大于 0");
        }
        if (coupon.getValidStart() == null || coupon.getValidEnd() == null
                || !coupon.getValidStart().before(coupon.getValidEnd())) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "有效期起止时间不合法");
        }
    }

    @Override
    public boolean updateStatus(Long couponId, String status) {
        if (couponId == null || (!"ENABLE".equals(status) && !"DISABLE".equals(status))) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "非法券状态");
        }
        boolean changed = couponRepository.updateStatus(couponId, status);
        if (changed) {
            log.info("券状态变更. couponId={} status={}", couponId, status);
        }
        return changed;
    }

}
