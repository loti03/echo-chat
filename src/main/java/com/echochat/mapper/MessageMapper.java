package com.echochat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.echochat.entity.MessageEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 消息数据访问层（Mapper）
 * 
 * ===========================================
 * 【老师讲解】为什么这个 Mapper 存在？
 * ===========================================
 * 用于操作聊天消息数据，提供增删改查方法。
 * 
 * ===========================================
 * 【老师讲解】@Mapper 注解的作用
 * ===========================================
 * 告诉 Spring 这是一个 Mapper，自动创建代理对象并注入到容器。
 * 
 * ===========================================
 * 【老师讲解】为什么继承 BaseMapper<MessageEntity>？
 * ===========================================
 * 继承 BaseMapper 后，自动拥有所有 CRUD 方法：
 * - insert(MessageEntity entity)         // 发送消息
 * - deleteById(Serializable id)          // 删除消息
 * - updateById(MessageEntity entity)     // 更新消息（如标记已读）
 * - selectById(Serializable id)          // 查询单条消息
 * - selectList()                         // 查询消息列表
 * 
 * 泛型 <MessageEntity> 告诉 BaseMapper 操作的是消息数据。
 * 
 * ===========================================
 * 【老师讲解】Mapper 和 Entity 的关系
 * ===========================================
 * MessageEntity 定义了消息的数据结构（sender_id, receiver_id, content, ...）
 * MessageMapper 提供操作这些数据的方法（增删改查）
 * 
 * ===========================================
 * 【老师讲解】什么时候会被使用？
 * ===========================================
 * 1. 发送消息时：
 *    MessageService 调用 messageMapper.insert(messageEntity)
 *    
 * 2. 查询历史消息时：
 *    MessageService 调用 messageMapper.selectList(queryWrapper)
 *    
 * 3. 标记已读时：
 *    MessageService 调用 messageMapper.updateById(messageEntity)
 *    
 * 4. 删除消息时：
 *    MessageService 调用 messageMapper.deleteById(id)
 * 
 * ===========================================
 * 【老师讲解】为什么不编写 SQL？
 * ===========================================
 * BaseMapper 已经提供了所有常用的 CRUD 方法，
 * MyBatis Plus 会根据 MessageEntity 的注解自动生成 SQL，
 * 不需要自己写。
 * 
 * ===========================================
 * 【老师讲解】为什么不能写业务逻辑？
 * ===========================================
 * Mapper 的职责：只负责访问数据库，不写业务逻辑。
 * 
 * ❌ 错误示范：
 * // 判断消息是否发送给群组（业务逻辑不应该写在 Mapper）
 * if (entity.getReceiverType() == 1) {
 *     // ...
 * }
 * 
 * ✅ 正确示范：
 * MessageEntity message = messageMapper.selectById(id);
 * // 业务逻辑在 Service 层判断
 * 
 * 原因：
 * 1. Mapper 层应该保持简单，只做数据访问
 * 2. 业务逻辑放在 Service 层，便于复用和测试
 * 3. 遵循单一职责原则
 * 
 * ===========================================
 * 【老师讲解】消息系统的特殊性
 * ===========================================
 * 消息是高频写入场景，可能需要优化：
 * - 批量插入：使用 insertBatchSomeColumn
 * - 分页查询：使用 selectPage
 * - 索引优化：receiver_id, created_at 上建索引
 * 
 * 这些优化都在 Service 层实现，Mapper 只提供基础方法。
 */
@Mapper
public interface MessageMapper extends BaseMapper<MessageEntity> {
    
    /**
     * 继承 BaseMapper 后，自动拥有以下方法（不用写！）：
     * 
     * // 增
     * int insert(MessageEntity entity);              // 发送消息
     * 
     * // 删
     * int deleteById(Serializable id);            // 删除消息
     * 
     * // 改
     * int updateById(MessageEntity entity);          // 更新消息（如已读状态）
     * 
     * // 查
     * MessageEntity selectById(Serializable id);     // 查询单条消息
     * List<MessageEntity> selectList();              // 查询所有消息
     * 
     * 注意：这些方法都是 MyBatis Plus 自动生成的！
     */
    
}