package com.echochat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.echochat.entity.GroupMemberEntity;
import com.echochat.entity.UserEntity;
import com.echochat.mapper.GroupMemberMapper;
import com.echochat.mapper.UserMapper;
import com.echochat.service.GroupMemberService;
import com.echochat.vo.GroupMemberVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 群组成员服务实现类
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
public class GroupMemberServiceImpl implements GroupMemberService {

    /**
     * 群组成员数据访问层（Mapper）
     */
    private final GroupMemberMapper groupMemberMapper;

    /**
     * 用户数据访问层（Mapper）
     * 
     * ===========================================
     * 【老师讲解】为什么需要 UserMapper？
     * ===========================================
     * 查询群成员列表时需要获取成员的用户信息：
     * - 根据 userId 查询用户的昵称、头像、在线状态等
     * - GroupMemberMapper 只能查询群成员关系表（group_member）
     * - 需要 UserMapper 来查询用户信息表（user）
     */
    private final UserMapper userMapper;

    /**
     * 构造器注入依赖
     * 
     * @param groupMemberMapper 群组成员数据访问层
     * @param userMapper 用户数据访问层
     */
    public GroupMemberServiceImpl(GroupMemberMapper groupMemberMapper, UserMapper userMapper) {
        this.groupMemberMapper = groupMemberMapper;
        this.userMapper = userMapper;
    }

    /**
     * 查询群成员列表
     * 
     * ===========================================
     * 【老师讲解】完整的查询群成员列表业务逻辑
     * ===========================================
     * 
     * 数据流向：
     * groupId → LambdaQueryWrapper → groupMemberMapper.selectList() → GroupMemberEntity List
     * → 提取 userId 列表 → userMapper.selectBatchIds() → UserEntity List
     * → 转换为 GroupMemberVO List → 返回
     * 
     * 步骤详解：
     * 1. 查询指定群组的所有成员关系记录（group_member 表，WHERE group_id = groupId）
     * 2. 从成员关系记录中提取用户 ID 列表
     * 3. 根据用户 ID 批量查询用户信息（user 表）
     * 4. 将 GroupMemberEntity 和对应的 UserEntity 组装为 GroupMemberVO
     * 5. 按角色排序（群主在前，管理员次之，普通成员最后）
     * 6. 返回 GroupMemberVO 列表
     * 
     * ===========================================
     * 【老师讲解】为什么使用 selectBatchIds？
     * ===========================================
     * - 如果有 N 个成员，逐个查询需要 N 次数据库操作
     * - selectBatchIds() 只需要 1 次操作：SELECT * FROM user WHERE id IN (?, ?, ...)
     * - 性能更好，减少数据库压力
     * 
     * ===========================================
     * 【老师讲解】排序逻辑
     * ===========================================
     * - 群主排在最前面（role = 2）
     * - 管理员次之（role = 1）
     * - 普通成员最后（role = 0）
     * - 同角色按加入时间倒序（joinedAt 降序）
     * 
     * @param groupId 群组 ID
     * @return 群成员列表（GroupMemberVO）
     */
    @Override
    public List<GroupMemberVO> getMemberList(Long groupId) {
        if (groupId == null) {
            throw new RuntimeException("群组ID不能为空");
        }

        LambdaQueryWrapper<GroupMemberEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(GroupMemberEntity::getGroupId, groupId);
        List<GroupMemberEntity> memberEntities = groupMemberMapper.selectList(queryWrapper);

        // 如果没有成员，直接返回空列表
        if (memberEntities == null || memberEntities.isEmpty()) {
            return new ArrayList<>();
        }

        // 3. 提取用户 ID 列表
        // 使用 stream() 从 GroupMemberEntity 列表中提取 userId
        List<Long> userIds = memberEntities.stream()
                .map(GroupMemberEntity::getUserId)
                .collect(Collectors.toList());

        // 4. 根据用户 ID 批量查询用户信息
        // selectBatchIds() 生成 SQL：SELECT * FROM user WHERE id IN (?, ?, ...)
        List<UserEntity> userEntities = userMapper.selectBatchIds(userIds);

        // 5. 将 GroupMemberEntity 和 UserEntity 组装为 GroupMemberVO
        List<GroupMemberVO> memberVOs = new ArrayList<>();

        for (GroupMemberEntity memberEntity : memberEntities) {
            // 找到对应的用户信息
            UserEntity userEntity = userEntities.stream()
                    .filter(u -> u.getId().equals(memberEntity.getUserId()))
                    .findFirst()
                    .orElse(null);

            // 如果用户信息存在，组装 GroupMemberVO
            if (userEntity != null) {
                GroupMemberVO memberVO = new GroupMemberVO();
                memberVO.setUserId(userEntity.getId());
                memberVO.setNickname(userEntity.getNickname());
                memberVO.setAvatar(userEntity.getAvatar());
                memberVO.setEchoId(userEntity.getEchoId());
                memberVO.setRole(memberEntity.getRole());
                memberVO.setGroupNickname(memberEntity.getGroupNickname());
                memberVO.setStatus(userEntity.getStatus());
                memberVO.setJoinedAt(memberEntity.getJoinedAt());
                memberVOs.add(memberVO);
            }
        }

        // 6. 按角色排序（群主在前，管理员次之，普通成员最后）
        // 同角色按加入时间倒序
        memberVOs.sort((a, b) -> {
            // 先比较角色（2=群主, 1=管理员, 0=成员）
            int roleCompare = Integer.compare(b.getRole() != null ? b.getRole() : 0,
                    a.getRole() != null ? a.getRole() : 0);
            if (roleCompare != 0) {
                return roleCompare;
            }
            // 角色相同，按加入时间倒序
            if (a.getJoinedAt() != null && b.getJoinedAt() != null) {
                return b.getJoinedAt().compareTo(a.getJoinedAt());
            }
            return 0;
        });

        // 7. 返回 GroupMemberVO 列表
        return memberVOs;
    }

