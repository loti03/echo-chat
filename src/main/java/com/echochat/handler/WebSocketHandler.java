package com.echochat.handler;

import com.echochat.service.WebSocketService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Map;

/**
 * WebSocket 消息处理器
 * 
 * ===========================================
 * 【老师讲解】为什么需要这个处理器？
 * ===========================================
 * - 处理 WebSocket 连接的生命周期
 * - 处理客户端发送的消息
 * - 管理用户连接状态
 * - 转发消息给目标用户
 */
public class WebSocketHandler extends TextWebSocketHandler {

    /**
     * WebSocket 服务（管理连接和消息推送）
     */
    private final WebSocketService webSocketService;

    /**
     * JSON 序列化工具
     */
    private final ObjectMapper objectMapper;

    /**
     * 构造函数注入依赖
     * 
     * ===========================================
     * 【老师讲解】为什么使用构造函数注入？
     * ===========================================
     * - 避免循环依赖问题
     * - 依赖不可变（final 字段）
     * - 更容易进行单元测试
     * 
     * @param webSocketService WebSocket 服务
     * @param objectMapper JSON 序列化工具
     */
    public WebSocketHandler(WebSocketService webSocketService, ObjectMapper objectMapper) {
        this.webSocketService = webSocketService;
        this.objectMapper = objectMapper;
    }

    /**
     * 连接建立时触发
     * 
     * ===========================================
     * 【老师讲解】执行时机
     * ===========================================
     * 客户端成功建立 WebSocket 连接后调用
     * 
     * ===========================================
     * 【老师讲解】业务逻辑
     * ===========================================
     * 1. 从会话属性中获取用户 ID（在拦截器中设置）
     * 2. 将用户的 WebSocketSession 存储到连接管理器
     * 3. 更新用户在线状态
     * 
     * @param session WebSocket 会话对象
     */
    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        // 从会话属性中获取用户 ID
        Long userId = (Long) session.getAttributes().get("userId");
        if (userId != null) {
            // 将用户连接存储到服务中
            webSocketService.addConnection(userId, session);
            System.out.println("WebSocket 连接建立: 用户ID=" + userId + ", SessionID=" + session.getId());
        }
    }

    /**
     * 接收到消息时触发
     * 
     * ===========================================
     * 【老师讲解】执行时机
     * ===========================================
     * 客户端发送消息到服务端时调用
     * 
     * ===========================================
     * 【老师讲解】业务逻辑
     * ===========================================
     * 1. 解析客户端发送的消息
     * 2. 根据消息类型分发处理
     * 3. 转发消息给目标用户或群组
     * 
     * @param session WebSocket 会话对象
     * @param message 客户端发送的消息
     */
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        // 获取用户 ID
        Long userId = (Long) session.getAttributes().get("userId");
        if (userId == null) {
            return;
        }

        // 获取消息内容
        String payload = message.getPayload();
        System.out.println("收到消息: 用户ID=" + userId + ", 内容=" + payload);

        // 解析消息并转发
        try {
            webSocketService.handleMessage(userId, payload);
        } catch (Exception e) {
            System.err.println("处理消息失败: " + e.getMessage());
        }
    }

    /**
     * 连接关闭时触发
     * 
     * ===========================================
     * 【老师讲解】执行时机
     * ===========================================
     * 客户端断开 WebSocket 连接时调用
     * 
     * ===========================================
     * 【老师讲解】业务逻辑
     * ===========================================
     * 1. 从连接管理器中移除用户的 WebSocketSession
     * 2. 更新用户在线状态
     * 
     * @param session WebSocket 会话对象
     * @param status 关闭状态码
     */
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        // 获取用户 ID
        Long userId = (Long) session.getAttributes().get("userId");
        if (userId != null) {
            // 从服务中移除用户连接
            webSocketService.removeConnection(userId);
            System.out.println("WebSocket 连接关闭: 用户ID=" + userId + ", 状态=" + status);
        }
    }

    /**
     * 传输错误时触发
     * 
     * ===========================================
     * 【老师讲解】执行时机
     * ===========================================
     * WebSocket 传输过程中发生错误时调用
     * 
     * @param session WebSocket 会话对象
     * @param exception 异常信息
     */
    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        System.err.println("WebSocket 传输错误: SessionID=" + session.getId() + ", 错误=" + exception.getMessage());
        // 错误处理：移除连接
        Long userId = (Long) session.getAttributes().get("userId");
        if (userId != null) {
            webSocketService.removeConnection(userId);
        }
    }
}