package com.echochat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.echochat.entity.ChatGroupEntity;
import com.echochat.entity.FriendEntity;
import com.echochat.entity.GroupMemberEntity;
import com.echochat.entity.MessageEntity;
import com.echochat.entity.UserEntity;
import com.echochat.mapper.ChatGroupMapper;
import com.echochat.mapper.FriendMapper;
import com.echochat.mapper.GroupMemberMapper;
import com.echochat.mapper.MessageMapper;
import com.echochat.mapper.UserMapper;
import com.echochat.service.AiChatService;
import com.echochat.service.ConversationService;
import com.echochat.service.MessageService;
import com.echochat.service.WebSocketService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 消息服务实现类。
 *
 * 这一层属于 Service 层，负责处理消息相关的业务规则：
 * 1. 发送消息前校验用户、好友关系或群成员关系。
 * 2. 保存消息到 message 表。
 * 3. 查询聊天记录时校验当前用户是否有权限查看该会话。
 * 4. 标记消息已读。
 *
 * Controller 只负责接收参数和返回结果；Mapper 只负责操作数据库。
 * 业务判断统一放在 Service，符合 MVC 分层。
 */
@Service
public class MessageServiceImpl implements MessageService {

    private final MessageMapper messageMapper;
    private final UserMapper userMapper;
    private final FriendMapper friendMapper;
    private final ChatGroupMapper chatGroupMapper;
    private final GroupMemberMapper groupMemberMapper;
    private final ConversationService conversationService;
    private final WebSocketService webSocketService;
    private final ObjectMapper objectMapper;
    
    /**
     * AI 聊天服务
     * 用于处理 AI 用户的消息回复
     * 使用 @Lazy 解决循环依赖问题
     */
    private final AiChatService aiChatService;

    public MessageServiceImpl(MessageMapper messageMapper,
                              UserMapper userMapper,
                              FriendMapper friendMapper,
                              ChatGroupMapper chatGroupMapper,
                              GroupMemberMapper groupMemberMapper,
                              ConversationService conversationService,
                              @Lazy WebSocketService webSocketService,
                              ObjectMapper objectMapper,
                              @Lazy AiChatService aiChatService) {
        this.messageMapper = messageMapper;
        this.userMapper = userMapper;
        this.friendMapper = friendMapper;
        this.chatGroupMapper = chatGroupMapper;
        this.groupMemberMapper = groupMemberMapper;
        this.conversationService = conversationService;
        this.webSocketService = webSocketService;
        this.objectMapper = objectMapper;
        this.aiChatService = aiChatService;
    }

    /**
     * 发送消息。
     *
     * 私聊消息：
     * - receiverType = 0
     * - receiverId 表示接收用户 ID
     * - 必须先确认双方已经是好友
     *
     * 群聊消息：
     * - receiverType = 1
     * - receiverId 表示群组 ID
     * - 必须先确认发送者是群成员
     */
    @Override
    public MessageEntity sendMessage(Long senderId, Long receiverId, Integer receiverType, Integer type, String content) {
        validateBasicMessageParams(senderId, receiverId, receiverType, type, content);

        if (receiverType == 0) {
            ensurePrivateChatAllowed(senderId, receiverId);
        } else {
            ensureGroupChatAllowed(senderId, receiverId);
        }

        MessageEntity message = new MessageEntity();
        message.setSenderId(senderId);
        message.setReceiverId(receiverId);
        message.setReceiverType(receiverType);
        message.setType(type);
        message.setContent(content == null ? "" : content.trim());
        message.setIsRead(0);
        message.setCreatedAt(LocalDateTime.now());

        messageMapper.insert(message);
        conversationService.syncAfterMessage(message);
        
        // 通过 WebSocket 推送消息给接收者
        pushMessageViaWebSocket(message);
        
        // ===========================================
        // 【老师讲解】AI 用户消息处理
        // ===========================================
        // 如果接收者是 AI 用户，调用 AI API 获取回复
        // AI 回复也保存到数据库，并推送给发送者
        // 保持聊天记录完整
        if (receiverType == 0 && aiChatService.isAiUser(receiverId)) {
            processAiReply(senderId, receiverId, content);
        }
        
        return message;
    }

