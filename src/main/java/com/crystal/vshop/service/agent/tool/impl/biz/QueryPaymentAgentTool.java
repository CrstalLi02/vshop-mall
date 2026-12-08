package com.crystal.vshop.service.agent.tool.impl.biz;

import com.crystal.vshop.integration.agent.IPaymentQueryAdapter;
import com.crystal.vshop.integration.agent.ITradeQueryAdapter;
import com.crystal.vshop.model.agent.OrderViewEntity;
import com.crystal.vshop.model.agent.PaymentViewEntity;
import com.crystal.vshop.service.agent.tool.AbstractAgentTool;
import com.crystal.vshop.service.agent.tool.ToolContext;
import com.crystal.vshop.service.agent.tool.ToolInputSchema;
import com.crystal.vshop.service.agent.tool.ToolSupport;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * query_payment 工具：查订单支付状态（订单归属校验 → 商户单号 → 支付单）
 */
@Component("query_payment")
public class QueryPaymentAgentTool extends AbstractAgentTool {

    @Resource
    private ITradeQueryAdapter tradeQueryAdapter;

    @Resource
    private IPaymentQueryAdapter paymentQueryAdapter;

    @Override
    public String name() {
        return "query_payment";
    }

    @Override
    public String description() {
        return "查询订单的支付状态（是否已支付/支付渠道/支付时间）。参数: orderNo(必填)。";
    }

    @Override
    public ToolInputSchema inputSchema() {
        return ToolInputSchema.builder()
                .property("orderNo", ToolInputSchema.TYPE_STRING, "订单号（必填）")
                .required("orderNo")
                .build();
    }

    @Override
    public String execute(String arguments, ToolContext context) {
        String userId = QueryOrderAgentTool.requireUserId(context);
        if (null == userId) {
            return "错误: 缺少登录用户身份，无法查询支付状态";
        }
        Map<String, Object> args = ToolSupport.parse(arguments);
        String orderNo = ToolSupport.stripQuotes(ToolSupport.text(args, "orderNo")).strip();
        if (orderNo.isEmpty()) {
            return "错误: orderNo 必填";
        }
        // 先做订单归属校验（支付单经商户单号关联，归属权威来源是订单）
        OrderViewEntity order = tradeQueryAdapter.queryOrderByNoAndUser(orderNo, userId);
        if (null == order) {
            return "未找到订单 " + orderNo + "（不存在或非本人订单）";
        }
        // 未发起支付（无商户单号回写）
        if (null == order.getPayMerchantOrderId()) {
            return "订单 " + orderNo + " 状态为「" + order.getStatusDesc() + "」，尚未发起支付";
        }
        PaymentViewEntity payment = paymentQueryAdapter.queryByMerchantOrderId(order.getPayMerchantOrderId());
        if (null == payment) {
            return "订单 " + orderNo + " 状态为「" + order.getStatusDesc() + "」，未查到支付单";
        }
        StringBuilder sb = new StringBuilder("订单 ").append(orderNo).append(" 支付信息:\n");
        sb.append("支付状态: ").append(payment.getStatusDesc()).append('\n');
        sb.append("支付金额: ").append(ToolSupport.yuan(payment.getAmount())).append('\n');
        sb.append("支付渠道: ").append(payment.getChannelCode() == null ? "—" : payment.getChannelCode()).append('\n');
        sb.append("支付时间: ").append(ToolSupport.time(payment.getPayTime()));
        return sb.toString();
    }

}
