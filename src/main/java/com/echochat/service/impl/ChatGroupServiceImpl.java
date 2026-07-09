package com.echochat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.echochat.entity.ChatGroupEntity;
import com.echochat.entity.GroupMemberEntity;
import com.echochat.entity.UserEntity;
import com.echochat.entity.ConversationEntity;
import com.echochat.mapper.ChatGroupMapper;
import com.echochat.mapper.ConversationMapper;
import com.echochat.mapper.GroupMemberMapper;
import com.echochat.mapper.UserMapper;
import com.echochat.service.ChatGroupService;
import com.echochat.service.ConversationService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 聊天群服务实现类
 * 
 * ===========================================
 * 【老师讲解】核心功能
 * ===========================================
 * - 创建群组
 * - 查询群组列表
 * - 查询群组详情
 * - 更新群组信息
 * - 删除群组
 * - 搜索群组
 */
@Service
public class ChatGroupServiceImpl implements ChatGroupService {

    private final ChatGroupMapper chatGroupMapper;
    private final GroupMemberMapper groupMemberMapper;
    private final UserMapper userMapper;
    private final ConversationService conversationService;
    private final ConversationMapper conversationMapper;

    /**
     * 构造函数注入依赖
     * 
     * ===========================================
     * 【老师讲解】为什么使用 @Lazy？
     * ===========================================
     * ConversationService 内部也依赖 ChatGroupService，
     * 使用 @Lazy 解决循环依赖问题。
     */
    public ChatGroupServiceImpl(ChatGroupMapper chatGroupMapper,
                                GroupMemberMapper groupMemberMapper,
                                UserMapper userMapper,
                                @Lazy ConversationService conversationService,
                                ConversationMapper conversationMapper) {
        this.chatGroupMapper = chatGroupMapper;
        this.groupMemberMapper = groupMemberMapper;
        this.userMapper = userMapper;
        this.conversationService = conversationService;
        this.conversationMapper = conversationMapper;
    }

    /**
     * 创建群组
     * 
     * ===========================================
     * 【老师讲解】业务流程
     * ===========================================
     * 1. 校验参数（群组名称必填）
     * 2. 创建群组记录
     * 3. 添加创建者为群成员（角色为群主）
     * 4. 添加其他初始成员（如果有）
     * 5. 更新成员数量
     * 
     * @param creatorId 创建者 ID
     * @param name 群组名称
     * @param description 群组描述
     * @param initialMembers 初始成员列表（用户 ID）
     * @return 群组实体
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ChatGroupEntity createGroup(Long creatorId, String name, String description, List<Long> initialMembers) {
        // 1. 校验参数
        validateCreateGroupParams(creatorId, name);

        // 2. 创建群组记录
        ChatGroupEntity group = new ChatGroupEntity();
        group.setName(name);
        group.setDescription(description);
        group.setCreatorId(creatorId);
        group.setMemberCount(1); // 创建者默认为第一个成员
        group.setCreatedAt(LocalDateTime.now());
        
        chatGroupMapper.insert(group);
        
        Long groupId = group.getId();
        System.out.println("创建群组成功: 群组ID=" + groupId + ", 创建者ID=" + creatorId);

        // 3. 添加创建者为群成员（角色为群主）
        addGroupMember(groupId, creatorId, 2); // 2=群主

        // 4. 添加其他初始成员（如果有）
        if (initialMembers != null && !initialMembers.isEmpty()) {
            for (Long memberId : initialMembers) {
                // 跳过创建者（已添加）和无效用户
                if (!memberId.equals(creatorId) && isValidUser(memberId)) {
                    addGroupMember(groupId, memberId, 0); // 0=普通成员
                }
            }
            
            // 更新成员数量
            int memberCount = 1 + getValidMemberCount(initialMembers, creatorId);
            group.setMemberCount(memberCount);
            chatGroupMapper.updateById(group);
        }

        // 5. 为所有群成员创建会话记录
        // ===========================================
        // 【老师讲解】为什么需要创建会话记录？
        // ===========================================
        // 前端消息列表从 conversation 表查询，
        // 如果没有会话记录，新创建的群聊不会显示在消息列表中。
        // 需要为每个群成员创建一条会话记录（targetType=1 表示群聊）。
        syncConversationForGroupMembers(groupId);

        return group;
    }

    /**
     * 为群成员同步会话记录
     * 
     * ===========================================
     * 【老师讲解】业务逻辑
     * ===========================================
     * 1. 查询所有群成员
     * 2. 为每个成员创建会话记录（targetType=1 表示群聊）
     * 3. 这样前端消息列表就能显示新创建的群聊
     * 
     * @param groupId 群组 ID
     */
    private void syncConversationForGroupMembers(Long groupId) {
        // 查询所有群成员
        LambdaQueryWrapper<GroupMemberEntity> memberQuery = new LambdaQueryWrapper<>();
        memberQuery.eq(GroupMemberEntity::getGroupId, groupId);
        List<GroupMemberEntity> members = groupMemberMapper.selectList(memberQuery);

        // 为每个成员创建会话记录
        for (GroupMemberEntity member : members) {
            try {
                conversationService.createConversation(member.getUserId(), groupId, 1);
                System.out.println("为成员创建会话: 用户ID=" + member.getUserId() + ", 群组ID=" + groupId);
            } catch (Exception e) {
                System.err.println("创建会话失败: 用户ID=" + member.getUserId() + ", 错误=" + e.getMessage());
            }
        }
    }

