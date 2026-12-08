package com.crystal.vshop.service.trade.order;

import com.crystal.vshop.integration.trade.IOrderNoGeneratorAdapter;
import com.crystal.vshop.repository.trade.ICouponRepository;
import com.crystal.vshop.repository.trade.IOrderRepository;
import com.crystal.vshop.service.trade.IAddressService;
import com.crystal.vshop.service.trade.IOrderService;
import com.crystal.vshop.model.trade.OrderModel;
import com.crystal.vshop.model.trade.AddressEntity;
import com.crystal.vshop.model.trade.CreateOrderCommandEntity;
import com.crystal.vshop.model.trade.OrderItemEntity;
import com.crystal.vshop.model.trade.OrderLogEntity;
import com.crystal.vshop.model.trade.vo.OrderAmountVO;
import com.crystal.vshop.model.trade.vo.OrderStatusEnumVO;
import com.crystal.vshop.service.trade.order.price.PriceCalculateContext;
import com.crystal.vshop.service.trade.order.price.PriceCalculator;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 订单业务服务实现
 * <p>
 * 价格责任链（Spring List 注入按 order 排序）与订单状态机流转收口在业务内；
 * 库存两级扣减的编排由 flow 层串联，本服务不感知调用方与商品域。
 */
@Slf4j
@Service
public class OrderService implements IOrderService {

    @Resource
    private IOrderRepository orderRepository;

    /** 订单号生成（Redis 号段，infrastructure 经 port 实现，多实例防撞号） */
    @Resource
    private IOrderNoGeneratorAdapter orderNoGeneratorAdapter;

    /** 收货地址服务（EXPRESS 商品地址快照） */
    @Resource
    private IAddressService addressService;

    /** 优惠券repository（用券核销收口） */
    @Resource
    private ICouponRepository couponRepository;

    /** 价格责任链（Spring 自动收集全部计算器，按 order 升序执行） */
    @Resource
    private List<PriceCalculator> priceCalculators;

    @Override
    public OrderAmountVO calculatePrice(String userId, int unitPrice, int count) {
        return calculatePrice(userId, unitPrice, count, null);
    }

    @Override
    public OrderAmountVO calculatePrice(String userId, int unitPrice, int count, Long userCouponId) {
        PriceCalculateContext context = PriceCalculateContext.builder()
                .userId(userId)
                .unitPrice(unitPrice)
                .count(count)
                .userCouponId(userCouponId)
                .build();

        List<PriceCalculator> chain = new ArrayList<>(priceCalculators);
        chain.sort(Comparator.comparingInt(PriceCalculator::order));
        for (PriceCalculator calculator : chain) {
            calculator.calculate(context);
        }

        OrderAmountVO amount = OrderAmountVO.builder()
                .totalPrice(context.getTotalPrice())
                .discountPrice(context.getDiscountPrice())
                .payPrice(context.getPayPrice())
                .couponId(context.getCouponId())
                .couponAmount(context.getCouponAmount() == null ? 0 : context.getCouponAmount())
                .build();
        log.info("价格责任链计算完成. userId={} payPrice={} discount={} couponId={} couponAmount={} detail={}",
                userId, amount.getPayPrice(), amount.getDiscountPrice(),
                amount.getCouponId(), amount.getCouponAmount(), context.getDiscountDetail());
        return amount;
    }

