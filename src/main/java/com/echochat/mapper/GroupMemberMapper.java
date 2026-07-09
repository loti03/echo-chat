package com.echochat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.echochat.entity.GroupMemberEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 群组成员数据访问层（Mapper）
 * 
 * ===========================================
 * 【老师讲解】为什么这个 Mapper 存在？
 * ===========================================
 * 用于操作群组成员关系数据，提供增删改查方法。
 * 
 * ===========================================
 * 【老师讲解】@Mapper 注解的作用
 * ===========================================
 * 告诉 Spring 这是一个 Mapper，自动创建代理对象并注入到容器。
 * 
 * ===========================================
 * 【老师讲解】为什么继承 BaseMapper<GroupMemberEntity>？
 * ===========================================
 * 继承 BaseMapper 后，自动拥有所有 CRUD 方法：
 * - insert(GroupMemberEntity entity)       // 加入群组
 * - deleteById(Serializable id)            // 退出群组
 * - updateById(GroupMemberEntity entity)   // 更新角色（设为管理员）
 * - selectById(Serializable id)            // 查询成员信息
 * - selectList()                           // 查询群成员列表
 * 
 * 泛型 <GroupMemberEntity> 告诉 BaseMapper 操作的是群成员数据。
 * 
 * ===========================================
 * 【老师讲解】Mapper 和 Entity 的关系
 * ===========================================
 * GroupMemberEntity 定义了群成员关系的数据结构（group_id, user_id, role, ...）
 * GroupMemberMapper 提供操作这些数据的方法（增删改查）
 * 
 * ===========================================
 * 【老师讲解】什么时候会被使用？
 * ===========================================
 * 1. 加入群组时：
 *    GroupService 调用 groupMemberMapper.insert(memberEntity)
 *    
 * 2. 查询群成员时：
 *    GroupService 调用 groupMemberMapper.selectList(queryWrapper)
 *    
 * 3. 修改角色时：
 *    GroupService 调用 groupMemberMapper.updateById(memberEntity)
 *    
 * 4. 退出群组时：
 *    GroupService 调用 groupMemberMapper.deleteById(id)
 * 
 * ===========================================
 * 【老师讲解】为什么不编写 SQL？
 * ===========================================
 * BaseMapper 已经提供了所有常用的 CRUD 方法，
 * MyBatis Plus 会根据 GroupMemberEntity 的注解自动生成 SQL，
 * 不需要自己写。
 * 
 * ===========================================
 * 【老师讲解】为什么不能写业务逻辑？
 * ===========================================
 * Mapper 的职责：只负责访问数据库，不写业务逻辑。
 * 
 * ❌ 错误示范：
 * // 判断是否有权限踢人（业务逻辑不应该写在 Mapper）
 * if (currentRole > targetRole) {
 *     deleteById(id);
 * }
 * 
 * ✅ 正确示范：
 * GroupMemberEntity member = groupMemberMapper.selectById(id);
 * // 业务逻辑在 Service 层判断
 * 
 * 原因：
 * 1. Mapper 层应该保持简单，只做数据访问
 * 2. 业务逻辑放在 Service 层，便于复用和测试
 * 3. 遵循单一职责原则
 * 
 * ===========================================
 * 【老师讲解】多对多关系
 * ===========================================
 * 群组和用户是多对多关系：
 * - 一个用户可以加入多个群组
 * - 一个群组可以有多个用户
 * 
 * 需要中间表（group_member）来记录这种关系。
 * 
 * GroupMemberMapper 操作中间表，实现多对多查询。
 * 
 * 例如：查询群成员
 * Service 层调用：
 * groupMemberMapper.selectList(
 *     new QueryWrapper<GroupMemberEntity>()
 *         .eq("group_id", groupId)
 * )
 * 
 * 返回 List<GroupMemberEntity>，包含所有成员信息。
 */
@Mapper
public interface GroupMemberMapper extends BaseMapper<GroupMemberEntity> {
    
    /**
     * 继承 BaseMapper 后，自动拥有以下方法（不用写！）：
     * 
     * // 增
     * int insert(GroupMemberEntity entity);              // 加入群组
     * 
     * // 删
     * int deleteById(Serializable id);            // 退出群组
     * 
     * // 改
     * int updateById(GroupMemberEntity entity);          // 更新角色
     * 
     * // 查
     * GroupMemberEntity selectById(Serializable id);     // 查询成员信息
     * List<GroupMemberEntity> selectList();              // 查询所有成员
     * 
     * 注意：这些方法都是 MyBatis Plus 自动生成的！
     */
    
}