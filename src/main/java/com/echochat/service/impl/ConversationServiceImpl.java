package com.echochat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.echochat.entity.ChatGroupEntity;
import com.echochat.entity.ConversationEntity;
import com.echochat.entity.FriendEntity;
import com.echochat.entity.GroupMemberEntity;
import com.echochat.entity.MessageEntity;
import com.echochat.entity.UserEntity;
import com.echochat.mapper.ChatGroupMapper;
import com.echochat.mapper.ConversationMapper;
import com.echochat.mapper.FriendMapper;
import com.echochat.mapper.GroupMemberMapper;
import com.echochat.mapper.UserMapper;
import com.echochat.service.ConversationService;
import com.echochat.vo.ConversationVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 会话服务实现类。
 *
 * conversation 表是“最近会话”的缓存表。
 * 每次发送消息后同步它，前端就可以快速拿到：
 * - 会话对象是谁
 * - 最后一条消息是什么
 * - 未读数是多少
 * - 最近更新时间
 */
@Service
public class ConversationServiceImpl implements ConversationService {

    private final ConversationMapper conversationMapper;
    private final UserMapper userMapper;
    private final FriendMapper friendMapper;
    private final ChatGroupMapper chatGroupMapper;
    private final GroupMemberMapper groupMemberMapper;

    public ConversationServiceImpl(ConversationMapper conversationMapper,
                                   UserMapper userMapper,
                                   FriendMapper friendMapper,
                                   ChatGroupMapper chatGroupMapper,
                                   GroupMemberMapper groupMemberMapper) {
        this.conversationMapper = conversationMapper;
        this.userMapper = userMapper;
        this.friendMapper = friendMapper;
        this.chatGroupMapper = chatGroupMapper;
        this.groupMemberMapper = groupMemberMapper;
    }

    /**
     * 查询当前用户最近会话。
     * 
     * ===========================================
     * 【老师讲解】会话列表查询逻辑
     * ===========================================
     * 1. 先查询所有好友关系
     * 2. 为每个好友确保存在会话记录（如果不存在则创建）
     * 3. 查询所有群组会话记录
     * 4. 合并所有会话并按更新时间排序
     * 
     * 这样可以确保：
     * - 所有好友都会显示在消息列表中
     * - 群聊也会显示
     * - 会话记录是最新的
     */
    @Override
    public List<ConversationVO> getConversationList(Long userId) {
        if (userId == null) {
            throw new RuntimeException("用户ID不能为空");
        }

        syncFriendConversations(userId);

        LambdaQueryWrapper<ConversationEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ConversationEntity::getUserId, userId)
                .orderByDesc(ConversationEntity::getUpdatedAt);

        List<ConversationEntity> conversations = conversationMapper.selectList(queryWrapper);
        List<ConversationVO> result = new ArrayList<>();

        for (ConversationEntity conversation : conversations) {
            ConversationVO vo = toConversationVO(conversation);
            if (vo != null) {
                result.add(vo);
            }
        }