    /**
     * 添加群成员
     * 
     * ===========================================
     * 【老师讲解】完整的添加群成员业务逻辑
     * ===========================================
     * 
     * 数据流向：
     * groupId, userId, operatorId → 检查权限 → 检查是否已是成员 → 插入 group_member → 返回
     * 
     * 步骤详解：
     * 1. 参数校验
     * 2. 检查操作人是否有权限（群主或管理员）
     * 3. 检查用户是否已经是成员
     * 4. 检查用户是否存在
     * 5. 创建群成员记录（默认角色为普通成员，role=0）
     * 6. 保存到数据库
     * 7. 返回群成员实体
     * 
     * ===========================================
     * 【老师讲解】权限校验逻辑
     * ===========================================
     * - 群主（role=2）：可以添加成员
     * - 管理员（role=1）：可以添加成员
     * - 普通成员（role=0）：不能添加成员
     * - 非群成员：不能添加成员
     * 
     * ===========================================
     * 【老师讲解】为什么使用事务？
     * ===========================================
     * 添加群成员只涉及一次数据库插入（group_member 表），
     * 但如果后续需要更新群组的成员数量字段，就需要事务保证一致性。
     * 
     * @param groupId 群组 ID
     * @param userId 用户 ID
     * @param operatorId 操作人 ID
     * @return 群成员实体
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public GroupMemberEntity addMember(Long groupId, Long userId, Long operatorId) {
        // 1. 参数校验
        if (groupId == null || userId == null || operatorId == null) {
            throw new RuntimeException("群组ID、用户ID和操作人ID不能为空");
        }
        if (userId.equals(operatorId)) {
            throw new RuntimeException("不能添加自己");
        }

        // 2. 检查操作人是否有权限（群主或管理员）
        Integer operatorRole = getMemberRole(groupId, operatorId);
        if (operatorRole == null) {
            throw new RuntimeException("您不是该群成员，无法添加成员");
        }
        if (operatorRole < 1) {
            throw new RuntimeException("只有群主或管理员才能添加成员");
        }

        // 3. 检查用户是否已经是成员
        LambdaQueryWrapper<GroupMemberEntity> checkWrapper = new LambdaQueryWrapper<>();
        checkWrapper.eq(GroupMemberEntity::getGroupId, groupId)
                    .eq(GroupMemberEntity::getUserId, userId)
                    .last("LIMIT 1");
        if (groupMemberMapper.selectOne(checkWrapper) != null) {
            throw new RuntimeException("该用户已经是群成员");
        }

        // 4. 检查用户是否存在
        UserEntity user = userMapper.selectById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        // 5. 创建群成员记录（默认角色为普通成员）
        GroupMemberEntity member = new GroupMemberEntity();
        member.setGroupId(groupId);
        member.setUserId(userId);
        member.setRole(0); // 默认普通成员
        member.setGroupNickname(null); // 默认无群昵称
        member.setJoinedAt(LocalDateTime.now());

        // 6. 保存到数据库
        groupMemberMapper.insert(member);

        // 7. 返回群成员实体
        return member;
    }

    /**
     * 移除群成员
     * 
     * ===========================================
     * 【老师讲解】完整的移除群成员业务逻辑
     * ===========================================
     * 
     * 数据流向：
     * groupId, userId, operatorId → 检查权限 → 检查是否是群主 → 删除 group_member → 返回
     * 
     * 步骤详解：
     * 1. 参数校验
     * 2. 检查操作人是否有权限（群主或管理员）
     * 3. 检查目标用户是否是群成员
     * 4. 检查目标用户是否是群主（群主不能被移除）
     * 5. 检查操作人是否有权限移除目标用户（群主可以移除任何人，管理员不能移除群主和其他管理员）
     * 6. 删除群成员记录
     * 7. 返回
     * 
     * ===========================================
     * 【老师讲解】权限校验逻辑（移除）
     * ===========================================
     * - 群主（role=2）：可以移除任何成员（包括管理员）
     * - 管理员（role=1）：可以移除普通成员（role=0），但不能移除群主和其他管理员
     * - 普通成员（role=0）：不能移除任何成员
     * - 非群成员：不能移除任何成员
     * 
     * ===========================================
     * 【老师讲解】为什么群主不能被移除？
     * ===========================================
     * 群主是群组的创建者，拥有最高权限。
     * 如果群主被移除，群组将没有管理员，导致管理混乱。
     * 群主应该主动退出群组（解散群组），而不是被移除。
     * 
     * @param groupId 群组 ID
     * @param userId 用户 ID
     * @param operatorId 操作人 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeMember(Long groupId, Long userId, Long operatorId) {
        // 1. 参数校验
        if (groupId == null || userId == null || operatorId == null) {
            throw new RuntimeException("群组ID、用户ID和操作人ID不能为空");
        }
        if (userId.equals(operatorId)) {
            throw new RuntimeException("不能移除自己");
        }

        // 2. 检查操作人是否有权限（群主或管理员）
        Integer operatorRole = getMemberRole(groupId, operatorId);
        if (operatorRole == null) {
            throw new RuntimeException("您不是该群成员，无法移除成员");
        }
        if (operatorRole < 1) {
            throw new RuntimeException("只有群主或管理员才能移除成员");
        }

        // 3. 检查目标用户是否是群成员
        LambdaQueryWrapper<GroupMemberEntity> targetWrapper = new LambdaQueryWrapper<>();
        targetWrapper.eq(GroupMemberEntity::getGroupId, groupId)
                     .eq(GroupMemberEntity::getUserId, userId)
                     .last("LIMIT 1");
        GroupMemberEntity targetMember = groupMemberMapper.selectOne(targetWrapper);
        if (targetMember == null) {
            throw new RuntimeException("该用户不是群成员");
        }

        // 4. 检查目标用户是否是群主（群主不能被移除）
        Integer targetRole = targetMember.getRole();
        if (targetRole != null && targetRole == 2) {
            throw new RuntimeException("群主不能被移除");
        }

        // 5. 检查操作人是否有权限移除目标用户
        // 管理员不能移除其他管理员
        if (operatorRole == 1 && targetRole != null && targetRole == 1) {
            throw new RuntimeException("管理员不能移除其他管理员");
        }

        // 6. 删除群成员记录
        groupMemberMapper.deleteById(targetMember.getId());

        // 7. 返回（void）
    }

    /**
     * 修改成员角色
     * 
     * ===========================================
     * 【老师讲解】完整的修改成员角色业务逻辑
     * ===========================================
     * 
     * 数据流向：
     * groupId, userId, role, operatorId → 检查权限 → 检查目标用户 → 更新角色 → 返回
     * 
     * 步骤详解：
     * 1. 参数校验
     * 2. 检查操作人是否有权限（必须是群主）
     * 3. 检查目标用户是否是群成员
     * 4. 检查目标用户是否是群主（群主角色不能被修改）
     * 5. 检查新角色是否合法（0=成员, 1=管理员）
     * 6. 更新成员角色
     * 7. 保存到数据库
     * 8. 返回更新后的群成员实体
     * 
     * ===========================================
     * 【老师讲解】权限校验逻辑（修改角色）
     * ===========================================
     * - 只有群主（role=2）才能修改成员角色
     * - 管理员不能修改其他成员的角色
     * - 普通成员不能修改任何成员的角色
     * - 群主角色不能被修改（防止群主权限被剥夺）
     * 
     * ===========================================
     * 【老师讲解】角色值说明
     * ===========================================
     * - role=0：普通成员（默认）
     * - role=1：管理员（可以添加/移除普通成员）
     * - role=2：群主（拥有最高权限）
     * 
     * 修改角色时只能设置为 0 或 1，不能设置为 2（群主）。
     * 群主身份只能通过创建群组获得。
     * 
     * @param groupId 群组 ID
     * @param userId 用户 ID
     * @param role 角色（0=成员, 1=管理员）
     * @param operatorId 操作人 ID（必须是群主）
     * @return 更新后的群成员实体
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public GroupMemberEntity updateRole(Long groupId, Long userId, Integer role, Long operatorId) {
        // 1. 参数校验
        if (groupId == null || userId == null || role == null || operatorId == null) {
            throw new RuntimeException("群组ID、用户ID、角色和操作人ID不能为空");
        }
        if (userId.equals(operatorId)) {
            throw new RuntimeException("不能修改自己的角色");
        }

        // 2. 检查操作人是否有权限（必须是群主）
        Integer operatorRole = getMemberRole(groupId, operatorId);
        if (operatorRole == null) {
            throw new RuntimeException("您不是该群成员");
        }
        if (operatorRole != 2) {
            throw new RuntimeException("只有群主才能修改成员角色");
        }

        // 3. 检查目标用户是否是群成员
        LambdaQueryWrapper<GroupMemberEntity> targetWrapper = new LambdaQueryWrapper<>();
        targetWrapper.eq(GroupMemberEntity::getGroupId, groupId)
                     .eq(GroupMemberEntity::getUserId, userId)
                     .last("LIMIT 1");
        GroupMemberEntity targetMember = groupMemberMapper.selectOne(targetWrapper);
        if (targetMember == null) {
            throw new RuntimeException("该用户不是群成员");
        }

        // 4. 检查目标用户是否是群主（群主角色不能被修改）
        Integer targetRole = targetMember.getRole();
        if (targetRole != null && targetRole == 2) {
            throw new RuntimeException("群主角色不能被修改");
        }

        // 5. 检查新角色是否合法（只能是 0 或 1）
        if (role != 0 && role != 1) {
            throw new RuntimeException("角色值不合法，只能是0（成员）或1（管理员）");
        }

        // 6. 更新成员角色
        targetMember.setRole(role);

        // 7. 保存到数据库
        groupMemberMapper.updateById(targetMember);

        // 8. 返回更新后的群成员实体
        return targetMember;
    }

    /**
     * 检查成员权限
     * 
     * ===========================================
     * 【老师讲解】业务逻辑详解
     * ===========================================
     * 1. 查询群成员记录：根据 groupId 和 userId 查询
     * 2. 返回角色：如果成员存在，返回 role 字段；否则返回 null
     * 
     * @param groupId 群组 ID
     * @param userId 用户 ID
     * @return 角色（0=成员, 1=管理员, 2=群主），如果不是群成员返回 null
     */
    @Override
    public Integer getMemberRole(Long groupId, Long userId) {
        if (groupId == null || userId == null) {
            return null;
        }
        
        LambdaQueryWrapper<GroupMemberEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(GroupMemberEntity::getGroupId, groupId)
                    .eq(GroupMemberEntity::getUserId, userId)
                    .last("LIMIT 1");
        
        GroupMemberEntity member = groupMemberMapper.selectOne(queryWrapper);
        if (member == null) {
            return null;
        }
        
        return member.getRole();
    }

