package com.echochat.handler;

import com.echochat.util.JwtUtil;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

/**
 * WebSocket 握手拦截器
 * 
 * ===========================================
 * 【老师讲解】为什么需要这个拦截器？
 * ===========================================
 * - WebSocket 连接建立前需要验证用户身份
 * - 从 URL 参数中获取 JWT Token
 * - 解析 Token 获取用户 ID
 * - 将用户 ID 存储到 WebSocket 会话中
 * - 未验证通过则拒绝连接
 */
public class WebSocketInterceptor implements HandshakeInterceptor {

    /**
     * 握手前拦截
     * 
     * ===========================================
     * 【老师讲解】执行时机
     * ===========================================
     * 在 WebSocket 连接建立前调用
     * 用于验证用户身份，验证失败则拒绝连接
     * 
     * ===========================================
     * 【老师讲解】业务逻辑
     * ===========================================
     * 1. 从请求参数中获取 token
     * 2. 解析 token 获取用户 ID
     * 3. 将用户 ID 存储到 attributes 中（供后续处理器使用）
     * 4. 返回 true 表示验证通过，返回 false 表示拒绝连接
     * 
     * @param request 服务端 HTTP 请求
     * @param response 服务端 HTTP 响应
     * @param wsHandler WebSocket 处理器
     * @param attributes 会话属性（可存储用户信息）
     * @return true=允许连接，false=拒绝连接
     */
    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response, 
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) throws Exception {
        // 转换为 Servlet 请求以获取参数
        if (request instanceof ServletServerHttpRequest) {
            ServletServerHttpRequest servletRequest = (ServletServerHttpRequest) request;
            // 从 URL 参数中获取 token
            String token = servletRequest.getServletRequest().getParameter("token");
            
            if (token != null && !token.isEmpty()) {
                try {
                    // 解析 JWT Token 获取用户 ID
                    Long userId = JwtUtil.getUserIdFromToken(token);
                    if (userId != null) {
                        // 将用户 ID 存储到会话属性中
                        attributes.put("userId", userId);
                        return true;
                    }
                } catch (Exception e) {
                    // Token 解析失败，拒绝连接
                    return false;
                }
            }
        }
        // 没有 token 或验证失败，拒绝连接
        return false;
    }

    /**
     * 握手后处理
     * 
     * ===========================================
     * 【老师讲解】执行时机
     * ===========================================
     * 在 WebSocket 连接建立后调用
     * 可用于记录日志或执行其他后续操作
     * 
     * @param request 服务端 HTTP 请求
     * @param response 服务端 HTTP 响应
     * @param wsHandler WebSocket 处理器
     * @param exception 异常（如果有）
     */
    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response, 
                              WebSocketHandler wsHandler, Exception exception) {
        // 握手成功后的处理（可选）
        // 可以在这里记录连接日志
    }
}