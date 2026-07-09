package com.echochat.config;

import com.echochat.handler.WebSocketHandler;
import com.echochat.handler.WebSocketInterceptor;
import com.echochat.service.WebSocketService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * WebSocket 配置类
 * 
 * ===========================================
 * 【老师讲解】为什么需要这个类？
 * ===========================================
 * - Spring Boot 默认不启用 WebSocket
 * - 需要手动配置 WebSocket 端点和处理器
 * - 配置握手拦截器用于验证用户身份
 * - 配置跨域支持
 */
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    /**
     * WebSocket 服务
     */
    private final WebSocketService webSocketService;

    /**
     * JSON 序列化工具
     */
    private final ObjectMapper objectMapper;

    /**
     * 构造函数注入依赖
     */
    public WebSocketConfig(WebSocketService webSocketService, ObjectMapper objectMapper) {
        this.webSocketService = webSocketService;
        this.objectMapper = objectMapper;
    }

    /**
     * 注册 WebSocket 端点和处理器
     * 
     * ===========================================
     * 【老师讲解】配置说明
     * ===========================================
     * - addHandler：注册 WebSocket 处理器
     * - addInterceptors：添加握手拦截器（在连接建立前验证用户）
     * - setAllowedOriginPatterns：允许所有来源（开发环境）
     * - withSockJS：启用 SockJS 支持（兼容不支持 WebSocket 的浏览器）
     * 
     * ===========================================
     * 【老师讲解】端点说明
     * ===========================================
     * - /ws：WebSocket 连接端点
     * - 前端通过 ws://localhost:8081/ws 连接
     * - 需要在 URL 参数中携带 token：ws://localhost:8081/ws?token=xxx
     */
    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(webSocketHandler(), "/websocket")
                .addInterceptors(webSocketInterceptor())
                .setAllowedOriginPatterns("*");
    }

    /**
     * 创建 WebSocketHandler Bean
     * 
     * ===========================================
     * 【老师讲解】为什么手动创建？
     * ===========================================
     * - 避免循环依赖问题
     * - 更明确地控制 Bean 的创建顺序
     */
    @Bean
    public WebSocketHandler webSocketHandler() {
        return new WebSocketHandler(webSocketService, objectMapper);
    }

    /**
     * 创建 WebSocketInterceptor Bean
     * 
     * ===========================================
     * 【老师讲解】为什么手动创建？
     * ===========================================
     * - 避免循环依赖问题
     * - 更明确地控制 Bean 的创建顺序
     */
    @Bean
    public WebSocketInterceptor webSocketInterceptor() {
        return new WebSocketInterceptor();
    }
}