        return result;
    }

    /**
     * 为所有好友同步会话记录。
     * 
     * 遍历用户的所有好友，确保每个好友都有对应的会话记录。
     * 如果会话记录不存在，则创建一个空的会话记录。
     */
    private void syncFriendConversations(Long userId) {
        LambdaQueryWrapper<FriendEntity> friendQuery = new LambdaQueryWrapper<>();
        friendQuery.eq(FriendEntity::getUserId, userId);
        List<FriendEntity> friends = friendMapper.selectList(friendQuery);

        for (FriendEntity friend : friends) {
            try {
                createConversation(userId, friend.getFriendId(), 0);
            } catch (Exception e) {
                System.err.println("同步好友会话失败: 用户ID=" + userId + ", 好友ID=" + friend.getFriendId() + ", 错误=" + e.getMessage());
            }
        }
    }

    /**
     * 创建或获取已有会话。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ConversationEntity createConversation(Long userId, Long targetId, Integer targetType) {
        validateTarget(userId, targetId, targetType);

        ConversationEntity existing = findConversation(userId, targetId, targetType);
        if (existing != null) {
            return existing;
        }

        ConversationEntity conversation = new ConversationEntity();
        conversation.setUserId(userId);
        conversation.setTargetId(targetId);
        conversation.setTargetType(targetType);
        conversation.setLastMsgId(null);
        conversation.setLastMsgContent("");
        conversation.setUnreadCount(0);
        conversation.setUpdatedAt(LocalDateTime.now());
        conversationMapper.insert(conversation);
        return conversation;
    }

    /**
     * 更新会话最后消息。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ConversationEntity updateConversation(Long userId, Long targetId, Integer targetType, Long lastMsgId, String lastMsgContent) {
        validateTarget(userId, targetId, targetType);
        return upsertConversation(userId, targetId, targetType, lastMsgId, lastMsgContent, false);
    }

    /**
     * 发送消息后同步最近会话。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void syncAfterMessage(MessageEntity message) {
        if (message == null || message.getSenderId() == null || message.getReceiverId() == null) {
            return;
        }

        Long senderId = message.getSenderId();
        Long receiverId = message.getReceiverId();
        Integer receiverType = message.getReceiverType();
        String preview = buildPreview(message.getContent());

        if (Integer.valueOf(0).equals(receiverType)) {
            upsertConversation(senderId, receiverId, 0, message.getId(), preview, false);
            upsertConversation(receiverId, senderId, 0, message.getId(), preview, true);
            return;
        }

        if (Integer.valueOf(1).equals(receiverType)) {
            LambdaQueryWrapper<GroupMemberEntity> memberQuery = new LambdaQueryWrapper<>();
            memberQuery.eq(GroupMemberEntity::getGroupId, receiverId);
            List<GroupMemberEntity> members = groupMemberMapper.selectList(memberQuery);
            for (GroupMemberEntity member : members) {
                boolean incrementUnread = !member.getUserId().equals(senderId);
                upsertConversation(member.getUserId(), receiverId, 1, message.getId(), preview, incrementUnread);
            }
        }
    }

    /**
     * 删除当前用户的某个会话。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteConversation(Long userId, Long targetId, Integer targetType) {
        validateTargetType(targetType);
        LambdaQueryWrapper<ConversationEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ConversationEntity::getUserId, userId)
                .eq(ConversationEntity::getTargetId, targetId)
                .eq(ConversationEntity::getTargetType, targetType);
        conversationMapper.delete(queryWrapper);
    }

    /**
     * 清零当前用户某个会话的未读数量。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void clearUnreadCount(Long userId, Long targetId, Integer targetType) {
        validateTargetType(targetType);
        ConversationEntity conversation = findConversation(userId, targetId, targetType);
        if (conversation == null) {
            return;
        }

        conversation.setUnreadCount(0);
        conversation.setUpdatedAt(LocalDateTime.now());
        conversationMapper.updateById(conversation);
    }

    /**
     * 插入或更新单个用户视角下的会话。
     */
    private ConversationEntity upsertConversation(Long userId,
                                                  Long targetId,
                                                  Integer targetType,
                                                  Long lastMsgId,
                                                  String lastMsgContent,
                                                  boolean incrementUnread) {
        ConversationEntity conversation = findConversation(userId, targetId, targetType);
        LocalDateTime now = LocalDateTime.now();

        if (conversation == null) {
            conversation = new ConversationEntity();
            conversation.setUserId(userId);
            conversation.setTargetId(targetId);
            conversation.setTargetType(targetType);
            conversation.setUnreadCount(incrementUnread ? 1 : 0);
            conversation.setUpdatedAt(now);
            conversation.setLastMsgId(lastMsgId);
            conversation.setLastMsgContent(buildPreview(lastMsgContent));
            conversationMapper.insert(conversation);
            return conversation;
        }

        conversation.setLastMsgId(lastMsgId);
        conversation.setLastMsgContent(buildPreview(lastMsgContent));
        conversation.setUpdatedAt(now);
        if (incrementUnread) {
            conversation.setUnreadCount((conversation.getUnreadCount() == null ? 0 : conversation.getUnreadCount()) + 1);
        }
        conversationMapper.updateById(conversation);
        return conversation;
    }

    /**
     * 查询指定会话。
     */
    private ConversationEntity findConversation(Long userId, Long targetId, Integer targetType) {
        LambdaQueryWrapper<ConversationEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ConversationEntity::getUserId, userId)
                .eq(ConversationEntity::getTargetId, targetId)
                .eq(ConversationEntity::getTargetType, targetType)
                .last("LIMIT 1");
        List<ConversationEntity> list = conversationMapper.selectList(queryWrapper);
        return list.isEmpty() ? null : list.get(0);
    }

    /**
     * Entity 转 VO，并补齐会话对象展示信息。
     */
    private ConversationVO toConversationVO(ConversationEntity conversation) {
        ConversationVO vo = new ConversationVO();
        vo.setConversationId(conversation.getId());
        vo.setTargetId(conversation.getTargetId());
        vo.setTargetType(conversation.getTargetType());
        vo.setLastMsgContent(conversation.getLastMsgContent());
        vo.setUnreadCount(conversation.getUnreadCount() == null ? 0 : conversation.getUnreadCount());
        vo.setUpdatedAt(conversation.getUpdatedAt());

        if (Integer.valueOf(0).equals(conversation.getTargetType())) {
            UserEntity user = userMapper.selectById(conversation.getTargetId());
            if (user == null) {
                return null;
            }
            vo.setTargetName(user.getNickname());
            vo.setTargetAvatar(user.getAvatar());
            vo.setTargetBio(user.getBio());
            return vo;
        }

        ChatGroupEntity group = chatGroupMapper.selectById(conversation.getTargetId());
        if (group == null) {
            return null;
        }
        vo.setTargetName(group.getName());
        vo.setTargetAvatar(group.getAvatar());
        return vo;
    }

    /**
     * 校验会话目标是否合法。
     */
    private void validateTarget(Long userId, Long targetId, Integer targetType) {
        if (userId == null || targetId == null) {
            throw new RuntimeException("用户或会话目标不能为空");
        }
        validateTargetType(targetType);

        if (targetType == 0) {
            if (userId.equals(targetId)) {
                throw new RuntimeException("不能和自己创建私聊会话");
            }
            if (userMapper.selectById(targetId) == null) {
                throw new RuntimeException("会话目标不存在");
            }
            LambdaQueryWrapper<FriendEntity> friendQuery = new LambdaQueryWrapper<>();
            friendQuery.eq(FriendEntity::getUserId, userId)
                    .eq(FriendEntity::getFriendId, targetId);
            if (friendMapper.selectCount(friendQuery) <= 0) {
                throw new RuntimeException("不是好友，无法创建会话");
            }
            return;
        }

        if (chatGroupMapper.selectById(targetId) == null) {
            throw new RuntimeException("群组不存在");
        }
        LambdaQueryWrapper<GroupMemberEntity> memberQuery = new LambdaQueryWrapper<>();
        memberQuery.eq(GroupMemberEntity::getGroupId, targetId)
                .eq(GroupMemberEntity::getUserId, userId);
        if (groupMemberMapper.selectCount(memberQuery) <= 0) {
            throw new RuntimeException("你不是该群成员，无法创建会话");
        }
    }

    private void validateTargetType(Integer targetType) {
        if (targetType == null || (targetType != 0 && targetType != 1)) {
            throw new RuntimeException("会话目标类型无效");
        }
    }

    /**
     * 构建会话列表中的消息预览。
     */
    private String buildPreview(String content) {
        String preview = content == null ? "" : content.trim();
        if (preview.length() > 200) {
            return preview.substring(0, 200);
        }
        return preview;
    }
}
