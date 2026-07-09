package com.echochat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.echochat.entity.FriendRequestEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 好友请求数据访问层（Mapper）
 * 
 * ===========================================
 * 【老师讲解】为什么这个 Mapper 存在？
 * ===========================================
 * 用于操作好友请求数据，提供增删改查方法。
 * 
 * ===========================================
 * 【老师讲解】@Mapper 注解的作用
 * ===========================================
 * 告诉 Spring 这是一个 Mapper，自动创建代理对象并注入到容器。
 * 
 * ===========================================
 * 【老师讲解】为什么继承 BaseMapper<FriendRequestEntity>？
 * ===========================================
 * 继承 BaseMapper 后，自动拥有所有 CRUD 方法：
 * - insert(FriendRequestEntity entity)       // 发送好友请求
 * - deleteById(Serializable id)              // 删除请求
 * - updateById(FriendRequestEntity entity)   // 更新请求状态（同意/拒绝）
 * - selectById(Serializable id)              // 查询请求详情
 * - selectList()                             // 查询所有请求
 * 
 * 泛型 <FriendRequestEntity> 告诉 BaseMapper 操作的是好友请求数据。
 * 
 * ===========================================
 * 【老师讲解】Mapper 和 Entity 的关系
 * ===========================================
 * FriendRequestEntity 定义了好友请求的数据结构（sender_id, receiver_id, status, ...）
 * FriendRequestMapper 提供操作这些数据的方法（增删改查）
 * 
 * ===========================================
 * 【老师讲解】什么时候会被使用？
 * ===========================================
 * 1. 发送好友请求时：
 *    FriendRequestService 调用 friendRequestMapper.insert(requestEntity)
 *    
 * 2. 查询待处理请求时：
 *    FriendRequestService 调用 friendRequestMapper.selectList(queryWrapper)
 *    
 * 3. 同意/拒绝请求时：
 *    FriendRequestService 调用 friendRequestMapper.updateById(requestEntity)
 *    
 * 4. 删除请求时：
 *    FriendRequestService 调用 friendRequestMapper.deleteById(id)
 * 
 * ===========================================
 * 【老师讲解】为什么不编写 SQL？
 * ===========================================
 * BaseMapper 已经提供了所有常用的 CRUD 方法，
 * MyBatis Plus 会根据 FriendRequestEntity 的注解自动生成 SQL，
 * 不需要自己写。
 * 
 * ===========================================
 * 【老师讲解】为什么不能写业务逻辑？
 * ===========================================
 * Mapper 的职责：只负责访问数据库，不写业务逻辑。
 * 
 * ❌ 错误示范：
 * // 判断是否已经存在请求（业务逻辑不应该写在 Mapper）
 * if (friendRequestMapper.selectByCondition(...) != null) {
 *     return "已经发送过请求";
 * }
 * 
 * ✅ 正确示范：
 * FriendRequestEntity request = friendRequestMapper.selectById(id);
 * // 业务逻辑在 Service 层判断
 * 
 * 原因：
 * 1. Mapper 层应该保持简单，只做数据访问
 * 2. 业务逻辑放在 Service 层，便于复用和测试
 * 3. 遵循单一职责原则
 */
@Mapper
public interface FriendRequestMapper extends BaseMapper<FriendRequestEntity> {
    
    /**
     * 继承 BaseMapper 后，自动拥有以下方法（不用写！）：
     * 
     * // 增
     * int insert(FriendRequestEntity entity);              // 发送好友请求
     * 
     * // 删
     * int deleteById(Serializable id);            // 删除请求
     * 
     * // 改
     * int updateById(FriendRequestEntity entity);          // 更新请求状态
     * 
     * // 查
     * FriendRequestEntity selectById(Serializable id);     // 查询请求详情
     * List<FriendRequestEntity> selectList();              // 查询所有请求
     * 
     * 注意：这些方法都是 MyBatis Plus 自动生成的！
     */
    
}