package com.echochat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.echochat.entity.FriendEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 好友关系数据访问层（Mapper）
 * 
 * ===========================================
 * 【老师讲解】为什么这个 Mapper 存在？
 * ===========================================
 * 用于操作好友关系数据，提供增删改查方法。
 * 
 * ===========================================
 * 【老师讲解】@Mapper 注解的作用
 * ===========================================
 * 告诉 Spring 这是一个 Mapper，自动创建代理对象并注入到容器。
 * 
 * ===========================================
 * 【老师讲解】为什么继承 BaseMapper<FriendEntity>？
 * ===========================================
 * 继承 BaseMapper 后，自动拥有所有 CRUD 方法：
 * - insert(FriendEntity entity)       // 添加好友
 * - deleteById(Serializable id)       // 删除好友
 * - updateById(FriendEntity entity)   // 更新备注、置顶等
 * - selectById(Serializable id)       // 查询好友关系
 * - selectList()                      // 查询所有好友
 * 
 * 泛型 <FriendEntity> 告诉 BaseMapper 操作的是好友数据。
 * 
 * ===========================================
 * 【老师讲解】Mapper 和 Entity 的关系
 * ===========================================
 * FriendEntity 定义了好友关系的数据结构（user_id, friend_id, remark, ...）
 * FriendMapper 提供操作这些数据的方法（增删改查）
 * 
 * ===========================================
 * 【老师讲解】什么时候会被使用？
 * ===========================================
 * 1. 查询好友列表时：
 *    FriendService 调用 friendMapper.selectList(queryWrapper)
 *    
 * 2. 添加好友时：
 *    FriendService 调用 friendMapper.insert(friendEntity)
 *    
 * 3. 更新备注时：
 *    FriendService 调用 friendMapper.updateById(friendEntity)
 *    
 * 4. 删除好友时：
 *    FriendService 调用 friendMapper.deleteById(id)
 * 
 * ===========================================
 * 【老师讲解】为什么不编写 SQL？
 * ===========================================
 * BaseMapper 已经提供了所有常用的 CRUD 方法，
 * MyBatis Plus 会根据 FriendEntity 的注解自动生成 SQL，
 * 不需要自己写。
 * 
 * ===========================================
 * 【老师讲解】为什么不能写业务逻辑？
 * ===========================================
 * Mapper 的职责：只负责访问数据库，不写业务逻辑。
 * 
 * ❌ 错误示范：
 * // 判断是否已经是好友（业务逻辑不应该写在 Mapper）
 * if (friendMapper.selectById(id) != null) {
 *     return "已经是好友";
 * }
 * 
 * ✅ 正确示范：
 * FriendEntity friend = friendMapper.selectById(id);
 * // 业务逻辑在 Service 层判断
 * 
 * 原因：
 * 1. Mapper 层应该保持简单，只做数据访问
 * 2. 业务逻辑放在 Service 层，便于复用和测试
 * 3. 遵循单一职责原则
 */
@Mapper
public interface FriendMapper extends BaseMapper<FriendEntity> {
    
    /**
     * 继承 BaseMapper 后，自动拥有以下方法（不用写！）：
     * 
     * // 增
     * int insert(FriendEntity entity);              // 添加好友关系
     * 
     * // 删
     * int deleteById(Serializable id);            // 根据 ID 删除好友
     * 
     * // 改
     * int updateById(FriendEntity entity);          // 更新备注、置顶、免打扰等
     * 
     * // 查
     * FriendEntity selectById(Serializable id);     // 查询好友关系
     * List<FriendEntity> selectList();              // 查询所有好友
     * 
     * 注意：这些方法都是 MyBatis Plus 自动生成的！
     */
    
}