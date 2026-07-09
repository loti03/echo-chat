package com.echochat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.echochat.entity.ConversationEntity;
import com.echochat.entity.FriendEntity;
import com.echochat.entity.UserEntity;
import com.echochat.mapper.ConversationMapper;
import com.echochat.mapper.FriendMapper;
import com.echochat.mapper.UserMapper;
import com.echochat.service.ConversationService;
import com.echochat.service.FriendService;
import com.echochat.vo.FriendVO;
import com.echochat.vo.UserVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 好友服务实现类
 * 
 * ===========================================
 * 【老师讲解】为什么使用 @Service 注解？
 * ===========================================
 * @Service 注解告诉 Spring 这是一个服务类，需要被 Spring 管理。
 * 
 * ===========================================
 * 【老师讲解】为什么使用构造器注入？
 * ===========================================
 * 构造器注入是推荐的依赖注入方式：
 * 1. 强制依赖：类创建时必须传入依赖
 * 2. 不可变：依赖是 final 的，线程安全
 * 3. 易于测试：可以手动传入 Mock 对象
 * 4. 代码清晰：一眼就能看到类的所有依赖
 */
@Service
public class FriendServiceImpl implements FriendService {

    /**
     * 好友数据访问层（Mapper）
     * 
     * ===========================================
     * 【老师讲解】为什么是 final？
     * ===========================================
     * - final 表示不可变，线程安全
     * - 依赖注入后不会改变，符合单一职责原则
     */
    private final FriendMapper friendMapper;

    /**
     * 用户数据访问层（Mapper）
     * 
     * ===========================================
     * 【老师讲解】为什么需要 UserMapper？
     * ===========================================
     * 搜索好友功能需要查询用户表（user）：
     * - 根据关键词搜索昵称、账号、Echo ID
     * - FriendMapper 只能查询好友关系表（friend）
     * - 需要 UserMapper 来查询用户信息表（user）
     */
    private final UserMapper userMapper;

    /**
     * 会话数据访问层（Mapper）
     * 
     * ===========================================
     * 【老师讲解】为什么需要 ConversationMapper？
     * ===========================================
     * 删除好友时需要同时删除会话记录：
     * - 删除好友后，会话列表中不应该再显示该好友
     * - 需要删除 userId → friendId 的会话记录
     * - 需要删除 friendId → userId 的会话记录
     */
    private final ConversationMapper conversationMapper;

    private final ConversationService conversationService;

    /**
     * 构造器注入依赖
     * 
     * ===========================================
     * 【老师讲解】构造器的作用
     * ===========================================
     * 1. 接收 FriendMapper、UserMapper 和 ConversationMapper 依赖
     * 2. 赋值给 final 字段
     * 3. Spring 启动时自动调用此构造器
     * 
     * @param friendMapper 好友数据访问层
     * @param userMapper 用户数据访问层
     * @param conversationMapper 会话数据访问层
     * @param conversationService 会话服务
     */
    public FriendServiceImpl(FriendMapper friendMapper, UserMapper userMapper, ConversationMapper conversationMapper, ConversationService conversationService) {
        this.friendMapper = friendMapper;
        this.userMapper = userMapper;
        this.conversationMapper = conversationMapper;
        this.conversationService = conversationService;
    }

