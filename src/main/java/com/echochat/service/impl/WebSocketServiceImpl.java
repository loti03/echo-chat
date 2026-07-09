package com.echochat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.echochat.entity.FriendEntity;
import com.echochat.mapper.FriendMapper;
import com.echochat.service.MessageService;
import com.echochat.service.WebSocketService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WebSocket 服务实现类
 * 
 * ===========================================
 * 【老师讲解】核心功能
 * ===========================================
 * - 使用 ConcurrentHashMap 管理用户连接（线程安全）
 * - 支持一对一消息推送
 * - 支持群组消息广播
 * - 处理客户端消息并转发
 */
@Service
public class WebSocketServiceImpl implements WebSocketService {

    /**
     * 用户连接管理器
     * Key: 用户 ID, Value: WebSocketSession
     * 使用 ConcurrentHashMap 保证线程安全
     */
    private final Map<Long, WebSocketSession> userConnections = new ConcurrentHashMap<>();

    /**
     * JSON 工具类
     */
    @Autowired
    private ObjectMapper objectMapper;

    /**
     * 消息服务（用于离线消息存储）
     * 使用 @Lazy 解决循环依赖
     */
    @Autowired
    @Lazy
    private MessageService messageService;

    /**
     * 好友关系数据访问层
     * 用于获取用户的好友列表，以便广播在线状态
     */
    @Autowired
    private FriendMapper friendMapper;

    /**
     * 添加用户连接
     * 
     * ===========================================
     * 【老师讲解】业务逻辑
     * ===========================================
     * 1. 将用户 ID 和 WebSocketSession 存入 Map
     * 2. ConcurrentHashMap 保证多线程环境下的安全性
     * 3. 更新用户在线状态（可选）
     * 
     * @param userId 用户 ID
     * @param session WebSocket 会话对象
     */
    @Override
    public void addConnection(Long userId, WebSocketSession session) {
        userConnections.put(userId, session);
        System.out.println("用户上线: 用户ID=" + userId + ", 在线人数=" + userConnections.size());
        
        // 广播在线状态给好友
        broadcastOnlineStatus(userId, true);
    }

    /**
     * 移除用户连接
     * 
     * ===========================================
     * 【老师讲解】业务逻辑
     * ===========================================
     * 1. 从 Map 中移除用户连接
     * 2. 如果会话仍打开，主动关闭
     * 3. 更新用户在线状态（可选）
     * 
     * @param userId 用户 ID
     */
    @Override
    public void removeConnection(Long userId) {
        WebSocketSession session = userConnections.remove(userId);
        if (session != null && session.isOpen()) {
            try {
                session.close();
            } catch (IOException e) {
                System.err.println("关闭会话失败: " + e.getMessage());
            }
        }
        System.out.println("用户下线: 用户ID=" + userId + ", 在线人数=" + userConnections.size());
        
        // 广播离线状态给好友
        broadcastOnlineStatus(userId, false);
    }

    /**
     * 发送消息给单个用户
     * 
     * ===========================================
     * 【老师讲解】业务逻辑
     * ===========================================
     * 1. 根据用户 ID 获取 WebSocketSession
     * 2. 如果在线，直接推送消息
     * 3. 如果离线，消息会被 MessageService 存储到数据库
     * 
     * @param userId 用户 ID
     * @param message 消息内容（JSON 格式）
     */
    @Override
    public void sendMessage(Long userId, String message) {
        WebSocketSession session = userConnections.get(userId);
        if (session != null && session.isOpen()) {
            try {
                session.sendMessage(new TextMessage(message));
                System.out.println("推送消息成功: 用户ID=" + userId);
            } catch (IOException e) {
                System.err.println("推送消息失败: 用户ID=" + userId + ", 错误=" + e.getMessage());
                // 连接异常，移除连接
                removeConnection(userId);
            }
        } else {
            System.out.println("用户离线: 用户ID=" + userId + ", 消息将存储到数据库");
            // 用户离线，消息由 MessageService 存储
        }
    }

    /**
     * 发送消息给多个用户（群聊）
     * 
     * ===========================================
     * 【老师讲解】业务逻辑
     * ===========================================
     * 1. 遍历用户 ID 列表
     * 2. 对每个在线用户推送消息
     * 3. 离线用户的消息由 MessageService 存储
     * 
     * @param userIds 用户 ID 列表
     * @param message 消息内容（JSON 格式）
     */
    @Override
    public void sendMessageToUsers(List<Long> userIds, String message) {
        for (Long userId : userIds) {
            sendMessage(userId, message);
        }
    }

