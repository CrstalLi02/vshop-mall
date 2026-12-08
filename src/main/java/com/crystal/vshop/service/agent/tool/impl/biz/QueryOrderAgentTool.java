package com.crystal.vshop.service.agent.tool.impl.biz;

import com.crystal.vshop.integration.agent.ITradeQueryAdapter;
import com.crystal.vshop.model.agent.OrderViewEntity;
import com.crystal.vshop.service.agent.tool.AbstractAgentTool;
import com.crystal.vshop.service.agent.tool.ToolContext;
import com.crystal.vshop.service.agent.tool.ToolInputSchema;
import com.crystal.vshop.service.agent.tool.ToolSupport;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * query_order 工具：查我的订单详情/订单列表（强制登录用户归属过滤）
 */
@Component("query_order")
public class QueryOrderAgentTool extends AbstractAgentTool {

    private static final int MAX_PAGE_SIZE = 10;

    @Resource
    private ITradeQueryAdapter tradeQueryAdapter;

    @Override
    public String name() {
        return "query_order";
    }

    @Override
    public String description() {
        return "查询用户本人的订单。参数: orderNo(选填,提供则查该订单详情并校验归属)、page(选填,页码,默认1)、size(选填,每页条数,默认5,上限10)。";
    }

    @Override
    public ToolInputSchema inputSchema() {
        return ToolInputSchema.builder()
                .property("orderNo", ToolInputSchema.TYPE_STRING, "订单号（提供则查详情，不提供则查订单列表）")
                .property("page", ToolInputSchema.TYPE_INTEGER, "页码，默认 1")
                .property("size", ToolInputSchema.TYPE_INTEGER, "每页条数，默认 5，上限 10")
                .build();
    }

    @Override
    public String execute(String arguments, ToolContext context) {
        String userId = requireUserId(context);
        if (null == userId) {
            return "错误: 缺少登录用户身份，无法查询订单";
        }
        Map<String, Object> args = ToolSupport.parse(arguments);
        String orderNo = ToolSupport.stripQuotes(ToolSupport.text(args, "orderNo")).strip();
        if (!orderNo.isEmpty()) {
            return formatDetail(tradeQueryAdapter.queryOrderByNoAndUser(orderNo, userId), orderNo);
        }
        int page = Math.max(1, ToolSupport.intArg(args, "page", 1));
        int size = Math.min(MAX_PAGE_SIZE, Math.max(1, ToolSupport.intArg(args, "size", 5)));
        List<OrderViewEntity> orders = tradeQueryAdapter.queryOrderPageByUser(userId, page, size);
        if (orders.isEmpty()) {
            return "第 " + page + " 页没有订单";
        }
        StringBuilder sb = new StringBuilder("第 ").append(page).append(" 页订单（每页 ").append(size).append(" 条）:\n");
        for (OrderViewEntity order : orders) {
            sb.append("- ").append(order.getOrderNo())
                    .append(" | ").append(order.getStatusDesc())
                    .append(" | 应付 ").append(ToolSupport.yuan(order.getPayPrice()))
                    .append(" | 件数 ").append(order.getProductCount()).append('\n');
        }
        sb.append("可用 orderNo 查询单笔订单详情");
        return ToolSupport.clip(sb.toString(), 4000);
    }

    private String formatDetail(OrderViewEntity order, String orderNo) {
        if (null == order) {
            return "未找到订单 " + orderNo + "（不存在或非本人订单）";
        }
        StringBuilder sb = new StringBuilder("订单详情:\n");
        sb.append("订单号: ").append(order.getOrderNo()).append('\n');
        sb.append("状态: ").append(order.getStatusDesc()).append('\n');
        sb.append("商品总价: ").append(ToolSupport.yuan(order.getTotalPrice())).append('\n');
        sb.append("优惠总额: ").append(ToolSupport.yuan(order.getDiscountPrice()))
                .append("（其中券抵扣 ").append(ToolSupport.yuan(order.getCouponAmount())).append("）\n");
        sb.append("应付金额: ").append(ToolSupport.yuan(order.getPayPrice())).append('\n');
        if (null != order.getPayChannelCode()) {
            sb.append("支付渠道: ").append(order.getPayChannelCode())
                    .append("，支付时间: ").append(ToolSupport.time(order.getPayTime())).append('\n');
        }
        for (OrderViewEntity.Item item : order.getItems()) {
            sb.append("- ").append(item.getSkuName())
                    .append(" × ").append(item.getCount())
                    .append(" 单价 ").append(ToolSupport.yuan(item.getUnitPrice()))
                    .append(" 小计 ").append(ToolSupport.yuan(item.getPayPrice())).append('\n');
        }
        return sb.toString();
    }

    /** 登录用户身份提取（宿主 ToolContext 下发，模型不可伪造） */
    static String requireUserId(ToolContext context) {
        return null == context ? null : context.getUserId();
    }

}