    /**
     * 处理 AI 用户的回复
     * 
     * ===========================================
     * 【老师讲解】业务流程
     * ===========================================
     * 1. 调用 AiChatService.getReply() 获取 AI 回复
     * 2. 创建 AI 回复消息实体
     * 3. 保存到 message 表
     * 4. 更新会话信息
     * 5. 通过 WebSocket 推送给用户
     * 
     * ===========================================
     * 【老师讲解】为什么异步处理？
     * ===========================================
     * AI API 调用可能需要较长时间（1-5秒）
     * 如果同步处理，会阻塞用户的消息发送
     * 使用异步线程处理，用户可以立即收到自己的消息
     * 
     * @param senderId 原消息发送者 ID（现在是 AI 回复的接收者）
     * @param receiverId AI 用户 ID（现在是 AI 回复的发送者）
     * @param userMessage 用户发送的消息内容
     */
    private void processAiReply(Long senderId, Long receiverId, String userMessage) {
        new Thread(() -> {
            try {
                // 调用 AI API 获取回复
                String aiReply = aiChatService.getReply(userMessage);
                
                // 创建 AI 回复消息实体
                MessageEntity aiMessage = new MessageEntity();
                aiMessage.setSenderId(receiverId);      // AI 用户作为发送者
                aiMessage.setReceiverId(senderId);      // 原发送者作为接收者
                aiMessage.setReceiverType(0);           // 私聊
                aiMessage.setType(1);                   // 文本消息
                aiMessage.setContent(aiReply);
                aiMessage.setIsRead(0);
                aiMessage.setCreatedAt(LocalDateTime.now());
                
                // 保存到数据库
                messageMapper.insert(aiMessage);
                conversationService.syncAfterMessage(aiMessage);
                
                // 通过 WebSocket 推送给用户
                pushMessageViaWebSocket(aiMessage);
                
                System.out.println("AI 回复已发送: 用户ID=" + senderId + ", 内容=" + aiReply);
                
            } catch (Exception e) {
                System.err.println("处理 AI 回复失败: " + e.getMessage());
                e.printStackTrace();
            }
        }).start();
    }