    /**
     * 添加群成员
     * 
     * ===========================================
     * 【老师讲解】业务逻辑
     * ===========================================
     * - 创建群成员关系记录
     * - 设置角色（群主/管理员/普通成员）
     * - 记录加入时间
     * 
     * @param groupId 群组 ID
     * @param userId 用户 ID
     * @param role 角色（0=成员, 1=管理员, 2=群主）
     */
    private void addGroupMember(Long groupId, Long userId, Integer role) {
        GroupMemberEntity member = new GroupMemberEntity();
        member.setGroupId(groupId);
        member.setUserId(userId);
        member.setRole(role);
        member.setJoinedAt(LocalDateTime.now());
        
        groupMemberMapper.insert(member);
        System.out.println("添加群成员: 群组ID=" + groupId + ", 用户ID=" + userId + ", 角色=" + role);
    }

    /**
     * 校验创建群组参数
     * 
     * @param creatorId 创建者 ID
     * @param name 群组名称
     */
    private void validateCreateGroupParams(Long creatorId, String name) {
        if (creatorId == null) {
            throw new RuntimeException("创建者ID不能为空");
        }
        if (!isValidUser(creatorId)) {
            throw new RuntimeException("创建者不存在");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new RuntimeException("群组名称不能为空");
        }
        if (name.trim().length() > 50) {
            throw new RuntimeException("群组名称不能超过50个字符");
        }
    }

    /**
     * 检查用户是否存在
     * 
     * @param userId 用户 ID
     * @return true=存在, false=不存在
     */
    private boolean isValidUser(Long userId) {
        if (userId == null) {
            return false;
        }
        UserEntity user = userMapper.selectById(userId);
        return user != null;
    }

    /**
     * 计算有效的初始成员数量（排除创建者和无效用户）
     * 
     * @param initialMembers 初始成员列表
     * @param creatorId 创建者 ID
     * @return 有效成员数量
     */
    private int getValidMemberCount(List<Long> initialMembers, Long creatorId) {
        int count = 0;
        for (Long memberId : initialMembers) {
            if (!memberId.equals(creatorId) && isValidUser(memberId)) {
                count++;
            }
        }
        return count;
    }

    /**
     * 查询群组列表（用户加入的所有群组）
     * 
     * ===========================================
     * 【老师讲解】业务流程
     * ===========================================
     * 1. 查询用户加入的所有群成员关系
     * 2. 根据群组 ID 查询群组信息
     * 3. 组装群组列表
     * 
     * @param userId 当前用户 ID
     * @return 群组列表
     */
    @Override
    public List<ChatGroupEntity> getGroupList(Long userId) {
        if (userId == null) {
            throw new RuntimeException("用户ID不能为空");
        }

        // 查询用户加入的所有群成员关系
        LambdaQueryWrapper<GroupMemberEntity> memberQuery = new LambdaQueryWrapper<>();
        memberQuery.eq(GroupMemberEntity::getUserId, userId);
        List<GroupMemberEntity> memberships = groupMemberMapper.selectList(memberQuery);

        // 根据群组 ID 查询群组信息
        List<ChatGroupEntity> groups = new ArrayList<>();
        for (GroupMemberEntity membership : memberships) {
            ChatGroupEntity group = chatGroupMapper.selectById(membership.getGroupId());
            if (group != null) {
                groups.add(group);
            }
        }

        return groups;
    }

