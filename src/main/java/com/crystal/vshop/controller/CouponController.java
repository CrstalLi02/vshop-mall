package com.crystal.vshop.controller;

import com.crystal.vshop.dto.CouponCreateRequestDTO;
import com.crystal.vshop.dto.CouponResponseDTO;
import com.crystal.vshop.dto.UserCouponResponseDTO;
import com.crystal.vshop.common.response.PageResult;
import com.crystal.vshop.common.response.Response;
import com.crystal.vshop.model.trade.CouponEntity;
import com.crystal.vshop.model.trade.UserCouponEntity;
import com.crystal.vshop.model.trade.vo.UserCouponStatusEnumVO;
import com.crystal.vshop.service.trade.ICouponService;
import com.crystal.vshop.common.AuthContext;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/**
 * 优惠券接口（满减）：可领列表 / 领券 / 我的券
 * <p>
 * 领券防超发（DB 条件更新）；用券在下单接口传 userCouponId，
 * 券校验失败拒绝下单，核销随下单成功闭环。
 */
@Slf4j
@RestController
@CrossOrigin("*")
@RequestMapping("/api/v1/trade/coupon")
public class CouponController {

    @Resource
    private ICouponService couponService;

    /**
     * 可领取券列表
     * 调试：GET /api/v1/trade/coupon/list
     */
    @GetMapping("/list")
    public Response<List<CouponResponseDTO>> list(@RequestParam(value = "limit", defaultValue = "20") int limit) {
        try {
            List<CouponResponseDTO> list = couponService.queryAvailable(limit)
                    .stream().map(this::toCouponResponse).toList();
            return buildSuccess(list);
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 领券
     * 调试：POST /api/v1/trade/coupon/receive?couponId=1
     */
    @PostMapping("/receive")
    public Response<CouponResponseDTO> receive(@RequestParam("couponId") Long couponId) {
        try {
            String userId = AuthContext.getUserId();
            CouponEntity coupon = couponService.receive(userId, couponId);
            log.info("领券完成. userId={} couponId={}", userId, couponId);
            return buildSuccess(toCouponResponse(coupon));
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 我的券列表（status 可选：0未使用 1已使用 2已过期）
     */
    @GetMapping("/mine")
    public Response<List<UserCouponResponseDTO>> mine(
            @RequestParam(value = "status", required = false) Integer status,
            @RequestParam(value = "limit", defaultValue = "20") int limit) {
        try {
            UserCouponStatusEnumVO statusCode = status == null ? null : UserCouponStatusEnumVO.valueOfCode(status);
            List<UserCouponResponseDTO> list = couponService.queryMine(AuthContext.getUserId(), statusCode, limit)
                    .stream().map(this::toUserCouponResponse).toList();
            return buildSuccess(list);
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /* ==================== 管理端（优惠券管理面板，ADMIN_ONLY） ==================== */

    /**
     * 全量券分页（管理侧：分页条 + 券名搜索 + 状态过滤，含已领/已核销统计）
     * <p>
     * 调试：GET /api/v1/trade/coupon/page?page=1&size=10&keyword=新人&status=ENABLE
     */
    @GetMapping("/page")
    public Response<PageResult<CouponResponseDTO>> page(@RequestParam(value = "page", defaultValue = "1") int page,
                                                        @RequestParam(value = "size", defaultValue = "10") int size,
                                                        @RequestParam(value = "keyword", required = false) String keyword,
                                                        @RequestParam(value = "status", required = false) String status) {
        try {
            List<CouponResponseDTO> list = couponService.queryPageAll(page, size, keyword, status)
                    .stream().map(this::toCouponResponse).toList();
            PageResult<CouponResponseDTO> pageResult = PageResult.<CouponResponseDTO>builder()
                    .list(list)
                    .total(couponService.countPageAll(keyword, status))
                    .page(Math.max(page, 1))
                    .size(size)
                    .build();
            return buildSuccess(pageResult);
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 新增券（管理侧：名称/抵扣金额/门槛/总量/有效期，issued_count 从 0 起发）
     * <p>
     * 调试：POST /api/v1/trade/coupon/create {"couponName":"新人立减券","deductAmount":1000,"minSpend":0,"totalCount":100,"validStart":"2026-12-01 00:00:00","validEnd":"2027-12-31 23:59:59"}
     */
    @PostMapping("/create")
    public Response<CouponResponseDTO> create(@RequestBody CouponCreateRequestDTO requestDTO) {
        try {
            CouponEntity coupon = couponService.create(CouponEntity.builder()
                    .couponName(requestDTO.getCouponName())
                    .deductAmount(requestDTO.getDeductAmount())
                    .minSpend(requestDTO.getMinSpend())
                    .totalCount(requestDTO.getTotalCount())
                    .validStart(parseTime(requestDTO.getValidStart(), "生效时间"))
                    .validEnd(parseTime(requestDTO.getValidEnd(), "失效时间"))
                    .build());
            return buildSuccess(toCouponResponse(coupon));
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 编辑券（管理侧：按 ID 更新券面信息；总量不可低于已发放数，发放状态用 /status 调整）
     * <p>
     * 调试：POST /api/v1/trade/coupon/update?couponId=3 {"couponName":"新人立减券","deductAmount":1000,"minSpend":0,"totalCount":200,"validStart":"2026-12-01 00:00:00","validEnd":"2027-12-31 23:59:59"}
     */
    @PostMapping("/update")
    public Response<CouponResponseDTO> update(@RequestParam("couponId") Long couponId,
                                              @RequestBody CouponCreateRequestDTO requestDTO) {
        try {
            CouponEntity coupon = couponService.update(CouponEntity.builder()
                    .id(couponId)
                    .couponName(requestDTO.getCouponName())
                    .deductAmount(requestDTO.getDeductAmount())
                    .minSpend(requestDTO.getMinSpend())
                    .totalCount(requestDTO.getTotalCount())
                    .validStart(parseTime(requestDTO.getValidStart(), "生效时间"))
                    .validEnd(parseTime(requestDTO.getValidEnd(), "失效时间"))
                    .build());
            return buildSuccess(toCouponResponse(coupon));
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 启停券（管理侧：改发放状态；已领出的券不受影响，核销以券自身有效期约束）
     * <p>
     * 调试：POST /api/v1/trade/coupon/status?couponId=3&status=DISABLE
     */
    @PostMapping("/status")
    public Response<Boolean> changeStatus(@RequestParam("couponId") Long couponId,
                                          @RequestParam("status") String status) {
        try {
            return buildSuccess(couponService.updateStatus(couponId, status));
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    private CouponResponseDTO toCouponResponse(CouponEntity coupon) {
        return CouponResponseDTO.builder()
                .couponId(coupon.getId())
                .couponName(coupon.getCouponName())
                .deductAmount(coupon.getDeductAmount())
                .minSpend(coupon.getMinSpend())
                .totalCount(coupon.getTotalCount())
                .issuedCount(coupon.getIssuedCount())
                .validStart(coupon.getValidStart())
                .validEnd(coupon.getValidEnd())
                .status(coupon.getStatus())
                .usedCount(coupon.getUsedCount())
                .createTime(coupon.getCreateTime())
                .build();
    }

    private UserCouponResponseDTO toUserCouponResponse(UserCouponEntity userCoupon) {
        return UserCouponResponseDTO.builder()
                .userCouponId(userCoupon.getId())
                .couponId(userCoupon.getCouponId())
                .couponName(userCoupon.getCouponName())
                .deductAmount(userCoupon.getDeductAmount())
                .minSpend(userCoupon.getMinSpend())
                .status(userCoupon.getStatus() == null ? null : userCoupon.getStatus().getCode())
                .statusDesc(userCoupon.getStatus() == null ? null : userCoupon.getStatus().getDesc())
                .receiveTime(userCoupon.getReceiveTime())
                .useTime(userCoupon.getUseTime())
                .usedOrderNo(userCoupon.getUsedOrderNo())
                .build();
    }

    private <T> Response<T> buildSuccess(T data) {
        return Response.<T>builder()
                .code(ResponseCode.SUCCESS.getCode())
                .info(ResponseCode.SUCCESS.getInfo())
                .data(data)
                .build();
    }

    private <T> Response<T> buildErrorResponse(Exception e) {
        if (e instanceof AppException appException) {
            return Response.<T>builder()
                    .code(appException.getCode())
                    .info(appException.getInfo())
                    .build();
        }
        log.error("优惠券接口未知异常", e);
        return Response.<T>builder()
                .code(ResponseCode.UN_ERROR.getCode())
                .info(ResponseCode.UN_ERROR.getInfo())
                .build();
    }

    /** 时间字符串解析（yyyy-MM-dd HH:mm:ss），非法抛参数异常 */
    private Date parseTime(String time, String field) {
        if (time == null || time.isBlank()) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), field + "不能为空");
        }
        try {
            return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(time.trim());
        } catch (ParseException e) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), field + "格式应为 yyyy-MM-dd HH:mm:ss");
        }
    }

}