    @Override
    public OrderModel createOrder(CreateOrderCommandEntity command) {
        validateCommand(command);

        // 实物商品（EXPRESS）：地址必填并快照收件信息到订单（虚拟商品无收货地址）
        AddressEntity address = resolveExpressAddress(command);

        // 邮件商品（EMAIL）：收件邮箱必填并快照到订单（交付邮件送达地址）
        String receiverEmail = resolveEmail(command);

        OrderModel order = OrderModel.builder()
                .orderNo(orderNoGeneratorAdapter.nextOrderNo())
                .userId(command.getUserId())
                .status(OrderStatusEnumVO.CREATED)
                .productCount(command.getCount())
                .amount(command.getAmount())
                .couponId(command.getAmount().getCouponId())
                .couponAmount(command.getAmount().getCouponAmount())
                .deliveryType(command.getDeliveryType())
                .receiverName(address == null ? null : address.getReceiver())
                .receiverPhone(address == null ? null : address.getPhone())
                .receiverAddress(address == null ? null : joinAddress(address))
                .receiverEmail(receiverEmail)
                .remark(command.getRemark())
                .items(List.of(OrderItemEntity.builder()
                        .skuId(command.getSkuId())
                        .skuName(command.getSkuName())
                        .count(command.getCount())
                        .unitPrice(command.getUnitPrice())
                        .discountPrice(command.getAmount().getDiscountPrice())
                        .payPrice(command.getAmount().getPayPrice())
                        .extJson(command.getSkuExtJson())
                        .build()))
                .build();

        // repository事务内：订单 + 子单 + 流转日志 + DB 权威扣库存
        Long orderId = orderRepository.saveOrder(order);
        order.setId(orderId);

        orderRepository.saveOrderLog(OrderLogEntity.of(orderId, null, OrderStatusEnumVO.CREATED,
                command.getUserId(), "CREATE_ORDER"));

        // 用券核销（下单成功闭环）：UNUSED → USED + 回写核销订单号（优惠快照关联）
        if (command.getUserCouponId() != null && command.getAmount().getCouponId() != null) {
            boolean marked = couponRepository.markUsed(command.getUserCouponId(), order.getOrderNo());
            if (!marked) {
                log.warn("优惠券核销条件更新未命中（可能并发已核销），下单继续. userCouponId={} orderNo={}",
                        command.getUserCouponId(), order.getOrderNo());
            }
        }
        log.info("订单创建完成. orderNo={} userId={} payPrice={}",
                order.getOrderNo(), order.getUserId(), order.getAmount().getPayPrice());
        return order;
    }

    @Override
    public OrderModel markOrderPaid(String orderNo, String channelCode, String payMerchantOrderId, String operator) {
        OrderModel order = orderRepository.queryByOrderNo(orderNo);
        if (order == null) {
            throw new AppException(ResponseCode.ORDER_NOT_EXIST.getCode(), ResponseCode.ORDER_NOT_EXIST.getInfo());
        }
        // 状态机流转断言在业务模型（幂等：重复回调返回 false 直接放行）
        boolean changed = order.pay(channelCode, payMerchantOrderId, operator);
        if (!changed) {
            log.info("订单支付幂等跳过. orderNo={} status={}", orderNo, order.getStatus().getDesc());
            return order;
        }
        boolean updated = orderRepository.updateStatus(orderNo, OrderStatusEnumVO.CREATED, OrderStatusEnumVO.PAID, order.getPayTime());
        if (!updated) {
            // 并发竞争：状态已被其他回调流转，视为幂等成功
            log.info("订单支付并发幂等跳过. orderNo={}", orderNo);
            return order;
        }
        orderRepository.updatePayInfo(orderNo, channelCode, payMerchantOrderId, order.getPayTime());
        orderRepository.saveOrderLog(OrderLogEntity.of(order.getId(), OrderStatusEnumVO.CREATED,
                OrderStatusEnumVO.PAID, operator, "PAY_SUCCESS"));
        log.info("订单支付成功. orderNo={} channel={}", orderNo, channelCode);
        return order;
    }

    @Override
    public OrderModel cancelOrder(String orderNo, String userId) {
        OrderModel order = orderRepository.queryByOrderNoAndUser(orderNo, userId);
        if (order == null) {
            throw new AppException(ResponseCode.ORDER_NOT_EXIST.getCode(), ResponseCode.ORDER_NOT_EXIST.getInfo());
        }
        boolean changed = order.cancel(userId);
        if (!changed) {
            return order;
        }
        orderRepository.updateStatus(orderNo, OrderStatusEnumVO.CREATED, OrderStatusEnumVO.CANCELED, order.getCloseTime());
        orderRepository.saveOrderLog(OrderLogEntity.of(order.getId(), OrderStatusEnumVO.CREATED,
                OrderStatusEnumVO.CANCELED, userId, "CANCEL"));
        log.info("订单取消成功. orderNo={} userId={}", orderNo, userId);
        return order;
    }

