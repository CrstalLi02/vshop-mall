package com.crystal.vshop.controller;

import com.crystal.vshop.dto.TradeMockPayRequestDTO;
import com.crystal.vshop.dto.TradeOrderNoRequestDTO;
import com.crystal.vshop.dto.TradeOrderCreateRequestDTO;
import com.crystal.vshop.dto.TradeOrderCreatedResponseDTO;
import com.crystal.vshop.dto.TradeOrderResponseDTO;
import com.crystal.vshop.common.response.PageResult;
import com.crystal.vshop.common.response.Response;
import com.crystal.vshop.service.flow.IDeliveryFlowService;
import com.crystal.vshop.service.flow.ITradeOrderFlowService;
import com.crystal.vshop.model.trade.vo.OrderCreatedVO;
import com.crystal.vshop.model.payment.NotifyResultEntity;
import com.crystal.vshop.model.payment.PayNotifyCommandEntity;
import com.crystal.vshop.service.flow.IPayNotifyFlowService;
import com.crystal.vshop.model.trade.OrderModel;
import com.crystal.vshop.model.trade.CreateOrderCommandEntity;
import com.crystal.vshop.model.trade.DeliveryCommandEntity;
import com.crystal.vshop.model.trade.DeliveryRecordEntity;
import com.crystal.vshop.model.trade.RefundPolicyEntity;
import com.crystal.vshop.integration.trade.IProductRefundPolicyAdapter;
import com.crystal.vshop.service.trade.IDeliveryService;
import com.crystal.vshop.service.trade.IOrderService;
import com.crystal.vshop.common.AuthContext;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 交易订单入站适配器
 * <p>
 * 职责：DTO 校验与转换 → 下单/取消/mock 支付调 flow 层（wrench 策略树）、
 * 详情/分页直调 Domain（轻量查询）→ 包装 Response；不做任何业务逻辑。
 */
@Slf4j
@RestController
@CrossOrigin
@RequestMapping("/api/v1/trade/order")
public class TradeController {

    @Resource
    private ITradeOrderFlowService tradeOrderFlowService;

    @Resource
    private IPayNotifyFlowService payNotifyFlowService;

    @Resource
    private IDeliveryFlowService deliveryFlowService;

    @Resource
    private IOrderService orderService;

    @Resource
    private IDeliveryService deliveryService;

    @Resource
    private IProductRefundPolicyAdapter refundPolicyAdapter;

    /** 当前收银渠道（mock-pay 仅 mock 渠道可用，真实渠道下拒绝模拟扣款——资金安全） */
    @Value("${trade.pay.channel:mock}")
    private String payChannel;

