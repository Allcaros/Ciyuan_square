package com.dimension.square.config;

import com.dimension.square.interceptor.LoginInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;

/**
 * Web MVC 配置
 * - /api/**   → Controller（登录态由 @RequireLogin 控制）
 * - /images/** → 外部图片目录 file:images/
 * - /static/** → classpath:/static/（旧 SVG 兼容）
 * - /assets/** → 前端打包资源 classpath:/static/assets/
 * - /**       → SPA 兜底，返回 classpath:/static/index.html
 */
@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final LoginInterceptor loginInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(loginInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/error",
                        // API 公开接口（登录态由注解控制）
                        "/api/user/login",
                        "/api/user/register",
                        // 静态资源
                        "/static/**",
                        "/images/**",
                        "/assets/**",
                        // 前端 SPA 入口
                        "/",
                        "/index.html",
                        "/favicon.ico",
                        // Swagger
                        "/swagger-ui.html",
                        "/swagger-ui/**",
                        "/v3/api-docs/**",
                        "/doc.html",
                        "/webjars/**"
                );
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 1. 旧静态资源（兼容历史 /static/ 路径）
        registry.addResourceHandler("/static/**")
                .addResourceLocations("classpath:/static/");

        // 2. 图片资源（外部目录，jar 同级 images/）
        registry.addResourceHandler("/images/**")
                .addResourceLocations("file:images/");

        // 3. 前端打包资源（vite build 产物的 assets/）
        registry.addResourceHandler("/assets/**")
                .addResourceLocations("classpath:/static/assets/");

        // 4. Knife4j / Swagger 静态资源（必须在 /** 兜底之前注册，否则会被 SPA 兜底吞掉返回 index.html）
        registry.addResourceHandler("/doc.html")
                .addResourceLocations("classpath:/META-INF/resources/");
        registry.addResourceHandler("/webjars/**")
                .addResourceLocations("classpath:/META-INF/resources/webjars/");
        registry.addResourceHandler("/favicon.ico")
                .addResourceLocations("classpath:/META-INF/resources/");

        // 5. SPA 路由兜底：非静态资源请求统一返回 index.html
        //    注意：/api/** 会优先匹配 Controller，不会走到这里
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/")
                .resourceChain(true)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String resourcePath, Resource location) throws IOException {
                        Resource requested = location.createRelative(resourcePath);
                        // 静态资源存在则返回，否则返回 index.html（SPA 前端路由）
                        return requested.exists() && requested.isReadable()
                                ? requested
                                : new ClassPathResource("/static/index.html");
                    }
                });
    }
}