    /**
     * 通过 WebSocket 推送消息
     * 
     * ===========================================
     * 【老师讲解】业务逻辑
     * ===========================================
     * 1. 构建消息推送对象
     * 2. 私聊：推送给接收者
     * 3. 群聊：推送给所有群成员（排除发送者）
     * 
     * @param message 消息实体
     */
    private void pushMessageViaWebSocket(MessageEntity message) {
        try {
            // 获取发送者信息
            UserEntity sender = userMapper.selectById(message.getSenderId());
            String senderNickname = sender != null ? sender.getNickname() : "未知";
            
            // 如果是群聊消息，优先使用群昵称
            if (message.getReceiverType() == 1) {
                LambdaQueryWrapper<GroupMemberEntity> memberQuery = new LambdaQueryWrapper<>();
                memberQuery.eq(GroupMemberEntity::getGroupId, message.getReceiverId())
                          .eq(GroupMemberEntity::getUserId, message.getSenderId());
                GroupMemberEntity member = groupMemberMapper.selectOne(memberQuery);
                if (member != null && member.getGroupNickname() != null && !member.getGroupNickname().isEmpty()) {
                    senderNickname = member.getGroupNickname();
                }
            }
            
            // 获取发送者头像
            String senderAvatar = sender != null ? sender.getAvatar() : null;
            
            // 构建推送消息内容
            Map<String, Object> pushData = new HashMap<>();
            pushData.put("type", "CHAT");
            pushData.put("messageId", message.getId());
            pushData.put("senderId", message.getSenderId());
            pushData.put("senderNickname", senderNickname);
            pushData.put("senderAvatar", senderAvatar);
            pushData.put("receiverId", message.getReceiverId());
            pushData.put("receiverType", message.getReceiverType());
            pushData.put("content", message.getContent());
            pushData.put("msgType", message.getType());
            pushData.put("timestamp", message.getCreatedAt().toString());
            
            String jsonMessage = objectMapper.writeValueAsString(pushData);
            
            if (message.getReceiverType() == 0) {
                // 私聊：推送给接收者
                webSocketService.sendMessage(message.getReceiverId(), jsonMessage);
            } else {
                // 群聊：推送给所有群成员
                LambdaQueryWrapper<GroupMemberEntity> queryWrapper = new LambdaQueryWrapper<>();
                queryWrapper.eq(GroupMemberEntity::getGroupId, message.getReceiverId());
                List<GroupMemberEntity> members = groupMemberMapper.selectList(queryWrapper);
                
                for (GroupMemberEntity member : members) {
                    // 排除发送者
                    if (!member.getUserId().equals(message.getSenderId())) {
                        webSocketService.sendMessage(member.getUserId(), jsonMessage);
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("推送消息失败: " + e.getMessage());
        }
    }

    /**
     * 查询聊天记录。
     *
     * 安全重点：
     * - 不能只相信前端传入的 targetId。
     * - 私聊必须验证好友关系。
     * - 群聊必须验证当前用户是群成员。
     * - 私聊查询必须限定 receiver_type = 0，避免和群聊 receiver_id 撞号时查出错误数据。
     */
    @Override
    public List<MessageEntity> getHistoryMessages(Long userId, Long targetId, Integer targetType, Integer page, Integer size) {
        validateConversationParams(userId, targetId, targetType);

        int safePage = page == null || page < 0 ? 0 : page;
        int safeSize = size == null || size <= 0 ? 20 : Math.min(size, 100);
        int offset = safePage * safeSize;

        LambdaQueryWrapper<MessageEntity> queryWrapper = new LambdaQueryWrapper<>();

        if (targetType == 0) {
            ensurePrivateChatAllowed(userId, targetId);
            queryWrapper.eq(MessageEntity::getReceiverType, 0)
                    .and(wrapper -> wrapper
                            .and(left -> left.eq(MessageEntity::getSenderId, userId)
                                    .eq(MessageEntity::getReceiverId, targetId))
                            .or(right -> right.eq(MessageEntity::getSenderId, targetId)
                                    .eq(MessageEntity::getReceiverId, userId)));
        } else {
            ensureGroupChatAllowed(userId, targetId);
            queryWrapper.eq(MessageEntity::getReceiverId, targetId)
                    .eq(MessageEntity::getReceiverType, 1);
        }

        queryWrapper.orderByAsc(MessageEntity::getCreatedAt)
                .last("LIMIT " + offset + ", " + safeSize);

        return messageMapper.selectList(queryWrapper);
    }

    /**
     * 标记消息已读。
     *
     * 私聊场景只更新“对方发给当前用户”的消息。
     * 群聊当前表结构没有按用户维度的已读明细表，所以这里只保留原有群聊更新方式，并加上群成员权限校验。
     */
    @Override
    public void markAsRead(Long userId, Long targetId, Integer targetType) {
        validateConversationParams(userId, targetId, targetType);

        LambdaQueryWrapper<MessageEntity> updateWrapper = new LambdaQueryWrapper<>();
        updateWrapper.eq(MessageEntity::getIsRead, 0);

        if (targetType == 0) {
            ensurePrivateChatAllowed(userId, targetId);
            updateWrapper.eq(MessageEntity::getReceiverType, 0)
                    .eq(MessageEntity::getSenderId, targetId)
                    .eq(MessageEntity::getReceiverId, userId);
        } else {
            ensureGroupChatAllowed(userId, targetId);
            updateWrapper.eq(MessageEntity::getReceiverId, targetId)
                    .eq(MessageEntity::getReceiverType, 1);
        }

        MessageEntity updateMessage = new MessageEntity();
        updateMessage.setIsRead(1);
        messageMapper.update(updateMessage, updateWrapper);

        conversationService.clearUnreadCount(userId, targetId, targetType);
    }

    @Override
    public void deleteMessage(Long messageId, Long userId) {
        if (messageId == null) {
            throw new RuntimeException("消息ID不能为空");
        }
        
        MessageEntity message = messageMapper.selectById(messageId);
        if (message == null) {
            throw new RuntimeException("消息不存在");
        }
        
        if (!message.getSenderId().equals(userId) && !message.getReceiverId().equals(userId)) {
            throw new RuntimeException("无权删除此消息");
        }
        
        messageMapper.deleteById(messageId);
    }

    @Override
    public Integer getUnreadCount(Long userId) {
        if (userId == null) {
            throw new RuntimeException("用户ID不能为空");
        }
        
        LambdaQueryWrapper<MessageEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(MessageEntity::getReceiverId, userId)
                .eq(MessageEntity::getReceiverType, 0)
                .eq(MessageEntity::getIsRead, 0);
        
        return messageMapper.selectCount(queryWrapper).intValue();
    }

    /**
     * 校验发送消息的基础参数。
     */
    private void validateBasicMessageParams(Long senderId, Long receiverId, Integer receiverType, Integer type, String content) {
        if (senderId == null || receiverId == null) {
            throw new RuntimeException("发送者或接收者不能为空");
        }
        if (userMapper.selectById(senderId) == null) {
            throw new RuntimeException("发送者不存在");
        }
        if (receiverType == null || (receiverType != 0 && receiverType != 1)) {
            throw new RuntimeException("接收者类型无效");
        }
        if (type == null || type < 0 || type > 2) {
            throw new RuntimeException("消息类型无效");
        }
        if (type == 0 && (content == null || content.trim().isEmpty())) {
            throw new RuntimeException("文本消息内容不能为空");
        }
    }

    /**
     * 校验查询聊天记录和标记已读的基础参数。
     */
    private void validateConversationParams(Long userId, Long targetId, Integer targetType) {
        if (userId == null || targetId == null) {
            throw new RuntimeException("用户或会话目标不能为空");
        }
        if (targetType == null || (targetType != 0 && targetType != 1)) {
            throw new RuntimeException("目标类型无效");
        }
    }

    /**
     * 校验当前用户是否可以访问某个私聊会话。
     * 
     * ===========================================
     * 【老师讲解】修改说明
     * ===========================================
     * 允许用户发送消息给 AI 用户（不需要好友关系）
     * AI 用户是系统内置的特殊用户，所有用户都可以与其聊天
     */
    private void ensurePrivateChatAllowed(Long userId, Long targetId) {
        if (userId.equals(targetId)) {
            throw new RuntimeException("不能给自己发送私聊消息");
        }
        if (userMapper.selectById(targetId) == null) {
            throw new RuntimeException("会话目标不存在");
        }

        // AI 用户不需要好友关系即可发送消息
        if (aiChatService.isAiUser(targetId)) {
            return;
        }

        LambdaQueryWrapper<FriendEntity> friendQuery = new LambdaQueryWrapper<>();
        friendQuery.eq(FriendEntity::getUserId, userId)
                .eq(FriendEntity::getFriendId, targetId);
        if (friendMapper.selectCount(friendQuery) <= 0) {
            throw new RuntimeException("不是好友，无法操作该会话");
        }
    }

    /**
     * 校验当前用户是否可以访问某个群聊会话。
     */
    private void ensureGroupChatAllowed(Long userId, Long groupId) {
        ChatGroupEntity chatGroup = chatGroupMapper.selectById(groupId);
        if (chatGroup == null) {
            throw new RuntimeException("群组不存在");
        }

        LambdaQueryWrapper<GroupMemberEntity> memberQuery = new LambdaQueryWrapper<>();
        memberQuery.eq(GroupMemberEntity::getGroupId, groupId)
                .eq(GroupMemberEntity::getUserId, userId);
        if (groupMemberMapper.selectCount(memberQuery) <= 0) {
            throw new RuntimeException("你不是该群成员，无法操作该会话");
        }
    }
}
