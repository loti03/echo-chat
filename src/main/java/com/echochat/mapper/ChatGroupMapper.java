package com.echochat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.echochat.entity.ChatGroupEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 群组数据访问层（Mapper）
 * 
 * ===========================================
 * 【老师讲解】为什么这个 Mapper 存在？
 * ===========================================
 * 用于操作群组数据，提供增删改查方法。
 * 
 * ===========================================
 * 【老师讲解】@Mapper 注解的作用
 * ===========================================
 * 告诉 Spring 这是一个 Mapper，自动创建代理对象并注入到容器。
 * 
 * ===========================================
 * 【老师讲解】为什么继承 BaseMapper<ChatGroupEntity>？
 * ===========================================
 * 继承 BaseMapper 后，自动拥有所有 CRUD 方法：
 * - insert(ChatGroupEntity entity)       // 创建群组
 * - deleteById(Serializable id)          // 删除群组
 * - updateById(ChatGroupEntity entity)   // 更新群组信息
 * - selectById(Serializable id)          // 查询群组
 * - selectList()                         // 查询群组列表
 * 
 * 泛型 <ChatGroupEntity> 告诉 BaseMapper 操作的是群组数据。
 * 
 * ===========================================
 * 【老师讲解】Mapper 和 Entity 的关系
 * ===========================================
 * ChatGroupEntity 定义了群组的数据结构（name, avatar, creator_id, ...）
 * ChatGroupMapper 提供操作这些数据的方法（增删改查）
 * 
 * ===========================================
 * 【老师讲解】什么时候会被使用？
 * ===========================================
 * 1. 创建群组时：
 *    GroupService 调用 chatGroupMapper.insert(groupEntity)
 *    
 * 2. 查看群组资料时：
 *    GroupService 调用 chatGroupMapper.selectById(groupId)
 *    
 * 3. 更新群组信息时：
 *    GroupService 调用 chatGroupMapper.updateById(groupEntity)
 *    
 * 4. 删除群组时：
 *    GroupService 调用 chatGroupMapper.deleteById(groupId)
 * 
 * ===========================================
 * 【老师讲解】为什么不编写 SQL？
 * ===========================================
 * BaseMapper 已经提供了所有常用的 CRUD 方法，
 * MyBatis Plus 会根据 ChatGroupEntity 的注解自动生成 SQL，
 * 不需要自己写。
 * 
 * ===========================================
 * 【老师讲解】为什么不能写业务逻辑？
 * ===========================================
 * Mapper 的职责：只负责访问数据库，不写业务逻辑。
 * 
 * ❌ 错误示范：
 * // 判断是否是群主（业务逻辑不应该写在 Mapper）
 * if (entity.getCreatorId() == currentUserId) {
 *     // ...
 * }
 * 
 * ✅ 正确示范：
 * ChatGroupEntity group = chatGroupMapper.selectById(id);
 * // 业务逻辑在 Service 层判断
 * 
 * 原因：
 * 1. Mapper 层应该保持简单，只做数据访问
 * 2. 业务逻辑放在 Service 层，便于复用和测试
 * 3. 遵循单一职责原则
 * 
 * ===========================================
 * 【老师讲解】群组和群成员的关系
 * ===========================================
 * ChatGroupEntity：存储群组基本信息
 * GroupMemberEntity：存储群成员关系（中间表）
 * 
 * 两个 Mapper 配合使用：
 * - ChatGroupMapper 操作群组信息
 * - GroupMemberMapper 操作成员关系
 * 
 * Service 层负责协调两个 Mapper 的操作。
 */
@Mapper
public interface ChatGroupMapper extends BaseMapper<ChatGroupEntity> {
    
    /**
     * 继承 BaseMapper 后，自动拥有以下方法（不用写！）：
     * 
     * // 增
     * int insert(ChatGroupEntity entity);              // 创建群组
     * 
     * // 删
     * int deleteById(Serializable id);            // 删除群组
     * 
     * // 改
     * int updateById(ChatGroupEntity entity);          // 更新群组信息
     * 
     * // 查
     * ChatGroupEntity selectById(Serializable id);     // 查询群组
     * List<ChatGroupEntity> selectList();              // 查询所有群组
     * 
     * 注意：这些方法都是 MyBatis Plus 自动生成的！
     */
    
}