    /**
     * 获取好友列表
     * 
     * ===========================================
     * 【老师讲解】完整的获取好友列表业务逻辑
     * ===========================================
     * 
     * 数据流向：
     * userId → LambdaQueryWrapper → friendMapper.selectList() → FriendEntity List
     * → 提取 friendId 列表 → userMapper.selectBatchIds() → UserEntity List
     * → 转换为 FriendVO List → 返回
     * 
     * 步骤详解：
     * 1. 查询当前用户的所有好友关系记录（friend 表，WHERE user_id = userId）
     * 2. 从好友关系记录中提取好友 ID 列表
     * 3. 根据好友 ID 批量查询好友的用户信息（user 表）
     * 4. 将 FriendEntity 和对应的 UserEntity 组装为 FriendVO
     * 5. 按置顶状态和添加时间排序（置顶优先，同状态按添加时间倒序）
     * 6. 返回 FriendVO 列表
     * 
     * ===========================================
     * 【老师讲解】为什么使用 selectBatchIds？
     * ===========================================
     * - 如果有 N 个好友，逐个查询需要 N 次数据库操作
     * - selectBatchIds() 只需要 1 次操作：SELECT * FROM user WHERE id IN (?, ?, ...)
     * - 性能更好，减少数据库压力
     * 
     * ===========================================
     * 【老师讲解】排序逻辑
     * ===========================================
     * - 置顶的好友排在前面（pinned = 1）
     * - 同状态的好友按添加时间倒序（createdAt 降序）
     * - 最新添加的好友排在前面
     * 
     * @param userId 当前用户 ID
     * @return 好友列表（FriendVO）
     */
    @Override
    public List<FriendVO> getFriendList(Long userId) {
        // 1. 查询当前用户的所有好友关系记录
        // 使用 LambdaQueryWrapper 构建查询条件：WHERE user_id = userId
        LambdaQueryWrapper<FriendEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FriendEntity::getUserId, userId);
        
        // 查询好友关系列表
        // MyBatis Plus 生成 SQL：SELECT * FROM friend WHERE user_id = ?
        List<FriendEntity> friendEntities = friendMapper.selectList(queryWrapper);
        
        // 如果没有好友关系，直接返回空列表
        if (friendEntities == null || friendEntities.isEmpty()) {
            return new ArrayList<>();
        }
        
        // 2. 提取好友 ID 列表
        // 使用 stream() 从 FriendEntity 列表中提取 friendId
        List<Long> friendIds = friendEntities.stream()
                .map(FriendEntity::getFriendId)
                .collect(Collectors.toList());
        
        // 3. 根据好友 ID 批量查询好友的用户信息
        // selectBatchIds() 生成 SQL：SELECT * FROM user WHERE id IN (?, ?, ...)
        List<UserEntity> friendUserEntities = userMapper.selectBatchIds(friendIds);
        
        // 4. 将 FriendEntity 和 UserEntity 组装为 FriendVO
        List<FriendVO> friendVOs = new ArrayList<>();
        
        for (FriendEntity friendEntity : friendEntities) {
            // 找到对应的用户信息
            UserEntity userEntity = friendUserEntities.stream()
                    .filter(u -> u.getId().equals(friendEntity.getFriendId()))
                    .findFirst()
                    .orElse(null);
            
            // 如果用户信息存在，组装 FriendVO
            if (userEntity != null) {
                FriendVO friendVO = new FriendVO();
                friendVO.setFriendId(userEntity.getId());
                friendVO.setNickname(userEntity.getNickname());
                friendVO.setAvatar(userEntity.getAvatar());
                friendVO.setEchoId(userEntity.getEchoId());
                friendVO.setRemark(friendEntity.getRemark());
                friendVO.setPinned(friendEntity.getPinned());
                friendVO.setMuted(friendEntity.getMuted());
                friendVO.setAlert(friendEntity.getAlert());
                friendVO.setStatus(userEntity.getStatus());
                friendVO.setCreatedAt(friendEntity.getCreatedAt());
                friendVO.setBio(userEntity.getBio());
                friendVOs.add(friendVO);
            }
        }
        
        // 5. 按置顶状态和添加时间排序
        // 置顶的好友排在前面，同状态按添加时间倒序
        friendVOs.sort((a, b) -> {
            // 先比较置顶状态（1=置顶，0=不置顶）
            int pinnedCompare = Integer.compare(b.getPinned() != null ? b.getPinned() : 0, 
                                               a.getPinned() != null ? a.getPinned() : 0);
            if (pinnedCompare != 0) {
                return pinnedCompare;
            }
            // 置顶状态相同，按添加时间倒序
            if (a.getCreatedAt() != null && b.getCreatedAt() != null) {
                return b.getCreatedAt().compareTo(a.getCreatedAt());
            }
            return 0;
        });
        
