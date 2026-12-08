package com.crystal.vshop.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 商品详情页短链（JD 风格，可分享独立页）
 * <p>
 * /item/{productId} → forward 到商品详情页静态资源 /web/product.html。
 * 浏览器地址栏始终保持 /item/{productId}（对标 item.jd.com/&lt;id&gt;.html），
 * 详情页脚本自行从 pathname 解析商品 ID，分享链接形如 http://localhost:8091/item/1。
 * <p>
 * 该路径不在 /api/v1/** 拦截范围内（见 AuthTokenInterceptorConfig），
 * 商品浏览为游客公开能力（商城首页/详情页公开，领券/下单仍需登录）。
 */
@Configuration
public class ItemShortLinkConfig implements WebMvcConfigurer {

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/item/*").setViewName("forward:/web/product.html");
    }

}