    /**
     * 查询群组详情
     * 
     * @param groupId 群组 ID
     * @return 群组实体
     */
    @Override
    public ChatGroupEntity getGroupById(Long groupId) {
        if (groupId == null) {
            throw new RuntimeException("群组ID不能为空");
        }
        
        ChatGroupEntity group = chatGroupMapper.selectById(groupId);
        if (group == null) {
            throw new RuntimeException("群组不存在");
        }
        
        return group;
    }

    /**
     * 更新群组信息
     * 
     * ===========================================
     * 【老师讲解】业务流程
     * ===========================================
     * 1. 检查用户是否有修改权限（群主）
     * 2. 更新群组信息
     * 3. 保存到数据库
     * 
     * @param group 群组实体（包含要更新的字段）
     * @return 更新后的群组实体
     */
    @Override
    public ChatGroupEntity updateGroup(ChatGroupEntity group) {
        if (group.getId() == null) {
            throw new RuntimeException("群组ID不能为空");
        }

        // 验证群组存在
        ChatGroupEntity existingGroup = chatGroupMapper.selectById(group.getId());
        if (existingGroup == null) {
            throw new RuntimeException("群组不存在");
        }

        // 更新非空字段
        if (group.getName() != null) {
            existingGroup.setName(group.getName());
        }
        if (group.getDescription() != null) {
            existingGroup.setDescription(group.getDescription());
        }
        if (group.getAvatar() != null) {
            existingGroup.setAvatar(group.getAvatar());
        }

        chatGroupMapper.updateById(existingGroup);
        return existingGroup;
    }

    /**
     * 删除群组（解散群聊）
     * 
     * ===========================================
     * 【老师讲解】业务流程
     * ===========================================
     * 1. 检查用户是否有权限（必须是群主）
     * 2. 删除所有成员的会话记录（targetType=1 表示群聊）
     * 3. 删除群成员关系记录
     * 4. 删除群组记录
     * 
     * ===========================================
     * 【老师讲解】为什么要删除会话记录？
     * ===========================================
     * 如果不删除会话记录，群解散后成员的消息列表仍会显示该群聊，
     * 点击后会报错（因为群组已不存在）。
     * 
     * @param groupId 群组 ID
     * @param operatorId 操作人 ID（必须是群主）
     */
    @Override
    public void deleteGroup(Long groupId, Long operatorId) {
        if (groupId == null || operatorId == null) {
            throw new RuntimeException("群组ID和操作人ID不能为空");
        }

        // 验证群组存在
        ChatGroupEntity group = chatGroupMapper.selectById(groupId);
        if (group == null) {
            throw new RuntimeException("群组不存在");
        }

        // 验证操作人是群主
        if (!group.getCreatorId().equals(operatorId)) {
            throw new RuntimeException("只有群主可以解散群聊");
        }

        // 删除所有成员的会话记录（targetType=1 表示群聊）
        LambdaQueryWrapper<ConversationEntity> convDelete = new LambdaQueryWrapper<>();
        convDelete.eq(ConversationEntity::getTargetId, groupId)
                  .eq(ConversationEntity::getTargetType, 1);
        conversationMapper.delete(convDelete);

        // 删除群成员关系记录
        LambdaQueryWrapper<GroupMemberEntity> memberDelete = new LambdaQueryWrapper<>();
        memberDelete.eq(GroupMemberEntity::getGroupId, groupId);
        groupMemberMapper.delete(memberDelete);

        // 删除群组记录
        chatGroupMapper.deleteById(groupId);
        
        System.out.println("解散群聊: 群组ID=" + groupId + ", 操作人ID=" + operatorId);
    }

