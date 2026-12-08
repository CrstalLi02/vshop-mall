package com.crystal.vshop.service.product.product;

import com.crystal.vshop.integration.product.IApiTokenChannelAdapter;
import com.crystal.vshop.repository.product.IProductRepository;
import com.crystal.vshop.model.product.ProductModel;
import com.crystal.vshop.model.product.ProductCommandEntity;
import com.crystal.vshop.service.product.product.strategy.impl.ApiTokenProductIntegrateStrategy;
import com.crystal.vshop.service.product.product.strategy.impl.LocalProductIntegrateStrategy;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 商品创建策略路由与幂等单测（纯业务，不依赖 Spring）
 * <p>
 * 验证商品库核心约定：createProduct 依 sourceType（ProductSourceEnumVO）路由创建策略
 * （local/api_token 各自命中）、幂等复用（同源同 outNo 重复创建不重复落库）、
 * api_token 扩展信息强校验、未知来源拒绝（2004）。真实策略 + Mock repository，走完整模板链路。
 */
@ExtendWith(MockitoExtension.class)
class ProductServiceCreateTest {

    @Mock
    private IProductRepository productRepository;

    @Mock
    private IApiTokenChannelAdapter apiTokenChannelAdapter;

    @InjectMocks
    private LocalProductIntegrateStrategy localStrategy;

    @InjectMocks
    private ApiTokenProductIntegrateStrategy apiTokenStrategy;

    private ProductService productService;

    @BeforeEach
    void setUp() {
        productService = new ProductService(productRepository, List.of(localStrategy, apiTokenStrategy));
    }

    private ProductCommandEntity apiTokenCommand() {
        return ProductCommandEntity.builder()
                .sourceType("api_token")
                .outNo("newapi-plan-2026")
                .productName("AI 助手 API 调用包")
                .description("购买后自动创建售卖 Key")
                .extJson("{\"expiredTime\":1798640098}")
                .skus(List.of(ProductCommandEntity.SkuItem.builder()
                        .skuName("基础包·50万 quota")
                        .price(1990)
                        .marketPrice(2990)
                        .stock(100)
                        .extJson("{\"remainQuota\":500000,\"unlimitedQuota\":false}")
                        .build()))
                .channel(ProductCommandEntity.ChannelInfo.builder()
                        .apiUrl("http://180.76.188.127:3000/api/token/")
                        .appToken("session-token")
                        .build())
                .build();
    }

    private ProductCommandEntity localCommand() {
        return ProductCommandEntity.builder()
                .productName("星球年度会员")
                .deliveryType("virtual_code")
                .skus(List.of(ProductCommandEntity.SkuItem.builder()
                        .skuName("标准版")
                        .price(9900)
                        .marketPrice(19900)
                        .stock(100)
                        .build()))
                .build();
    }

    private ProductModel aggregateOf(Long id, String sourceType, String outNo) {
        return ProductModel.builder()
                .id(id)
                .productName("any")
                .sourceType(sourceType)
                .outNo(outNo)
                .skus(List.of())
                .build();
    }

    @Test
    @DisplayName("api_token 创建：命中 API Token 策略，渠道预检 + 强制 channel_api 交付 + 落库回读")
    void createProduct_apiToken_wrappedAndSaved() {
        when(productRepository.queryBySourceAndOutNo("api_token", "newapi-plan-2026")).thenReturn(null);
        when(productRepository.createProduct(any())).thenReturn(6L);
        when(productRepository.queryById(6L)).thenReturn(aggregateOf(6L, "api_token", "newapi-plan-2026"));

        Long productId = productService.createProduct(apiTokenCommand());

        assertEquals(6L, productId);
        verify(apiTokenChannelAdapter).verifyChannel(any());

        // 包装结果：强制渠道交付 + 渠道坐标携带 token 协议标识
        ArgumentCaptor<ProductCommandEntity> captor = ArgumentCaptor.forClass(ProductCommandEntity.class);
        verify(productRepository).createProduct(captor.capture());
        assertEquals("channel_api", captor.getValue().getDeliveryType());
        assertEquals("api_token", captor.getValue().getSourceType());
        assertEquals("{\"protocol\":\"token\"}", captor.getValue().getChannel().getExtJson());
        verify(productRepository).queryById(6L);
    }