    /**
     * 下单（登录态）：校验商品 → 预扣库存 → 算价 → 落单 → 创建支付单
     * <p>
     * 调试：{"skuId":1,"count":1}
     */
    @PostMapping("/create")
    public Response<TradeOrderCreatedResponseDTO> create(@RequestBody TradeOrderCreateRequestDTO requestDTO) {
        try {
            String userId = AuthContext.getUserId();
            log.info("用户下单. userId={} skuId={} count={}", userId, requestDTO.getSkuId(), requestDTO.getCount());

            OrderCreatedVO result = tradeOrderFlowService.createOrder(CreateOrderCommandEntity.builder()
                    .userId(userId)
                    .skuId(requestDTO.getSkuId())
                    .count(requestDTO.getCount())
                    .userCouponId(requestDTO.getUserCouponId())
                    .remark(requestDTO.getRemark())
                    .payChannel(requestDTO.getPayChannel())
                    .addressNo(requestDTO.getAddressNo())
                    .email(requestDTO.getEmail())
                    .build());

            return Response.<TradeOrderCreatedResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(TradeOrderCreatedResponseDTO.builder()
                            .orderId(result.getOrderId())
                            .orderNo(result.getOrderNo())
                            .payPrice(result.getPayPrice())
                            .merchantOrderId(result.getMerchantOrderId())
                            .channelCode(result.getChannelCode())
                            .prepayInfo(result.getPrepayInfo())
                            .payUrl(result.getPayUrl())
                            .build())
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 订单详情（登录态，含发货产物）
     * <p>
     * 调试：GET /api/v1/trade/order/detail?orderNo=T2026xxxx
     */
    @GetMapping("/detail")
    public Response<TradeOrderResponseDTO> detail(@RequestParam("orderNo") String orderNo) {
        try {
            String userId = AuthContext.getUserId();
            // 归属校验：非本人订单与不存在订单同一文案（不泄露存在性）
            OrderModel order = orderService.queryByOrderNoAndUser(orderNo, userId);
            if (order == null) {
                throw new AppException(ResponseCode.ORDER_NOT_EXIST.getCode(), ResponseCode.ORDER_NOT_EXIST.getInfo());
            }
            List<DeliveryRecordEntity> deliveries = deliveryService.queryByOrderId(order.getId());

            return Response.<TradeOrderResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(toOrderResponse(order, deliveries))
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 我的订单分页（登录态）
     * <p>
     * 调试：GET /api/v1/trade/order/page?page=1&size=10
     */
    @GetMapping("/page")
    public Response<List<TradeOrderResponseDTO>> page(@RequestParam(value = "page", defaultValue = "1") int page,
                                                      @RequestParam(value = "size", defaultValue = "10") int size) {
        try {
            String userId = AuthContext.getUserId();
            List<TradeOrderResponseDTO> orders = orderService.queryPageByUser(userId, page, size).stream()
                    .map(order -> toOrderResponse(order, null))
                    .toList();
            return Response.<List<TradeOrderResponseDTO>>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(orders)
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 全量订单分页（管理侧：分页条 + 订单号/用户ID 关键词搜索 + 订单状态精确过滤 + 创建时间范围）
     * <p>
     * beginTime/endTime 为 yyyy-MM-dd（endTime 含当天）。
     * 调试：GET /api/v1/trade/order/page-all?page=1&size=20&keyword=T2026&status=CREATED&beginTime=2026-12-01&endTime=2026-12-06
     */
    @GetMapping("/page-all")
    public Response<PageResult<TradeOrderResponseDTO>> pageAll(@RequestParam(value = "page", defaultValue = "1") int page,
                                                               @RequestParam(value = "size", defaultValue = "20") int size,
                                                               @RequestParam(value = "keyword", required = false) String keyword,
                                                               @RequestParam(value = "status", required = false) String status,
                                                               @RequestParam(value = "beginTime", required = false) String beginTime,
                                                               @RequestParam(value = "endTime", required = false) String endTime) {
        try {
            List<TradeOrderResponseDTO> orders = orderService.queryPageAll(page, size, keyword, status, beginTime, endTime).stream()
                    .map(order -> toOrderResponse(order, null))
                    .toList();
            PageResult<TradeOrderResponseDTO> pageResult = PageResult.<TradeOrderResponseDTO>builder()
                    .list(orders)
                    .total(orderService.countPageAll(keyword, status, beginTime, endTime))
                    .page(Math.max(page, 1))
                    .size(size)
                    .build();
            return Response.<PageResult<TradeOrderResponseDTO>>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(pageResult)
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 经营统计（管理侧仪表盘）：汇总卡 + 近 N 天日序列（补零）+ 状态分布 + 热销 TOP
     * <p>
     * 调试：GET /api/v1/trade/statistics/overview?days=30
     */
    @GetMapping("/statistics/overview")
    public Response<Map<String, Object>> statistics(@RequestParam(value = "days", defaultValue = "30") int days) {
        try {
            return Response.<Map<String, Object>>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(orderService.statistics(days))
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 状态分组计数（管理侧订单页签徽章，跟随时间范围过滤）
     * <p>
     * beginTime/endTime 为 yyyy-MM-dd（endTime 含当天）。
     * 调试：GET /api/v1/trade/order/status-counts?beginTime=2026-12-06&endTime=2026-12-06
     */
    @GetMapping("/status-counts")
    public Response<List<Map<String, Object>>> statusCounts(@RequestParam(value = "beginTime", required = false) String beginTime,
                                                            @RequestParam(value = "endTime", required = false) String endTime) {
        try {
            return Response.<List<Map<String, Object>>>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(orderService.statusCounts(beginTime, endTime))
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 取消待支付订单（登录态，库存回补）
     * <p>
     * 调试：POST /api/v1/trade/order/cancel {"orderNo":"T2026xxxx"}
     */
    @PostMapping("/cancel")
    public Response<Boolean> cancel(@RequestBody TradeOrderNoRequestDTO requestDTO) {
        try {
            String userId = AuthContext.getUserId();
            log.info("用户取消订单. userId={} orderNo={}", userId, requestDTO.getOrderNo());
            tradeOrderFlowService.cancelOrder(requestDTO.getOrderNo(), userId);

            return Response.<Boolean>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(true)
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * mock 渠道支付（联调核心接口）
     * <p>
     * 模拟渠道回调 → 触发回调树：支付单流转 → 订单 PAID → 虚拟商品自动发货。
     * 资金安全：仅 trade.pay.channel=mock 时可用；真实渠道（alipay/wechat）下拒绝，
     * 防止模拟扣款绕过渠道资金流。
     * 调试：POST /api/v1/trade/order/mock-pay {"mockPayNo":"MOCKPAY-T2026xxxx"}
     */
    @PostMapping("/mock-pay")
    public Response<Boolean> mockPay(@RequestBody TradeMockPayRequestDTO requestDTO) {
        if (!"mock".equals(payChannel)) {
            log.warn("mock-pay 渠道守卫拒绝. payChannel={}", payChannel);
            return Response.<Boolean>builder()
                    .code(ResponseCode.PAY_CHANNEL_NOT_SUPPORT.getCode())
                    .info("mock 渠道未启用（当前渠道 " + payChannel + "），拒绝模拟支付")
                    .build();
        }
        try {
            log.info("mock 渠道支付. mockPayNo={}", requestDTO.getMockPayNo());
            payNotifyFlowService.payNotify(PayNotifyCommandEntity.builder()
                    .channelCode("mock")
                    .payload(requestDTO.getMockPayNo())
                    .build());

            return Response.<Boolean>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(true)
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 手动补发（管理侧兜底，登录态）
     * <p>
     * 调试：POST /api/v1/trade/order/deliver {"orderNo":"T2026xxxx"}
     */
    @PostMapping("/deliver")
    public Response<String> deliver(@RequestBody TradeOrderNoRequestDTO requestDTO) {
        try {
            log.info("手动补发. orderNo={}", requestDTO.getOrderNo());
            DeliveryRecordEntity record = deliveryFlowService.deliver(DeliveryCommandEntity.builder()
                    .orderNo(requestDTO.getOrderNo())
                    .build());

            return Response.<String>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(record.getDeliveryContent())
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    // ---------------- 内部支撑 ----------------

    private TradeOrderResponseDTO toOrderResponse(OrderModel order, List<DeliveryRecordEntity> deliveries) {
        return TradeOrderResponseDTO.builder()
                .orderId(order.getId())
                .orderNo(order.getOrderNo())
                .userId(order.getUserId())
                .status(order.getStatus() == null ? null : order.getStatus().name())
                .productCount(order.getProductCount())
                .totalPrice(order.getAmount() == null ? null : order.getAmount().getTotalPrice())
                .discountPrice(order.getAmount() == null ? null : order.getAmount().getDiscountPrice())
                .payPrice(order.getAmount() == null ? null : order.getAmount().getPayPrice())
                .couponId(order.getCouponId())
                .couponAmount(order.getCouponAmount())
                .payChannelCode(order.getPayChannelCode())
                .payTime(order.getPayTime())
                .deliveryType(order.getDeliveryType())
                .deliveryTime(order.getDeliveryTime())
                .receiverName(order.getReceiverName())
                .receiverPhone(order.getReceiverPhone())
                .receiverAddress(order.getReceiverAddress())
                .receiverEmail(order.getReceiverEmail())
                .refundPolicy(toRefundPolicy(order))
                .items(order.getItems() == null ? null : order.getItems().stream()
                        .map(item -> TradeOrderResponseDTO.ItemDTO.builder()
                                .skuId(item.getSkuId())
                                .skuName(item.getSkuName())
                                .productName(item.getProductName())
                                .count(item.getCount())
                                .unitPrice(item.getUnitPrice())
                                .payPrice(item.getPayPrice())
                                .build())
                        .toList())
                .deliveries(deliveries == null ? null : deliveries.stream()
                        .map(d -> TradeOrderResponseDTO.DeliveryDTO.builder()
                                .deliveryType(d.getDeliveryType())
                                .deliveryContent(d.getDeliveryContent())
                                .status(d.getStatus())
                                .deliverTime(d.getDeliverTime())
                                .build())
                        .toList())
                .build();
    }

    /**
     * 订单商品退款策略快照（P1 单 SKU 取首子单；策略缺失返回 null，前端按可退兜底）
     */
    private TradeOrderResponseDTO.RefundPolicyDTO toRefundPolicy(OrderModel order) {
        if (order.getItems() == null || order.getItems().isEmpty()) {
            return null;
        }
        RefundPolicyEntity policy = refundPolicyAdapter.queryBySkuId(order.getItems().get(0).getSkuId());
        if (policy == null) {
            return null;
        }
        return TradeOrderResponseDTO.RefundPolicyDTO.builder()
                .refundable(policy.isRefundable())
                .refundDays(policy.getRefundDays())
                .refundMode(policy.getRefundMode())
                .build();
    }

    private <T> Response<T> buildErrorResponse(Exception e) {
        if (e instanceof AppException appException) {
            return Response.<T>builder()
                    .code(appException.getCode())
                    .info(appException.getInfo())
                    .build();
        }
        log.error("交易接口未知异常", e);
        return Response.<T>builder()
                .code(ResponseCode.UN_ERROR.getCode())
                .info(ResponseCode.UN_ERROR.getInfo())
                .build();
    }

}
