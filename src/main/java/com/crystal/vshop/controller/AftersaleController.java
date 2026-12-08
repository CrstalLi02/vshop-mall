package com.crystal.vshop.controller;

import com.crystal.vshop.dto.TradeAftersaleApplyRequestDTO;
import com.crystal.vshop.dto.TradeAftersaleResponseDTO;
import com.crystal.vshop.common.response.PageResult;
import com.crystal.vshop.common.response.Response;
import com.crystal.vshop.service.flow.IAftersaleFlowService;
import com.crystal.vshop.model.trade.AftersaleEntity;
import com.crystal.vshop.service.trade.IAftersaleService;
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

import java.util.List;
import java.util.Objects;

/**
 * 售后（仅退款）接口
 * <p>
 * 退款模式由商品级退款策略决定（管理后台按商品配置）：
 * auto 自动退款——申请即执行渠道退款；audit 管理员审批——申请挂起「待审核」，
 * 管理员经 /approve /reject 审批（管理端专用接口，AdminTokenInterceptor 把关）。
 * 退款成功订单流转 REFUNDED，发货产物（兑换码/API 交付物）不收回（风控近期待办）。
 */
@Slf4j
@RestController
@CrossOrigin("*")
@RequestMapping("/api/v1/trade/aftersale")
public class AftersaleController {

    @Resource
    private IAftersaleFlowService aftersaleFlowService;

    @Resource
    private IAftersaleService aftersaleService;

    /**
     * 申请售后（仅退款）：auto 自动退款 / audit 落待审核
     * 调试：POST /api/v1/trade/aftersale/apply {"orderNo":"T2026...","reason":"不需要了"}
     */
    @PostMapping("/apply")
    public Response<TradeAftersaleResponseDTO> apply(@RequestBody TradeAftersaleApplyRequestDTO requestDTO) {
        try {
            String userId = AuthContext.getUserId();
            log.info("申请售后. userId={} orderNo={} reason={}", userId, requestDTO.getOrderNo(), requestDTO.getReason());
            AftersaleEntity aftersale = aftersaleFlowService.apply(
                    userId, requestDTO.getOrderNo(), requestDTO.getReason());
            return buildSuccess(toResponse(aftersale));
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 审批通过（管理端专用）：待审核售后单发起渠道退款
     * 调试：POST /api/v1/trade/aftersale/approve?afterSaleNo=AS2026...
     */
    @PostMapping("/approve")
    public Response<TradeAftersaleResponseDTO> approve(@RequestParam("afterSaleNo") String afterSaleNo) {
        try {
            log.info("售后审批通过. afterSaleNo={}", afterSaleNo);
            AftersaleEntity aftersale = aftersaleFlowService.approveRefund(afterSaleNo);
            return buildSuccess(toResponse(aftersale));
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 审批拒绝（管理端专用）：待审核售后单落已拒绝并留痕原因
     * 调试：POST /api/v1/trade/aftersale/reject?afterSaleNo=AS2026...&reason=虚拟商品已消耗
     */
    @PostMapping("/reject")
    public Response<Boolean> reject(@RequestParam("afterSaleNo") String afterSaleNo,
                                    @RequestParam(value = "reason", required = false) String reason) {
        try {
            log.info("售后审批拒绝. afterSaleNo={} reason={}", afterSaleNo, reason);
            aftersaleFlowService.reject(afterSaleNo, reason);
            return buildSuccess(true);
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 按售后单号查询（归属校验）
     */
    @GetMapping
    public Response<TradeAftersaleResponseDTO> query(@RequestParam("afterSaleNo") String afterSaleNo) {
        try {
            String userId = AuthContext.getUserId();
            AftersaleEntity aftersale = aftersaleService.queryByAfterSaleNo(afterSaleNo);
            if (aftersale == null || !Objects.equals(aftersale.getUserId(), userId)) {
                throw new AppException(ResponseCode.AFTER_SALE_NOT_EXIST.getCode(), ResponseCode.AFTER_SALE_NOT_EXIST.getInfo());
            }
            return buildSuccess(toResponse(aftersale));
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 我的售后单列表（申请时间倒序）
     */
    @GetMapping("/list")
    public Response<List<TradeAftersaleResponseDTO>> list(@RequestParam(value = "limit", defaultValue = "20") int limit) {
        try {
            List<TradeAftersaleResponseDTO> list = aftersaleService
                    .queryByUserId(AuthContext.getUserId(), limit)
                    .stream().map(this::toResponse).toList();
            return buildSuccess(list);
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 全量售后单分页（管理侧：分页条 + 售后单号/订单号搜索 + 状态过滤 + 创建时间范围）
     * <p>
     * beginTime/endTime 为 yyyy-MM-dd（endTime 含当天）。
     */
    @GetMapping("/list-all")
    public Response<PageResult<TradeAftersaleResponseDTO>> listAll(@RequestParam(value = "page", defaultValue = "1") int page,
                                                                   @RequestParam(value = "size", defaultValue = "20") int size,
                                                                   @RequestParam(value = "keyword", required = false) String keyword,
                                                                   @RequestParam(value = "status", required = false) Integer status,
                                                                   @RequestParam(value = "beginTime", required = false) String beginTime,
                                                                   @RequestParam(value = "endTime", required = false) String endTime) {
        try {
            List<TradeAftersaleResponseDTO> list = aftersaleService.queryPageAll(page, size, keyword, status, beginTime, endTime)
                    .stream().map(this::toResponse).toList();
            PageResult<TradeAftersaleResponseDTO> pageResult = PageResult.<TradeAftersaleResponseDTO>builder()
                    .list(list)
                    .total(aftersaleService.countPageAll(keyword, status, beginTime, endTime))
                    .page(Math.max(page, 1))
                    .size(size)
                    .build();
            return buildSuccess(pageResult);
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    private TradeAftersaleResponseDTO toResponse(AftersaleEntity aftersale) {
        return TradeAftersaleResponseDTO.builder()
                .afterSaleNo(aftersale.getAfterSaleNo())
                .orderNo(aftersale.getOrderNo())
                .refundAmount(aftersale.getRefundAmount())
                .reason(aftersale.getReason())
                .status(aftersale.getStatus() == null ? null : aftersale.getStatus().getCode())
                .statusDesc(aftersale.getStatus() == null ? null : aftersale.getStatus().getDesc())
                .refundNo(aftersale.getRefundNo())
                .failReason(aftersale.getFailReason())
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
        log.error("售后接口未知异常", e);
        return Response.<T>builder()
                .code(ResponseCode.UN_ERROR.getCode())
                .info(ResponseCode.UN_ERROR.getInfo())
                .build();
    }

}