    @Test
    @DisplayName("创建幂等：同源同 outNo 已创建 → 复用既有商品，不再落库")
    void createProduct_duplicateOutNo_reuseExisting() {
        when(productRepository.queryBySourceAndOutNo("api_token", "newapi-plan-2026"))
                .thenReturn(aggregateOf(6L, "api_token", "newapi-plan-2026"));

        Long productId = productService.createProduct(apiTokenCommand());

        assertEquals(6L, productId);
        verify(productRepository, never()).createProduct(any());
        verify(apiTokenChannelAdapter, never()).verifyChannel(any());
    }

    @Test
    @DisplayName("createProduct 显式 local：路由本地直建策略")
    void createProduct_localSource_routedToLocalStrategy() {
        ProductCommandEntity command = localCommand();
        command.setSourceType("local");
        when(productRepository.createProduct(any())).thenReturn(9L);
        when(productRepository.queryById(9L)).thenReturn(aggregateOf(9L, "local", null));

        assertEquals(9L, productService.createProduct(command));
        verify(productRepository).createProduct(any());
        verify(productRepository, never()).queryBySourceAndOutNo(anyString(), anyString());
    }

    @Test
    @DisplayName("createProduct 未指定来源：缺省 local 本地直建")
    void createProduct_blankSource_defaultLocal() {
        when(productRepository.createProduct(any())).thenReturn(9L);
        when(productRepository.queryById(9L)).thenReturn(aggregateOf(9L, "local", null));

        assertEquals(9L, productService.createProduct(localCommand()));
    }

    @Test
    @DisplayName("未知来源：路由直接拒绝（PRODUCT_SOURCE_NOT_SUPPORT）")
    void createProduct_unknownSource_rejected() {
        AppException ex = assertThrows(AppException.class,
                () -> productService.createProduct(ProductCommandEntity.builder().sourceType("union").build()));
        assertEquals(ResponseCode.PRODUCT_SOURCE_NOT_SUPPORT.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("api_token 幂等键缺失：拒绝创建（无法防重复创建）")
    void createProduct_apiTokenWithoutOutNo_rejected() {
        ProductCommandEntity command = apiTokenCommand();
        command.setOutNo(null);
        AppException ex = assertThrows(AppException.class, () -> productService.createProduct(command));
        assertEquals(ResponseCode.ILLEGAL_PARAMETER.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("api_token SKU 扩展信息缺额度：拒绝创建")
    void createProduct_skuWithoutQuota_rejected() {
        ProductCommandEntity command = apiTokenCommand();
        command.getSkus().get(0).setExtJson("{\"unlimitedQuota\":false}");
        AppException ex = assertThrows(AppException.class, () -> productService.createProduct(command));
        assertEquals(ResponseCode.ILLEGAL_PARAMETER.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("api_token 渠道坐标缺失：拒绝创建（PRODUCT_CHANNEL_INVALID）")
    void createProduct_apiTokenWithoutChannel_rejected() {
        ProductCommandEntity command = apiTokenCommand();
        command.setChannel(null);
        AppException ex = assertThrows(AppException.class, () -> productService.createProduct(command));
        assertEquals(ResponseCode.PRODUCT_CHANNEL_INVALID.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("上下架：商品不存在拒绝（2001），下架触达repository流转")
    void updateShelfStatus_notExistAndOffShelf() {
        when(productRepository.queryById(404L)).thenReturn(null);
        AppException ex = assertThrows(AppException.class,
                () -> productService.updateShelfStatus(404L, true));
        assertEquals(ResponseCode.PRODUCT_NOT_EXIST.getCode(), ex.getCode());

        when(productRepository.queryById(6L)).thenReturn(aggregateOf(6L, "local", null));
        productService.updateShelfStatus(6L, false);
        verify(productRepository).updateShelfStatus(6L,
                com.crystal.vshop.model.product.vo.ProductStatusEnumVO.OFF_SHELF);
    }

}
