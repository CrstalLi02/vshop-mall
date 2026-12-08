package com.crystal.vshop.model.product;

import com.crystal.vshop.model.product.SkuEntity;
import com.crystal.vshop.model.product.vo.ProductStatusEnumVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 商品业务模型（SPU）
 * <p>
 * 模型 SKU 列表与上架状态：上架断言收口在本模型，
 * 交易域只能通过查询侧拿到模型快照，不允许绕过状态校验直接售卖。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductModel {

    /** 自增主键 */
    private Long id;

    /** 商品名称 */
    private String productName;

    /** 商品描述 */
    private String description;

    /** 默认发货类型（DeliveryTypeEnumVO.code，SKU 可覆盖） */
    private String deliveryType;

    /** 状态 */
    private ProductStatusEnumVO status;

    /** 对接来源（ProductSourceEnumVO.code；本地直建为 local） */
    private String sourceType;

    /** 销售平台渠道（一级渠道值，商品渠道归属；default=未分配） */
    private String saleChannel;

    /** 外部商品唯一标识（幂等键；本地直建为 null） */
    private String outNo;

    /** 商品级扩展信息 JSON（对接策略自解释，发货侧按渠道协议消费） */
    private String extJson;

    /** 是否支持退款：false 不支持（虚拟商品售出即消耗）true 支持 */
    private Boolean refundable;

    /** 退款时限（支付成功后 N 天内可申请，0/null=不限） */
    private Integer refundDays;

    /** 退款方式：auto 自动退款 / audit 管理员审批 */
    private String refundMode;

    /** SKU 列表 */
    private List<SkuEntity> skus;

    /**
     * 上架断言：未上架商品禁止售卖
     */
    public void assertOnShelf() {
        if (status != ProductStatusEnumVO.ON_SHELF) {
            throw new IllegalStateException("商品未上架: " + id);
        }
    }

}