    /**
     * 处理客户端消息
     * 
     * ===========================================
     * 【老师讲解】业务逻辑
     * ===========================================
     * 1. 解析 JSON 消息
     * 2. 根据消息类型分发处理
     * 3. 转发消息给目标用户
     * 
     * ===========================================
     * 【老师讲解】消息格式
     * ===========================================
     * {
     *   "type": "CHAT",           // 消息类型
     *   "receiverId": 2,          // 接收者 ID
     *   "receiverType": 0,        // 接收者类型（0=私聊, 1=群聊）
     *   "content": "你好"         // 消息内容
     * }
     * 
     * @param senderId 发送者 ID
     * @param payload 消息内容（JSON 格式）
     */
    @Override
    public void handleMessage(Long senderId, String payload) {
        try {
            // 解析 JSON 消息
            JsonNode node = objectMapper.readTree(payload);
            
            // 获取消息类型
            String type = node.has("type") ? node.get("type").asText() : "";
            
            // 根据消息类型处理
            switch (type) {
                case "CHAT":
                    // 聊天消息
                    handleChatMessage(senderId, node);
                    break;
                case "PING":
                    // 心跳消息（保持连接）
                    handlePingMessage(senderId, node);
                    break;
                default:
                    System.err.println("未知消息类型: " + type);
            }
        } catch (Exception e) {
            System.err.println("解析消息失败: " + e.getMessage());
        }
    }

    /**
     * 处理聊天消息
     * 
     * ===========================================
     * 【老师讲解】业务逻辑
     * ===========================================
     * 1. 获取接收者 ID 和类型
     * 2. 获取消息内容
     * 3. 调用 MessageService 保存消息
     * 4. 推送给接收者（在线时）
     * 
     * @param senderId 发送者 ID
     * @param node JSON 消息节点
     */
    private void handleChatMessage(Long senderId, JsonNode node) {
        Long receiverId = node.has("receiverId") ? node.get("receiverId").asLong() : null;
        Integer receiverType = node.has("receiverType") ? node.get("receiverType").asInt() : 0;
        String content = node.has("content") ? node.get("content").asText() : "";
        
        if (receiverId == null || content.isEmpty()) {
            System.err.println("消息参数不完整");
            return;
        }
        
        // 调用 MessageService 保存消息并推送
        // MessageService 内部会处理离线消息存储
        messageService.sendMessage(senderId, receiverId, receiverType, 1, content);
    }

    /**
     * 处理心跳消息
     * 
     * ===========================================
     * 【老师讲解】业务逻辑
     * ===========================================
     * - 客户端定期发送 PING 消息保持连接
     * - 服务端可以回复 PONG（可选）
     * 
     * @param senderId 发送者 ID
     * @param node JSON 消息节点
     */
    private void handlePingMessage(Long senderId, JsonNode node) {
        // 心跳处理：可以回复 PONG，也可以忽略
        System.out.println("收到心跳: 用户ID=" + senderId);
    }

    /**
     * 检查用户是否在线
     * 
     * @param userId 用户 ID
     * @return true=在线，false=离线
     */
    @Override
    public boolean isOnline(Long userId) {
        WebSocketSession session = userConnections.get(userId);
        return session != null && session.isOpen();
    }

    /**
     * 获取在线用户数量
     * 
     * @return 在线用户数量
     */
    @Override
    public int getOnlineCount() {
        return userConnections.size();
    }

    /**
     * 广播用户在线状态给好友
     * 
     * ===========================================
     * 【老师讲解】业务逻辑
     * ===========================================
     * 1. 查询用户的好友列表
     * 2. 构建在线状态消息
     * 3. 推送给每个在线的好友
     * 
     * ===========================================
     * 【老师讲解】消息格式
     * ===========================================
     * {
     *   "type": "ONLINE_STATUS",
     *   "userId": 1,
     *   "online": true
     * }
     * 
     * @param userId 用户 ID
     * @param online 是否在线
     */
    private void broadcastOnlineStatus(Long userId, boolean online) {
        try {
            // 查询用户的好友列表
            LambdaQueryWrapper<FriendEntity> friendQuery = new LambdaQueryWrapper<>();
            friendQuery.eq(FriendEntity::getUserId, userId);
            List<FriendEntity> friends = friendMapper.selectList(friendQuery);
            
            if (friends.isEmpty()) {
                return;
            }
            
            // 构建在线状态消息
            Map<String, Object> statusData = new HashMap<>();
            statusData.put("type", "ONLINE_STATUS");
            statusData.put("userId", userId);
            statusData.put("online", online);
            String jsonMessage = objectMapper.writeValueAsString(statusData);
            
            // 推送给每个好友
            for (FriendEntity friend : friends) {
                sendMessage(friend.getFriendId(), jsonMessage);
            }
            
            System.out.println("广播在线状态: 用户ID=" + userId + ", 在线=" + online + ", 好友数=" + friends.size());
        } catch (Exception e) {
            System.err.println("广播在线状态失败: " + e.getMessage());
        }
    }
}