        // 6. 返回 FriendVO 列表
        return friendVOs;
    }

    /**
     * 搜索好友
     * 
     * ===========================================
     * 【老师讲解】完整的搜索好友业务逻辑
     * ===========================================
     * 
     * 数据流向：
     * userId, keyword → LambdaQueryWrapper → userMapper.selectList() → UserEntity List
     * → 转换为 UserVO List → 返回
     * 
     * 步骤详解：
     * 1. 构建模糊查询条件（nickname LIKE '%keyword%' OR accountId LIKE '%keyword%' OR echoId LIKE '%keyword%'）
     * 2. 添加排除条件（id != userId）
     * 3. 执行查询，获取匹配的 UserEntity 列表
     * 4. 将每个 UserEntity 转换为 UserVO（隐藏敏感信息）
     * 5. 返回 UserVO 列表
     * 
     * ===========================================
     * 【老师讲解】为什么使用 LambdaQueryWrapper？
     * ===========================================
     * - LambdaQueryWrapper 是 MyBatis Plus 提供的类型安全查询构建器
     * - 使用方法引用（UserEntity::getNickname），编译时检查字段名
     * - 自动生成 SQL，不需要手写
     * - 支持链式调用，代码清晰
     * 
     * ===========================================
     * 【老师讲解】模糊查询的实现
     * ===========================================
     * like() 方法生成 SQL：WHERE column LIKE '%keyword%'
     * or() 方法生成 OR 条件
     * 
     * 示例：
     * queryWrapper.like(UserEntity::getNickname, keyword)
     *            .or()
     *            .like(UserEntity::getAccountId, keyword)
     *            .or()
     *            .like(UserEntity::getEchoId, keyword);
     * 
     * 生成 SQL：
     * WHERE nickname LIKE '%keyword%' 
     *    OR account_id LIKE '%keyword%' 
     *    OR echo_id LIKE '%keyword%'
     * 
     * ===========================================
     * 【老师讲解】为什么排除当前用户？
     * ===========================================
     * - 用户搜索时，不应该把自己搜索出来
     * - 防止用户添加自己为好友
     * - 使用 ne() 方法：ne(UserEntity::getId, userId)
     * - 生成 SQL：AND id != ?
     * 
     * ===========================================
     * 【老师讲解】Entity 到 VO 的转换
     * ===========================================
     * UserEntity 包含所有数据库字段（包括 password）。
     * UserVO 只包含前端需要的字段（不包含敏感信息）。
     * 
     * 转换过程：
     * 1. 创建 UserVO 对象
     * 2. 逐一复制非敏感字段
     * 3. 不复制 password、phone、email、createdAt、updatedAt
     * 
     * @param userId 当前用户 ID（用于排除自己）
     * @param keyword 搜索关键词（昵称、账号、Echo ID）
     * @return 匹配的用户列表（UserVO）
     */
    @Override
    public List<UserVO> searchFriend(Long userId, String keyword) {
        // 1. 构建查询条件
        // LambdaQueryWrapper 是 MyBatis Plus 提供的类型安全查询构建器
        LambdaQueryWrapper<UserEntity> queryWrapper = new LambdaQueryWrapper<>();
        
        // 2. 添加模糊查询条件（OR 关系）
        // like() 方法生成 SQL：WHERE column LIKE '%keyword%'
        // or() 方法连接多个条件为 OR 关系
        Long searchUserId = keyword.matches("\\d+") ? Long.valueOf(keyword) : null;
        queryWrapper.and(wrapper -> {
            wrapper.like(UserEntity::getNickname, keyword)
                   .or()
                   .like(UserEntity::getAccountId, keyword)
                   .or()
                   .like(UserEntity::getEchoId, keyword)
                   .or()
                   .like(UserEntity::getPhone, keyword);
            if (searchUserId != null) {
                wrapper.or().eq(UserEntity::getId, searchUserId);
            }
        });
        
        // 3. 添加排除条件（排除当前用户）
        // ne() 方法生成 SQL：AND id != ?
        // 防止用户搜索到自己
        queryWrapper.ne(UserEntity::getId, userId);
        
        // 4. 执行查询
        // selectList() 返回匹配的所有记录
        // MyBatis Plus 生成 SQL：
        // SELECT * FROM user 
        // WHERE nickname LIKE '%keyword%' 
        //    OR account_id LIKE '%keyword%' 
        //    OR echo_id LIKE '%keyword%'
        //    AND id != ?
        List<UserEntity> userEntities = userMapper.selectList(queryWrapper);
        
        // 5. 将 UserEntity 列表转换为 UserVO 列表
        // UserEntity 包含敏感信息（password、phone、email），不能直接返回
        // 需要转换为 UserVO，只保留前端需要的字段
        List<UserVO> userVOs = new ArrayList<>();
        for (UserEntity user : userEntities) {
            UserVO userVO = new UserVO();
            userVO.setId(user.getId());
            userVO.setAccountId(user.getAccountId());
            userVO.setNickname(user.getNickname());
            userVO.setAvatar(user.getAvatar());
            userVO.setBio(user.getBio());
            userVO.setEchoId(user.getEchoId());
            userVO.setGender(user.getGender());
            userVO.setBirthYear(user.getBirthYear());
            userVO.setStatus(user.getStatus());
            userVOs.add(userVO);
        }
        
        // 6. 返回 UserVO 列表
        return userVOs;
    }

    /**
     * 添加好友
     * 
     * ===========================================
     * 【老师讲解】完整的添加好友业务逻辑
     * ===========================================
     * 
     * 数据流向：
     * userId, friendId → 检查是否已是好友 → 创建双向好友关系 → 创建会话 → 返回
     * 
     * 步骤详解：
     * 1. 检查参数是否合法（不能添加自己）
     * 2. 检查接收者是否存在
     * 3. 检查是否已经是好友
     * 4. 创建好友关系记录（当前用户 → 好友）
     * 5. 创建好友关系记录（好友 → 当前用户）
     * 6. 创建双向会话记录（私聊，targetType=0）
     * 7. 返回好友关系实体
     * 
     * ===========================================
     * 【老师讲解】为什么使用事务？
     * ===========================================
     * 添加好友涉及多个数据库操作：
     * - 插入两条好友关系记录
     * - 插入两条会话记录
     * 
     * 如果中间某一步失败，需要回滚所有操作，保证数据一致性。
     * 使用 @Transactional(rollbackFor = Exception.class) 注解实现事务管理。
     * 
     * ===========================================
     * 【老师讲解】好友关系的双向性
     * ===========================================
     * 好友关系是双向存储的：
     * - 记录1：user_id = A, friend_id = B（A 的好友列表显示 B）
     * - 记录2：user_id = B, friend_id = A（B 的好友列表显示 A）
     * 
     * 这样双方都能在好友列表中看到对方。
     * 
     * @param userId 当前用户 ID
     * @param friendId 好友用户 ID
     * @return 好友关系实体
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public FriendEntity addFriend(Long userId, Long friendId) {
        // 1. 检查参数是否合法
        if (userId == null || friendId == null) {
            throw new RuntimeException("用户ID不能为空");
        }
        if (userId.equals(friendId)) {
            throw new RuntimeException("不能添加自己为好友");
        }
        
        // 2. 检查接收者是否存在
        UserEntity receiver = userMapper.selectById(friendId);
        if (receiver == null) {
            throw new RuntimeException("用户不存在");
        }
        
        // 3. 检查是否已经是好友
        LambdaQueryWrapper<FriendEntity> checkWrapper = new LambdaQueryWrapper<>();
        checkWrapper.eq(FriendEntity::getUserId, userId)
                    .eq(FriendEntity::getFriendId, friendId);
        if (friendMapper.selectOne(checkWrapper) != null) {
            throw new RuntimeException("已经是好友");
        }
        
        // 4. 创建好友关系记录（当前用户 → 好友）
        LocalDateTime now = LocalDateTime.now();
        FriendEntity friend1 = new FriendEntity();
        friend1.setUserId(userId);
        friend1.setFriendId(friendId);
        friend1.setRemark(null);
        friend1.setPinned(0);
        friend1.setMuted(0);
        friend1.setAlert(0);
        friend1.setCreatedAt(now);
        friendMapper.insert(friend1);
        
        // 5. 创建好友关系记录（好友 → 当前用户）
        FriendEntity friend2 = new FriendEntity();
        friend2.setUserId(friendId);
        friend2.setFriendId(userId);
        friend2.setRemark(null);
        friend2.setPinned(0);
        friend2.setMuted(0);
        friend2.setAlert(0);
        friend2.setCreatedAt(now);
        friendMapper.insert(friend2);
        
        // 6. 创建双向会话记录（私聊，targetType=0）
        conversationService.createConversation(userId, friendId, 0);
        conversationService.createConversation(friendId, userId, 0);
        
        // 7. 返回好友关系实体
        return friend1;
    }

    /**
     * 删除好友
     * 
     * ===========================================
     * 【老师讲解】业务逻辑说明
     * ===========================================
     * 删除好友需要删除双向好友关系：
     * 1. 删除记录1：user_id = userId, friend_id = friendId（当前用户视角）
     * 2. 删除记录2：user_id = friendId, friend_id = userId（好友视角）
     * 
     * ===========================================
     * 【老师讲解】数据流向
     * ===========================================
     * 1. 前端请求 DELETE /friend/{friendId}
     * 2. FriendController 解析 JWT 获取 userId
     * 3. 调用 friendService.removeFriend(userId, friendId)
     * 4. 本方法执行以下操作：
     *    a. 使用 LambdaQueryWrapper 构建删除条件
     *    b. 删除 userId → friendId 的关系记录
     *    c. 删除 friendId → userId 的关系记录
     * 
     * ===========================================
     * 【老师讲解】为什么需要删除两条记录？
     * ===========================================
     * 好友关系是双向存储的：
     * - 记录1：user_id = A, friend_id = B（A 的好友列表显示 B）
     * - 记录2：user_id = B, friend_id = A（B 的好友列表显示 A）
     * 
     * 删除好友后，双方都不应该在好友列表中看到对方，
     * 所以需要同时删除两条记录。
     * 
     * ===========================================
     * 【老师讲解】使用 MyBatis Plus 的删除方法
     * ===========================================
     * friendMapper.delete() 方法：
     * - 参数：LambdaQueryWrapper<FriendEntity>
     * - 作用：根据条件删除记录
     * - 返回值：删除的记录数
     * 
     * LambdaQueryWrapper 构建条件：
     * - eq(FriendEntity::getUserId, userId) 等价于 WHERE user_id = ?
     * - eq(FriendEntity::getFriendId, friendId) 等价于 AND friend_id = ?
     * 
     * @param userId 当前用户 ID
     * @param friendId 好友用户 ID
     */
    @Override
    public void removeFriend(Long userId, Long friendId) {
        if (userId.equals(friendId)) {
            throw new RuntimeException("不能删除自己");
        }

        LambdaQueryWrapper<FriendEntity> checkWrapper = new LambdaQueryWrapper<>();
        checkWrapper.eq(FriendEntity::getUserId, userId)
                    .eq(FriendEntity::getFriendId, friendId);
        if (friendMapper.selectOne(checkWrapper) == null) {
            throw new RuntimeException("好友关系不存在");
        }

        // 1. 删除记录1：user_id = userId, friend_id = friendId
        // 使用 LambdaQueryWrapper 构建删除条件
        LambdaQueryWrapper<FriendEntity> deleteWrapper1 = new LambdaQueryWrapper<>();
        deleteWrapper1.eq(FriendEntity::getUserId, userId)
                      .eq(FriendEntity::getFriendId, friendId);
        
        // 执行删除操作
        friendMapper.delete(deleteWrapper1);
        
        // 2. 删除记录2：user_id = friendId, friend_id = userId
        LambdaQueryWrapper<FriendEntity> deleteWrapper2 = new LambdaQueryWrapper<>();
        deleteWrapper2.eq(FriendEntity::getUserId, friendId)
                      .eq(FriendEntity::getFriendId, userId);
        
        // 执行删除操作
        friendMapper.delete(deleteWrapper2);
        
        // 3. 删除双方的会话记录（targetType=0 表示私聊）
        // 删除 userId → friendId 的会话记录
        LambdaQueryWrapper<ConversationEntity> convDeleteWrapper1 = new LambdaQueryWrapper<>();
        convDeleteWrapper1.eq(ConversationEntity::getUserId, userId)
                          .eq(ConversationEntity::getTargetId, friendId)
                          .eq(ConversationEntity::getTargetType, 0);
        conversationMapper.delete(convDeleteWrapper1);
        
        // 删除 friendId → userId 的会话记录
        LambdaQueryWrapper<ConversationEntity> convDeleteWrapper2 = new LambdaQueryWrapper<>();
        convDeleteWrapper2.eq(ConversationEntity::getUserId, friendId)
                          .eq(ConversationEntity::getTargetId, userId)
                          .eq(ConversationEntity::getTargetType, 0);
        conversationMapper.delete(convDeleteWrapper2);
        
        System.out.println("删除好友成功: 用户ID=" + userId + ", 好友ID=" + friendId);
    }

    /**
     * 更新备注名
     * 
     * @param userId 当前用户 ID
     * @param friendId 好友用户 ID
     * @param remark 备注名
     * @return 更新后的好友关系实体
     */
    @Override
    public FriendEntity updateRemark(Long userId, Long friendId, String remark) {
        if (userId == null || friendId == null) {
            throw new RuntimeException("用户ID不能为空");
        }

        LambdaQueryWrapper<FriendEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FriendEntity::getUserId, userId)
                    .eq(FriendEntity::getFriendId, friendId);
        
        FriendEntity friendEntity = friendMapper.selectOne(queryWrapper);
        if (friendEntity == null) {
            throw new RuntimeException("好友关系不存在");
        }

        friendEntity.setRemark(remark);
        friendMapper.updateById(friendEntity);
        
        return friendEntity;
    }

    /**
     * 设置置顶
     * 
     * @param userId 当前用户 ID
     * @param friendId 好友用户 ID
     * @param pinned 是否置顶（0=否, 1=是）
     * @return 更新后的好友关系实体
     */
    @Override
    public FriendEntity setPinned(Long userId, Long friendId, Integer pinned) {
        if (userId == null || friendId == null) {
            throw new RuntimeException("用户ID不能为空");
        }

        LambdaQueryWrapper<FriendEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FriendEntity::getUserId, userId)
                    .eq(FriendEntity::getFriendId, friendId);
        
        FriendEntity friendEntity = friendMapper.selectOne(queryWrapper);
        if (friendEntity == null) {
            throw new RuntimeException("好友关系不存在");
        }

        friendEntity.setPinned(pinned);
        friendMapper.updateById(friendEntity);
        
        return friendEntity;
    }

    /**
     * 设置免打扰
     * 
     * @param userId 当前用户 ID
     * @param friendId 好友用户 ID
     * @param muted 是否免打扰（0=否, 1=是）
     * @return 更新后的好友关系实体
     */
    @Override
    public FriendEntity setMuted(Long userId, Long friendId, Integer muted) {
        if (userId == null || friendId == null) {
            throw new RuntimeException("用户ID不能为空");
        }

        LambdaQueryWrapper<FriendEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FriendEntity::getUserId, userId)
                    .eq(FriendEntity::getFriendId, friendId);
        
        FriendEntity friendEntity = friendMapper.selectOne(queryWrapper);
        if (friendEntity == null) {
            throw new RuntimeException("好友关系不存在");
        }

        friendEntity.setMuted(muted);
        friendMapper.updateById(friendEntity);
        
        return friendEntity;
    }

    /**
     * 设置特别关注
     * 
     * @param userId 当前用户 ID
     * @param friendId 好友用户 ID
     * @param alert 是否特别关注（0=否, 1=是）
     * @return 更新后的好友关系实体
     */
    @Override
    public FriendEntity setAlert(Long userId, Long friendId, Integer alert) {
        if (userId == null || friendId == null) {
            throw new RuntimeException("用户ID不能为空");
        }

        LambdaQueryWrapper<FriendEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FriendEntity::getUserId, userId)
                    .eq(FriendEntity::getFriendId, friendId);
        
        FriendEntity friendEntity = friendMapper.selectOne(queryWrapper);
        if (friendEntity == null) {
            throw new RuntimeException("好友关系不存在");
        }

        friendEntity.setAlert(alert);
        friendMapper.updateById(friendEntity);
        
        return friendEntity;
    }
}
