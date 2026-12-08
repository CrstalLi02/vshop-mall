package com.crystal.vshop.service.agent.tool.impl.biz;

import com.crystal.vshop.integration.agent.ITradeQueryAdapter;
import com.crystal.vshop.model.agent.AftersaleViewEntity;
import com.crystal.vshop.service.agent.tool.AbstractAgentTool;
import com.crystal.vshop.service.agent.tool.ToolContext;
import com.crystal.vshop.service.agent.tool.ToolInputSchema;
import com.crystal.vshop.service.agent.tool.ToolSupport;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * query_aftersale 工具：查售后单进度/我的售后列表（强制归属过滤）
 */
@Component("query_aftersale")
public class QueryAftersaleAgentTool extends AbstractAgentTool {

    private static final int MAX_LIMIT = 10;

    @Resource
    private ITradeQueryAdapter tradeQueryAdapter;

    @Override
    public String name() {
        return "query_aftersale";
    }

    @Override
    public String description() {
        return "查询用户的退款/售后进度。参数: afterSaleNo(选填,提供则查该售后单详情并校验归属)、limit(选填,列表条数,默认5,上限10)。";
    }

    @Override
    public ToolInputSchema inputSchema() {
        return ToolInputSchema.builder()
                .property("afterSaleNo", ToolInputSchema.TYPE_STRING, "售后单号（提供则查详情，不提供则查售后列表）")
                .property("limit", ToolInputSchema.TYPE_INTEGER, "列表条数，默认 5，上限 10")
                .build();
    }

    @Override
    public String execute(String arguments, ToolContext context) {
        String userId = QueryOrderAgentTool.requireUserId(context);
        if (null == userId) {
            return "错误: 缺少登录用户身份，无法查询售后进度";
        }
        Map<String, Object> args = ToolSupport.parse(arguments);
        String afterSaleNo = ToolSupport.stripQuotes(ToolSupport.text(args, "afterSaleNo")).strip();
        if (!afterSaleNo.isEmpty()) {
            return formatDetail(tradeQueryAdapter.queryAftersaleByNoAndUser(afterSaleNo, userId), afterSaleNo);
        }
        int limit = Math.min(MAX_LIMIT, Math.max(1, ToolSupport.intArg(args, "limit", 5)));
        List<AftersaleViewEntity> list = tradeQueryAdapter.queryAftersaleListByUser(userId, limit);
        if (list.isEmpty()) {
            return "没有售后记录";
        }
        StringBuilder sb = new StringBuilder("最近的售后单:\n");
        for (AftersaleViewEntity aftersale : list) {
            sb.append("- ").append(aftersale.getAfterSaleNo())
                    .append(" | 订单 ").append(aftersale.getOrderNo())
                    .append(" | ").append(aftersale.getStatusDesc())
                    .append(" | 退款 ").append(ToolSupport.yuan(aftersale.getRefundAmount())).append('\n');
        }
        return ToolSupport.clip(sb.toString(), 3000);
    }

    private String formatDetail(AftersaleViewEntity aftersale, String afterSaleNo) {
        if (null == aftersale) {
            return "未找到售后单 " + afterSaleNo + "（不存在或非本人售后单）";
        }
        StringBuilder sb = new StringBuilder("售后单详情:\n");
        sb.append("售后单号: ").append(aftersale.getAfterSaleNo()).append('\n');
        sb.append("关联订单: ").append(aftersale.getOrderNo()).append('\n');
        sb.append("状态: ").append(aftersale.getStatusDesc()).append('\n');
        sb.append("退款金额: ").append(ToolSupport.yuan(aftersale.getRefundAmount())).append('\n');
        sb.append("申请原因: ").append(aftersale.getReason() == null ? "—" : aftersale.getReason()).append('\n');
        if (null != aftersale.getFailReason()) {
            sb.append("失败原因: ").append(aftersale.getFailReason()).append('\n');
        }
        sb.append("退款时间: ").append(ToolSupport.time(aftersale.getRefundTime()));
        return sb.toString();
    }

}