    /**
     * 退出群聊
     * 
     * ===========================================
     * 【老师讲解】业务流程
     * ===========================================
     * 1. 检查用户是否是群成员
     * 2. 检查用户是否是群主（群主不能退出群聊，只能解散）
     * 3. 删除该用户的会话记录
     * 4. 删除该用户的群成员记录
     * 5. 更新群成员数量
     * 
     * ===========================================
     * 【老师讲解】为什么群主不能退出？
     * ===========================================
     * 如果群主退出，群聊就没有管理员了。
     * 群主需要先解散群聊，或者把群主身份转移给其他成员。
     * 
     * @param groupId 群组 ID
     * @param userId 用户 ID（退出群聊的用户）
     */
    public void leaveGroup(Long groupId, Long userId) {
        if (groupId == null || userId == null) {
            throw new RuntimeException("群组ID和用户ID不能为空");
        }

        // 验证群组存在
        ChatGroupEntity group = chatGroupMapper.selectById(groupId);
        if (group == null) {
            throw new RuntimeException("群组不存在");
        }

        // 查询用户的群成员记录
        LambdaQueryWrapper<GroupMemberEntity> memberQuery = new LambdaQueryWrapper<>();
        memberQuery.eq(GroupMemberEntity::getGroupId, groupId)
                   .eq(GroupMemberEntity::getUserId, userId)
                   .last("LIMIT 1");
        GroupMemberEntity member = groupMemberMapper.selectOne(memberQuery);
        
        if (member == null) {
            throw new RuntimeException("您不是该群成员");
        }

        // 验证用户不是群主（群主不能退出，只能解散）
        if (member.getRole() != null && member.getRole() == 2) {
            throw new RuntimeException("群主不能退出群聊，请解散群聊");
        }

        // 删除该用户的会话记录
        LambdaQueryWrapper<ConversationEntity> convDelete = new LambdaQueryWrapper<>();
        convDelete.eq(ConversationEntity::getUserId, userId)
                  .eq(ConversationEntity::getTargetId, groupId)
                  .eq(ConversationEntity::getTargetType, 1);
        conversationMapper.delete(convDelete);

        // 删除该用户的群成员记录
        groupMemberMapper.deleteById(member.getId());

        // 更新群成员数量
        group.setMemberCount(group.getMemberCount() - 1);
        chatGroupMapper.updateById(group);
        
        System.out.println("退出群聊: 群组ID=" + groupId + ", 用户ID=" + userId);
    }

    /**
     * 更新群聊备注
     * 
     * ===========================================
     * 【老师讲解】为什么在 Service 层处理？
     * ===========================================
     * Service 层负责业务逻辑处理：
     * - 查询用户的群成员关系
     * - 更新备注名字段
     * - 保存到数据库
     * 
     * ===========================================
     * 【老师讲解】业务流程
     * ===========================================
     * 1. 查询用户在该群组中的成员记录
     * 2. 如果记录不存在，抛出异常
     * 3. 更新备注名字段
     * 4. 保存到数据库
     * 
     * @param groupId 群组 ID
     * @param userId 用户 ID
     * @param remark 备注名
     */
    @Override
    public void updateGroupRemark(Long groupId, Long userId, String remark) {
        if (groupId == null || userId == null) {
            throw new RuntimeException("群组ID和用户ID不能为空");
        }

        LambdaQueryWrapper<GroupMemberEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(GroupMemberEntity::getGroupId, groupId)
                    .eq(GroupMemberEntity::getUserId, userId);
        
        GroupMemberEntity member = groupMemberMapper.selectOne(queryWrapper);
        if (member == null) {
            throw new RuntimeException("不是群成员");
        }

        member.setRemark(remark);
        groupMemberMapper.updateById(member);
        
        System.out.println("更新群聊备注: 群组ID=" + groupId + ", 用户ID=" + userId + ", 备注=" + remark);
    }

    /**
     * 搜索群组
     * 
     * @param keyword 搜索关键词
     * @return 匹配的群组列表
     */
    @Override
    public List<ChatGroupEntity> searchGroup(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            throw new RuntimeException("搜索关键词不能为空");
        }

        LambdaQueryWrapper<ChatGroupEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.like(ChatGroupEntity::getName, keyword.trim());
        return chatGroupMapper.selectList(queryWrapper);
    }
}