package com.crystal.vshop.service.product.product.strategy.impl;

import com.crystal.vshop.repository.product.IProductFileRepository;
import com.crystal.vshop.model.product.ProductCommandEntity;
import com.crystal.vshop.model.product.ProductFileEntity;
import com.crystal.vshop.model.product.vo.ProductSourceEnumVO;
import com.crystal.vshop.service.product.product.strategy.AbstractProductIntegrateStrategy;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import com.alibaba.fastjson.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 本地库配置商品对接策略（管理侧直建，联调常驻）
 * <p>
 * 标准信息直接落库（现有 createProduct 流程迁入）：只消费商品名/描述/SKU 定价库存，
 * 扩展信息与渠道坐标不填不校验（本地商品的发货由 virtual_code/virtual_rights/express 承接）；
 * outNo 可空，空则不做幂等复用（管理侧可建同名商品）。
 * <p>
 * EMAIL 文件商品（§23）：SKU 携带 fileNo（管理侧上传 product_file 引用），
 * 本策略校验文件存在（2006）并组装 ext_json 邮件模板
 * （mailSubject/mailContent，占位符 {orderNo}/{skuName}/{downloadUrl} 交付时渲染）。
 */
@Slf4j
@Component
public class LocalProductIntegrateStrategy extends AbstractProductIntegrateStrategy {

    /** EMAIL 发货类型编码 */
    private static final String DELIVERY_TYPE_EMAIL = "email";

    /** 默认邮件主题模板（{orderNo}/{skuName} 交付时渲染） */
    private static final String DEFAULT_MAIL_SUBJECT = "您的商品已发货（订单 {orderNo}）";

    /** 默认邮件正文模板（{downloadUrl} 由下载令牌端口交付时生成渲染） */
    private static final String DEFAULT_MAIL_CONTENT = "感谢购买《{skuName}》。\n\n"
            + "下载链接（7 天内有效）：{downloadUrl}\n\n"
            + "订单号：{orderNo}\n\n如有问题请联系客服。";

    @Resource
    private IProductFileRepository productFileRepository;

    @Override
    public ProductSourceEnumVO source() {
        return ProductSourceEnumVO.LOCAL;
    }

    @Override
    protected ProductCommandEntity wrap(ProductCommandEntity command) {
        assertStandardInfo(command);
        command.setSourceType(ProductSourceEnumVO.LOCAL.getCode());
        wrapEmailFileSkus(command);
        return command;
    }

    /**
     * EMAIL 文件商品 SKU 包装：fileNo 校验存在（2006）并组装 ext_json 邮件模板快照；
     * 非 EMAIL 商品跳过（其余交付类型不消费文件资产）
     */
    private void wrapEmailFileSkus(ProductCommandEntity command) {
        if (!DELIVERY_TYPE_EMAIL.equals(command.getDeliveryType())) {
            return;
        }
        for (ProductCommandEntity.SkuItem sku : command.getSkus()) {
            if (StringUtils.isBlank(sku.getFileNo())) {
                throw new AppException(ResponseCode.PRODUCT_FILE_NOT_EXIST.getCode(),
                        "EMAIL 商品 SKU 需上传交付物文件（fileNo 为空）");
            }
            ProductFileEntity file = productFileRepository.queryByFileNo(sku.getFileNo());
            if (file == null || !"ENABLE".equals(file.getStatus())) {
                throw new AppException(ResponseCode.PRODUCT_FILE_NOT_EXIST.getCode(),
                        ResponseCode.PRODUCT_FILE_NOT_EXIST.getInfo() + ": " + sku.getFileNo());
            }
            sku.setExtJson(buildMailExtJson(file));
            log.info("EMAIL 商品 SKU 交付物模板组装完成. fileNo={} originalName={} skuName={}",
                    file.getFileNo(), file.getOriginalName(), sku.getSkuName());
        }
    }

    /**
     * 组装 SKU ext_json（邮件模板快照）：fileNo 随模板落库，交付时按 fileNo 生成下载令牌
     */
    private String buildMailExtJson(ProductFileEntity file) {
        Map<String, Object> ext = new HashMap<>();
        ext.put("fileNo", file.getFileNo());
        ext.put("fileName", file.getOriginalName());
        ext.put("mailSubject", DEFAULT_MAIL_SUBJECT);
        ext.put("mailContent", DEFAULT_MAIL_CONTENT);
        return JSON.toJSONString(ext);
    }

}
