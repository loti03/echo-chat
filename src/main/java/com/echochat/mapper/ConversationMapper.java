package com.echochat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.echochat.entity.ConversationEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 会话数据访问层（Mapper）
 * 
 * ===========================================
 * 【老师讲解】为什么这个 Mapper 存在？
 * ===========================================
 * 用于操作会话数据，提供增删改查方法。
 * 
 * ===========================================
 * 【老师讲解】@Mapper 注解的作用
 * ===========================================
 * 告诉 Spring 这是一个 Mapper，自动创建代理对象并注入到容器。
 * 
 * ===========================================
 * 【老师讲解】为什么继承 BaseMapper<ConversationEntity>？
 * ===========================================
 * 继承 BaseMapper 后，自动拥有所有 CRUD 方法：
 * - insert(ConversationEntity entity)     // 创建会话
 * - deleteById(Serializable id)           // 删除会话
 * - updateById(ConversationEntity entity) // 更新会话（最后消息、未读数）
 * - selectById(Serializable id)           // 查询会话
 * - selectList()                          // 查询会话列表
 * 
 * 泛型 <ConversationEntity> 告诉 BaseMapper 操作的是会话数据。
 * 
 * ===========================================
 * 【老师讲解】Mapper 和 Entity 的关系
 * ===========================================
 * ConversationEntity 定义了会话的数据结构（user_id, target_id, last_msg_id, ...）
 * ConversationMapper 提供操作这些数据的方法（增删改查）
 * 
 * ===========================================
 * 【老师讲解】什么时候会被使用？
 * ===========================================
 * 1. 首次打开会话时：
 *    MessageService 调用 conversationMapper.insert(conversationEntity)
 *    
 * 2. 发送新消息时：
 *    MessageService 调用 conversationMapper.updateById(conversationEntity)
 *    
 * 3. 查询会话列表时：
 *    MessageService 调用 conversationMapper.selectList(queryWrapper)
 *    
 * 4. 打开会话时（清零未读数）：
 *    MessageService 调用 conversationMapper.updateById(conversationEntity)
 * 
 * ===========================================
 * 【老师讲解】为什么不编写 SQL？
 * ===========================================
 * BaseMapper 已经提供了所有常用的 CRUD 方法，
 * MyBatis Plus 会根据 ConversationEntity 的注解自动生成 SQL，
 * 不需要自己写。
 * 
 * ===========================================
 * 【老师讲解】为什么不能写业务逻辑？
 * ===========================================
 * Mapper 的职责：只负责访问数据库，不写业务逻辑。
 * 
 * ❌ 错误示范：
 * // 判断是否需要增加未读数（业务逻辑不应该写在 Mapper）
 * if (entity.getTargetType() == 0) {
 *     entity.setUnreadCount(entity.getUnreadCount() + 1);
 * }
 * 
 * ✅ 正确示范：
 * ConversationEntity conversation = conversationMapper.selectById(id);
 * // 业务逻辑在 Service 层判断和更新
 * 
 * 原因：
 * 1. Mapper 层应该保持简单，只做数据访问
 * 2. 业务逻辑放在 Service 层，便于复用和测试
 * 3. 遵循单一职责原则
 * 
 * ===========================================
 * 【老师讲解】会话表的优化作用
 * ===========================================
 * ConversationEntity 是一个优化表，不直接操作 Message 表：
 * 
 * 查询会话列表：
 * ❌ 慢：SELECT * FROM message GROUP BY receiver_id ORDER BY created_at DESC LIMIT 10
 * ✅ 快：SELECT * FROM conversation WHERE user_id = ? ORDER BY updated_at DESC
 * 
 * Mapper 只提供基础方法，优化逻辑在 Service 层：
 * - Service 层负责更新 conversation 表
 * - Mapper 层只负责执行更新操作
 */
@Mapper
public interface ConversationMapper extends BaseMapper<ConversationEntity> {
    
    /**
     * 继承 BaseMapper 后，自动拥有以下方法（不用写！）：
     * 
     * // 增
     * int insert(ConversationEntity entity);              // 创建会话
     * 
     * // 删
     * int deleteById(Serializable id);            // 删除会话
     * 
     * // 改
     * int updateById(ConversationEntity entity);          // 更新会话
     * 
     * // 查
     * ConversationEntity selectById(Serializable id);     // 查询会话
     * List<ConversationEntity> selectList();              // 查询所有会话
     * 
     * 注意：这些方法都是 MyBatis Plus 自动生成的！
     */
    
}