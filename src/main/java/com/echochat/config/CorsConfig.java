package com.echochat.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

/**
 * 跨域资源共享（CORS）配置类
 * 
 * ===========================================
 * 【老师讲解】什么是跨域？
 * ===========================================
 * 浏览器有一个安全策略叫"同源策略"：
 * - 只有当协议、域名、端口都相同时，才允许访问资源
 * - 如果不同源，就叫做"跨域"
 * 
 * 例如：
 * - 前端页面在 http://localhost:8081
 * - 后端 API 在 http://localhost:8080
 * - 端口不同，属于跨域
 * 
 * 如果不配置 CORS，浏览器会阻止前端发起请求。
 * 
 * ===========================================
 * 【老师讲解】这个类的作用
 * ===========================================
 * 配置哪些来源的请求可以访问后端 API：
 * - 允许所有来源（开发环境）
 * - 允许所有请求头
 * - 允许所有 HTTP 方法（GET、POST、PUT、DELETE 等）
 * - 允许携带 Cookie
 * 
 * ===========================================
 * 【老师讲解】与其他类的关系
 * ===========================================
 * 1. 与 SecurityConfig 配合
 *    - SecurityConfig 通过 .cors() 启用 CORS
 *    - CorsConfig 定义具体的跨域规则
 * 2. 被前端所有请求使用
 *    - 前端发起的任何跨域请求都会经过这个过滤器
 * 
 * ===========================================
 * 【老师讲解】位置说明
 * ===========================================
 * 位于 config 包下，通过 @Configuration 注解标识
 * 创建 CorsFilter Bean，自动注册到 Spring 的过滤器链中
 */
@Configuration
public class CorsConfig {

    /**
     * 创建 CORS 过滤器
     * 
     * ===========================================
     * 【老师讲解】配置说明
     * ===========================================
     * config.addAllowedOriginPattern("*")：允许所有来源
     *   - "*" 表示任意域名都可以访问
     *   - 生产环境应该指定具体域名，例如 "http://example.com"
     * 
     * config.addAllowedHeader("*")：允许所有请求头
     *   - 包括自定义头，如 Authorization（JWT Token）
     * 
     * config.addAllowedMethod("*")：允许所有 HTTP 方法
     *   - GET、POST、PUT、DELETE、OPTIONS 等
     * 
     * config.setAllowCredentials(true)：允许携带 Cookie
     *   - 如果前端需要发送 Cookie，必须设置为 true
     * 
     * config.setMaxAge(3600L)：预检请求缓存时间（秒）
     *   - 浏览器在发送复杂请求前会先发送 OPTIONS 请求
     *   - 这个设置表示浏览器可以缓存预检结果 1 小时
     * 
     * source.registerCorsConfiguration("/**", config)：对所有路径应用此配置
     */
    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();
        
        config.addAllowedOriginPattern("*");
        config.addAllowedHeader("*");
        config.addAllowedMethod("*");
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);
        
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        
        return new CorsFilter(source);
    }
}