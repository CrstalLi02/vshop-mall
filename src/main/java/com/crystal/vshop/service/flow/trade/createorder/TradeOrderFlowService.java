package com.crystal.vshop.service.flow.trade.createorder;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import com.crystal.vshop.service.flow.ITradeOrderFlowService;
import com.crystal.vshop.model.trade.vo.OrderCreatedVO;
import com.crystal.vshop.service.flow.trade.createorder.factory.DefaultTradeOrderFlowFactory;
import com.crystal.vshop.integration.product.IStockDeductAdapter;
import com.crystal.vshop.model.trade.OrderModel;
import com.crystal.vshop.model.trade.CreateOrderCommandEntity;
import com.crystal.vshop.service.trade.IOrderService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 交易下单流程服务实现（wrench 策略树驱动 + 统一异常/补偿收口）
 */
@Slf4j
@Service
public class TradeOrderFlowService implements ITradeOrderFlowService {

    @Resource
    private DefaultTradeOrderFlowFactory tradeOrderFlowFactory;

    @Resource
    private IOrderService orderService;

    @Resource
    private IStockDeductAdapter stockDeductAdapter;

    @Override
    public OrderCreatedVO createOrder(CreateOrderCommandEntity command) {
        DefaultTradeOrderFlowFactory.DynamicContext context = DefaultTradeOrderFlowFactory.DynamicContext.builder().build();
        try {
            StrategyHandler<CreateOrderCommandEntity, DefaultTradeOrderFlowFactory.DynamicContext, OrderCreatedVO> handler =
                    tradeOrderFlowFactory.strategyHandler();
            return handler.apply(command, context);
        } catch (Exception e) {
            compensate(command, context, e);
            // AppException 原样抛出由 Trigger 统一收口；未知异常转 2105
            if (e instanceof com.crystal.vshop.common.exception.AppException appException) {
                throw appException;
            }
            log.error("交易下单未知异常. userId={} skuId={}", command.getUserId(), command.getSkuId(), e);
            throw new com.crystal.vshop.common.exception.AppException(
                    com.crystal.vshop.common.enums.ResponseCode.ORDER_CREATE_ERROR.getCode(),
                    com.crystal.vshop.common.enums.ResponseCode.ORDER_CREATE_ERROR.getInfo());
        }
    }

    @Override
    public void cancelOrder(String orderNo, String userId) {
        // 状态断言收口在业务模型（仅 CREATED 可取消）
        OrderModel order = orderService.cancelOrder(orderNo, userId);
        // 库存回补（Redis + DB 同步回补，补偿动作无需强一致）
        for (var item : order.getItems()) {
            stockDeductAdapter.restore(item.getSkuId(), item.getCount());
        }
        log.info("订单取消补偿完成. orderNo={} userId={}", orderNo, userId);
    }

    /**
     * 失败补偿：订单已落库 → 自动取消（含库存回补）；仅预扣未落单 → 回补 Redis 预扣额
     * <p>
     * 回补 Redis 预扣额与 IStockDeductAdapter.restore 不同：落单失败时 DB 库存未扣，
     * 只回补 Redis（restorePreDeducted），避免重复回补。
     */
    private void compensate(CreateOrderCommandEntity command, DefaultTradeOrderFlowFactory.DynamicContext context, Exception cause) {
        try {
            if (context.isOrderCreated() && context.getOrder() != null) {
                orderService.cancelOrder(context.getOrder().getOrderNo(), command.getUserId());
                for (var item : context.getOrder().getItems()) {
                    stockDeductAdapter.restore(item.getSkuId(), item.getCount());
                }
                log.info("下单失败补偿完成（订单已取消+库存回补）. orderNo={}", context.getOrder().getOrderNo());
            } else if (context.isStockPreDeducted() && command.getSkuId() != null) {
                // 仅回补 Redis 预扣额（DB 未扣）
                stockDeductAdapter.restoreRedisOnly(command.getSkuId(), command.getCount());
                log.info("下单失败补偿完成（Redis 预扣回补）. skuId={} count={}", command.getSkuId(), command.getCount());
            }
        } catch (Exception e) {
            log.error("下单失败补偿异常（需人工核对库存）. skuId={} count={}", command.getSkuId(), command.getCount(), e);
        }
    }

}
