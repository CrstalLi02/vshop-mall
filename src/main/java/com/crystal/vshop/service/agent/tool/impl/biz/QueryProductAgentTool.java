package com.crystal.vshop.service.agent.tool.impl.biz;

import com.crystal.vshop.integration.agent.IProductQueryAdapter;
import com.crystal.vshop.model.agent.AgentCardEntity;
import com.crystal.vshop.model.agent.ProductViewEntity;
import com.crystal.vshop.service.agent.tool.AbstractAgentTool;
import com.crystal.vshop.service.agent.tool.ToolContext;
import com.crystal.vshop.service.agent.tool.ToolInputSchema;
import com.crystal.vshop.service.agent.tool.ToolSupport;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * query_product 工具：查商品详情/上架商品列表（公开数据）
 */
@Component("query_product")
public class QueryProductAgentTool extends AbstractAgentTool {

    private static final int MAX_PAGE_SIZE = 10;

    @Resource
    private IProductQueryAdapter productQueryAdapter;

    @Override
    public String name() {
        return "query_product";
    }

    @Override
    public String description() {
        return "查询商品信息（价格/库存/销量/交付方式）。参数: productId(选填,提供则查商品详情)、page(选填,页码,默认1)、size(选填,每页条数,默认5,上限10)。";
    }

    @Override
    public ToolInputSchema inputSchema() {
        return ToolInputSchema.builder()
                .property("productId", ToolInputSchema.TYPE_INTEGER, "商品 ID（提供则查详情，不提供则查上架商品列表）")
                .property("page", ToolInputSchema.TYPE_INTEGER, "页码，默认 1")
                .property("size", ToolInputSchema.TYPE_INTEGER, "每页条数，默认 5，上限 10")
                .build();
    }

    @Override
    public String execute(String arguments, ToolContext context) {
        Map<String, Object> args = ToolSupport.parse(arguments);
        long productId = ToolSupport.intArg(args, "productId", 0);
        if (productId > 0) {
            ProductViewEntity product = productQueryAdapter.queryProductById(productId);
            if (null != product) {
                emitProductCard(context, product);
            }
            return formatDetail(product, productId);
        }
        int page = Math.max(1, ToolSupport.intArg(args, "page", 1));
        int size = Math.min(MAX_PAGE_SIZE, Math.max(1, ToolSupport.intArg(args, "size", 5)));
        List<ProductViewEntity> products = productQueryAdapter.queryOnShelfPage(page, size);
        if (products.isEmpty()) {
            return "第 " + page + " 页没有上架商品";
        }
        for (ProductViewEntity product : products) {
            emitProductCard(context, product);
        }
        StringBuilder sb = new StringBuilder("第 ").append(page).append(" 页上架商品:\n");
        for (ProductViewEntity product : products) {
            sb.append("- ID ").append(product.getProductId())
                    .append(" | ").append(product.getProductName())
                    .append(" | ").append(product.getDeliveryType())
                    .append(" | ").append(firstSkuPrice(product)).append(" 起\n");
        }
        return ToolSupport.clip(sb.toString(), 3000);
    }

    /** 推送商品导购卡片（经 ToolContext 回调，宿主未消费则空操作） */
    private void emitProductCard(ToolContext context, ProductViewEntity product) {
        if (null == product || null == product.getProductId()) {
            return;
        }
        context.emitCard(AgentCardEntity.product(
                product.getProductId(),
                product.getProductName(),
                product.getDeliveryType(),
                firstSkuPriceFen(product),
                (null == product.getSkus() || product.getSkus().isEmpty())
                        ? 0 : product.getSkus().stream().mapToInt(sku -> null == sku.getSales() ? 0 : sku.getSales()).sum()));
    }

    /** 首个 SKU 价格（分）；无 SKU 返回 0 */
    private Integer firstSkuPriceFen(ProductViewEntity product) {
        if (null == product.getSkus() || product.getSkus().isEmpty()) {
            return 0;
        }
        return product.getSkus().get(0).getPrice();
    }

    private String formatDetail(ProductViewEntity product, long productId) {
        if (null == product) {
            return "未找到商品 ID " + productId;
        }
        StringBuilder sb = new StringBuilder("商品详情:\n");
        sb.append("商品 ID: ").append(product.getProductId()).append('\n');
        sb.append("名称: ").append(product.getProductName()).append('\n');
        sb.append("描述: ").append(product.getDescription() == null ? "—" : product.getDescription()).append('\n');
        sb.append("交付方式: ").append(product.getDeliveryType()).append('\n');
        for (ProductViewEntity.Sku sku : product.getSkus()) {
            sb.append("- ").append(sku.getSkuName())
                    .append("（SKU ").append(sku.getSkuId()).append("）")
                    .append(" 售价 ").append(ToolSupport.yuan(sku.getPrice()))
                    .append(" 划线价 ").append(ToolSupport.yuan(sku.getMarketPrice()))
                    .append(" 库存 ").append(sku.getStock())
                    .append(" 已售 ").append(sku.getSales()).append('\n');
        }
        return ToolSupport.clip(sb.toString(), 4000);
    }

    /** 列表页取首个 SKU 价格作为"起价" */
    private String firstSkuPrice(ProductViewEntity product) {
        if (null == product.getSkus() || product.getSkus().isEmpty()) {
            return "—";
        }
        return ToolSupport.yuan(product.getSkus().get(0).getPrice());
    }

}
