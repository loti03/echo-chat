package com.echochat.service;

import org.springframework.web.socket.WebSocketSession;

/**
 * WebSocket 服务接口
 * 
 * ===========================================
 * 【老师讲解】负责哪些业务？
 * ===========================================
 * 本接口负责 WebSocket 连接管理和消息推送：
 * 1. 管理用户与 WebSocketSession 的映射关系
 * 2. 添加/移除用户连接
 * 3. 发送消息给单个用户
 * 4. 发送消息给多个用户（群聊）
 * 5. 处理客户端消息
 */
public interface WebSocketService {

    /**
     * 添加用户连接
     * 
     * ===========================================
     * 【老师讲解】方法说明
     * ===========================================
     * - 将用户 ID 与 WebSocketSession 关联存储
     * - 支持一个用户多个设备连接
     * 
     * @param userId 用户 ID
     * @param session WebSocket 会话对象
     */
    void addConnection(Long userId, WebSocketSession session);

    /**
     * 移除用户连接
     * 
     * ===========================================
     * 【老师讲解】方法说明
     * ===========================================
     * - 断开连接时从存储中移除
     * - 如果用户有多个连接，只移除当前连接
     * 
     * @param userId 用户 ID
     */
    void removeConnection(Long userId);

    /**
     * 发送消息给单个用户
     * 
     * ===========================================
     * 【老师讲解】方法说明
     * ===========================================
     * - 根据用户 ID 获取 WebSocketSession
     * - 通过 WebSocketSession 发送消息
     * - 如果用户不在线，消息会存储到数据库（离线消息）
     * 
     * @param userId 用户 ID
     * @param message 消息内容（JSON 格式）
     */
    void sendMessage(Long userId, String message);

    /**
     * 发送消息给多个用户（群聊）
     * 
     * ===========================================
     * 【老师讲解】方法说明
     * ===========================================
     * - 遍历所有在线的群成员
     * - 逐个发送消息
     * - 跳过消息发送者（可选）
     * 
     * @param userIds 用户 ID 列表
     * @param message 消息内容（JSON 格式）
     */
    void sendMessageToUsers(java.util.List<Long> userIds, String message);

    /**
     * 处理客户端消息
     * 
     * ===========================================
     * 【老师讲解】方法说明
     * ===========================================
     * - 解析客户端发送的消息
     * - 根据消息类型进行处理
     * - 转发消息给目标用户或群组
     * 
     * @param senderId 发送者 ID
     * @param payload 消息内容（JSON 格式）
     */
    void handleMessage(Long senderId, String payload);

    /**
     * 检查用户是否在线
     * 
     * ===========================================
     * 【老师讲解】方法说明
     * ===========================================
     * - 判断用户是否有活跃的 WebSocket 连接
     * - 用于消息发送时决定是推送还是存储
     * 
     * @param userId 用户 ID
     * @return true=在线，false=离线
     */
    boolean isOnline(Long userId);

    /**
     * 获取在线用户数量
     * 
     * ===========================================
     * 【老师讲解】方法说明
     * ===========================================
     * - 返回当前在线的用户总数
     * - 用于统计或显示在线用户列表
     * 
     * @return 在线用户数量
     */
    int getOnlineCount();
}