    /**
     * 设置群昵称
     * 
     * ===========================================
     * 【老师讲解】业务逻辑详解
     * ===========================================
     * 1. 检查参数：groupId 和 userId 不能为空
     * 2. 查询群成员记录：确保用户是群成员
     * 3. 更新群昵称：设置 groupNickname 字段
     * 4. 保存到数据库：调用 updateById 更新记录
     * 
     * ===========================================
     * 【老师讲解】注意事项
     * ===========================================
     * - 用户只能设置自己的群昵称
     * - 群昵称可以为空，表示使用默认昵称
     * - 群昵称长度限制为50字符（数据库字段限制）
     * 
     * @param groupId 群组 ID
     * @param userId 用户 ID
     * @param groupNickname 群昵称
     * @return 更新后的群成员实体
     */
    @Override
    public GroupMemberEntity updateGroupNickname(Long groupId, Long userId, String groupNickname) {
        if (groupId == null || userId == null) {
            throw new RuntimeException("群组ID或用户ID不能为空");
        }

        LambdaQueryWrapper<GroupMemberEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(GroupMemberEntity::getGroupId, groupId)
                    .eq(GroupMemberEntity::getUserId, userId)
                    .last("LIMIT 1");
        
        GroupMemberEntity member = groupMemberMapper.selectOne(queryWrapper);
        if (member == null) {
            throw new RuntimeException("您不是该群成员");
        }

        member.setGroupNickname(groupNickname);
        groupMemberMapper.updateById(member);
        
        return member;
    }
}