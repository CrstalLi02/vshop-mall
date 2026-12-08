package com.crystal.vshop.service.trade.order.price.calculator;

import com.crystal.vshop.repository.trade.ICouponRepository;
import com.crystal.vshop.model.trade.CouponEntity;
import com.crystal.vshop.model.trade.UserCouponEntity;
import com.crystal.vshop.model.trade.vo.UserCouponStatusEnumVO;
import com.crystal.vshop.service.trade.order.price.PriceCalculateContext;
import com.crystal.vshop.service.trade.order.price.PriceCalculator;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Date;

/**
 * 优惠券计算器（ORDER = 30，满减券）
 * <p>
 * 校验严格失败：传入 userCouponId 但券不可用（非本人/已使用/停发/过期/门槛不足）
 * 直接抛 2110/2111 拒绝下单，不静默忽略（资金正确性优先）。
 * 门槛按上游优惠后金额校验；抵扣不超应付，保底价 0.01 元（payPrice >= 1 分）。
 */
@Slf4j
@Component
public class CouponPriceCalculator implements PriceCalculator {

    /** 保底应付金额（分）：0.01 元 */
    private static final int MIN_PAY_PRICE = 1;

    @Resource
    private ICouponRepository couponRepository;

    @Override
    public int order() {
        return ORDER_COUPON;
    }

    @Override
    public void calculate(PriceCalculateContext context) {
        if (context.getUserCouponId() == null) {
            return;
        }

        // 用户券归属与状态校验（queryUserCoupon 按持有人过滤，防越权用他人券）
        UserCouponEntity userCoupon = couponRepository.queryUserCoupon(context.getUserCouponId(), context.getUserId());
        if (userCoupon == null) {
            throw new AppException(ResponseCode.COUPON_NOT_EXIST.getCode(), ResponseCode.COUPON_NOT_EXIST.getInfo());
        }
        if (userCoupon.getStatus() != UserCouponStatusEnumVO.UNUSED) {
            throw new AppException(ResponseCode.COUPON_NOT_AVAILABLE.getCode(),
                    ResponseCode.COUPON_NOT_AVAILABLE.getInfo() + "（当前: " + userCoupon.getStatus().getDesc() + "）");
        }

        // 券面与有效期校验
        CouponEntity coupon = couponRepository.queryCouponById(userCoupon.getCouponId());
        if (coupon == null) {
            throw new AppException(ResponseCode.COUPON_NOT_EXIST.getCode(), ResponseCode.COUPON_NOT_EXIST.getInfo());
        }
        if (!"ENABLE".equals(coupon.getStatus())) {
            throw new AppException(ResponseCode.COUPON_NOT_AVAILABLE.getCode(), "优惠券已停发");
        }
        Date now = new Date();
        if (now.before(coupon.getValidStart()) || now.after(coupon.getValidEnd())) {
            throw new AppException(ResponseCode.COUPON_NOT_AVAILABLE.getCode(), "优惠券不在有效期");
        }

        // 门槛校验：按上游优惠后金额（会员折扣已扣除的部分不计门槛）
        int basePrice = context.getTotalPrice() - context.getDiscountPrice();
        if (coupon.getMinSpend() > 0 && basePrice < coupon.getMinSpend()) {
            throw new AppException(ResponseCode.COUPON_NOT_AVAILABLE.getCode(),
                    ResponseCode.COUPON_NOT_AVAILABLE.getInfo() + "（门槛: " + coupon.getMinSpend() + " 分）");
        }

        // 抵扣：不超当前应付；保底价 0.01 元（保持 totalPrice - discountPrice = payPrice 恒等）
        int deduct = Math.min(coupon.getDeductAmount(), Math.max(basePrice - MIN_PAY_PRICE, 0));
        if (deduct <= 0) {
            throw new AppException(ResponseCode.COUPON_NOT_AVAILABLE.getCode(), "优惠券无可抵扣金额");
        }

        context.setDiscountPrice(context.getDiscountPrice() + deduct);
        context.setPayPrice(context.getPayPrice() - deduct);
        context.setCouponId(coupon.getId());
        context.setCouponAmount(deduct);
        context.setDiscountDetail((context.getDiscountDetail() == null ? "" : context.getDiscountDetail() + "; ")
                + "优惠券-" + coupon.getCouponName() + " " + deduct + "分");
        log.info("优惠券抵扣. userCouponId={} couponId={} deduct={} payPrice={}",
                context.getUserCouponId(), coupon.getId(), deduct, context.getPayPrice());
    }

}