    @Override
    public OrderModel queryByOrderNo(String orderNo) {
        return orderRepository.queryByOrderNo(orderNo);
    }

    @Override
    public OrderModel queryByOrderNoAndUser(String orderNo, String userId) {
        return orderRepository.queryByOrderNoAndUser(orderNo, userId);
    }

    @Override
    public List<OrderModel> queryPageByUser(String userId, int page, int size) {
        return orderRepository.queryPageByUser(userId, Math.max(page, 1), Math.min(Math.max(size, 1), 50));
    }

    @Override
    public List<OrderModel> queryPageAll(int page, int size, String keyword, String status, String beginTime, String endTime) {
        return orderRepository.queryPageAll(Math.max(page, 1), Math.min(Math.max(size, 1), 100),
                StringUtils.trimToNull(keyword), toStatusCode(trimToNull(status)),
                trimToNull(beginTime), trimToNull(endTime));
    }

    @Override
    public long countPageAll(String keyword, String status, String beginTime, String endTime) {
        return orderRepository.countPageAll(StringUtils.trimToNull(keyword), toStatusCode(trimToNull(status)),
                trimToNull(beginTime), trimToNull(endTime));
    }

    /**
     * 管理侧状态过滤参数归一：接口层传状态枚举名（CREATED/PAID/...），DB 存数字 code（10/20/...）。
     * 非法状态名直接置 null（不过滤），与 keyword 空口径一致；避免 SQL 侧 LIKE/相等误配。
     */
    private String toStatusCode(String statusName) {
        if (statusName == null) {
            return null;
        }
        try {
            return String.valueOf(com.crystal.vshop.model.trade.vo.OrderStatusEnumVO.valueOf(statusName).getCode());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private String trimToNull(String v) {
        return v == null || v.isBlank() ? null : v.trim();
    }

    /**
     * 经营统计（管理侧仪表盘）：近 dailyDays 天序列补零 + 状态分布 + 热销 TOP + 汇总卡数据。
     */
    @Override
    public java.util.List<java.util.Map<String, Object>> statusCounts(String beginTime, String endTime) {
        return orderRepository.statusCounts(beginTime, endTime);
    }

    @Override
    public java.util.Map<String, Object> statistics(int dailyDays) {
        int days = Math.min(Math.max(dailyDays, 1), 90);
        java.time.LocalDate start = java.time.LocalDate.now().minusDays(days - 1L);
        java.util.Map<String, Object> raw = orderRepository.statistics(start.toString(), 5);
        /* 每日序列补零：以日期字符串为键模型 SQL 结果，保证折线连续 */
        java.util.Map<String, long[]> daily = new java.util.LinkedHashMap<>();
        java.util.Map<String, Long> dailyGmv = new java.util.LinkedHashMap<>();
        for (int i = 0; i < days; i++) {
            String d = start.plusDays(i).toString();
            daily.put(d, new long[]{0, 0}); // [payOrders, createdOrders]
            dailyGmv.put(d, 0L);
        }
        for (Object o : (List<?>) raw.get("dailyPay")) {
            java.util.Map<?, ?> m = (java.util.Map<?, ?>) o;
            String d = String.valueOf(m.get("d"));
            if (daily.containsKey(d)) {
                long[] arr = daily.get(d);
                arr[0] = ((Number) m.get("cnt")).longValue();
                dailyGmv.put(d, ((Number) m.get("gmv")).longValue());
            }
        }
        for (Object o : (List<?>) raw.get("dailyCreated")) {
            java.util.Map<?, ?> m = (java.util.Map<?, ?>) o;
            String d = String.valueOf(m.get("d"));
            if (daily.containsKey(d)) {
                daily.get(d)[1] = ((Number) m.get("cnt")).longValue();
            }
        }
        List<java.util.Map<String, Object>> dailyList = new ArrayList<>();
        daily.forEach((d, arr) -> {
            java.util.Map<String, Object> row = new java.util.LinkedHashMap<>();
            row.put("date", d);
            row.put("payOrders", arr[0]);
            row.put("createdOrders", arr[1]);
            row.put("gmv", dailyGmv.get(d));
            dailyList.add(row);
        });

        java.util.Map<String, Object> out = new java.util.LinkedHashMap<>();
        out.put("statsTotal", raw.get("statsTotal"));
        out.put("statsToday", raw.get("statsToday"));
        out.put("daily", dailyList);
        out.put("statusDist", raw.get("statusDist"));
        out.put("topSku", raw.get("topSku"));
        out.put("userCount", raw.get("userCount"));
        out.put("productCount", raw.get("productCount"));
        return out;
    }

    @Override
    public List<OrderModel> queryTimeoutUnpaidOrderList(int timeoutMinutes) {
        return orderRepository.queryTimeoutUnpaidOrderList(Math.max(timeoutMinutes, 1), 100);
    }

    @Override
    public List<OrderModel> queryPaidUnDeliveredOrderList(int limit) {
        return orderRepository.queryPaidUnDeliveredOrderList(Math.min(Math.max(limit, 1), 100));
    }

    // ---------------- 内部支撑 ----------------

    /**
     * 实物商品地址快照：EXPRESS 商品地址必填（2116）且归属校验（2113）；
     * 虚拟商品忽略 addressNo 返回 null（无收货地址）
     */
    private AddressEntity resolveExpressAddress(CreateOrderCommandEntity command) {
        if (!com.crystal.vshop.model.product.vo.DeliveryTypeEnumVO.EXPRESS.getCode().equals(command.getDeliveryType())) {
            return null;
        }
        if (StringUtils.isBlank(command.getAddressNo())) {
            throw new AppException(ResponseCode.ADDRESS_REQUIRED.getCode(), ResponseCode.ADDRESS_REQUIRED.getInfo());
        }
        AddressEntity address = addressService.queryByAddressNoAndUser(command.getAddressNo(), command.getUserId());
        if (address == null) {
            throw new AppException(ResponseCode.ADDRESS_NOT_EXIST.getCode(), ResponseCode.ADDRESS_NOT_EXIST.getInfo());
        }
        return address;
    }

    /**
     * 邮件商品邮箱快照：EMAIL 商品收件邮箱必填（2117）+ 基础格式校验；
     * 非 EMAIL 商品忽略 email 返回 null
     */
    private String resolveEmail(CreateOrderCommandEntity command) {
        if (!com.crystal.vshop.model.product.vo.DeliveryTypeEnumVO.EMAIL.getCode().equals(command.getDeliveryType())) {
            return null;
        }
        String email = command.getEmail() == null ? null : command.getEmail().trim();
        if (StringUtils.isBlank(email)) {
            throw new AppException(ResponseCode.EMAIL_REQUIRED.getCode(), ResponseCode.EMAIL_REQUIRED.getInfo());
        }
        // 基础格式校验（非空 + 含 @ 与域名点号），完整可达性由发送通道感知
        if (!email.matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$")) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "收件邮箱格式非法: " + email);
        }
        return email;
    }

    private String joinAddress(AddressEntity address) {
        String region = address.getRegion() == null ? "" : address.getRegion();
        return address.getProvince() + address.getCity() + region + address.getDetailAddress();
    }

    private void validateCommand(CreateOrderCommandEntity command) {
        if (StringUtils.isBlank(command.getUserId())) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "下单用户为空");
        }
        if (command.getSkuId() == null || command.getCount() == null || command.getCount() <= 0) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "SKU 或购买数量非法");
        }
        if (command.getUnitPrice() == null || command.getUnitPrice() <= 0
                || command.getAmount() == null || command.getAmount().getPayPrice() == null) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "定价快照或金额非法");
        }
        if (StringUtils.isBlank(command.getDeliveryType())) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "发货类型为空");
        }
    }

    /**
     * 订单号生成已迁移至 IOrderNoGeneratorAdapter（Redis 号段发号器，infrastructure 实现）：
     * 多实例共享递增序列防撞号，订单表 order_no 唯一索引为最后兜底。
     */

}
