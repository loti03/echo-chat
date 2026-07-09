package com.echochat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.echochat.entity.UserEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户数据访问层（Mapper）
 * 
 * ===========================================
 * 【老师讲解】Mapper 是什么？
 * ===========================================
 * Mapper 是一个数据访问接口，负责执行数据库操作。
 * 
 * 就像一个"数据库操作助手"：
 * - 你告诉它"查 ID=1 的用户"
 * - 它自动生成 SQL：SELECT * FROM user WHERE id = 1
 * - 它执行查询，返回 UserEntity 对象
 * 
 * ===========================================
 * 【老师讲解】为什么是 interface 而不是 class？
 * ===========================================
 * 1. interface 让 MyBatis Plus 自动生成实现类
 * 2. 不需要手写所有 CRUD 方法，继承 BaseMapper 就有了
 * 3. 灵活性高，可以随时添加自定义方法
 * 
 * 如果是 class，需要写：
 * - insert() 方法
 * - deleteById() 方法
 * - updateById() 方法
 * - selectById() 方法
 * - ... 至少 20 个方法，每个方法都要写 SQL！
 * 
 * 用 interface，MyBatis Plus 自动生成这些方法。
 * 
 * ===========================================
 * 【老师讲解】@Mapper 注解的作用
 * ===========================================
 * 1. 告诉 Spring："这是一个 Mapper，请帮我管理它"
 * 2. Spring 启动时，扫描到 @Mapper，自动创建代理对象
 * 3. 把代理对象放入 Spring 容器
 * 4. 其他组件通过 @Autowired 可以使用它
 * 
 * 如果没有 @Mapper：
 * - Spring 不认识这个接口
 * - 无法使用 @Autowired 注入
 * - 报错：Could not autowire. No beans of 'UserMapper' type found.
 * 
 * ===========================================
 * 【老师讲解】为什么继承 BaseMapper<UserEntity>？
 * ===========================================
 * BaseMapper 是 MyBatis Plus 提供的基础接口，已经实现了常用方法：
 * - insert(T entity)          // 插入
 * - deleteById(Serializable id)// 删除
 * - updateById(T entity)      // 更新
 * - selectById(Serializable id)// 查询单个
 * - selectList()              // 查询列表
 * - ... 还有 20+ 个方法
 * 
 * 泛型 <UserEntity> 的作用：
 * - 告诉 BaseMapper：这个 Mapper 操作的是 UserEntity
 * - BaseMapper 会根据 UserEntity 的注解生成 SQL
 * 
 * 例如：
 * userMapper.insert(userEntity);
 * 
 * MyBatis Plus 看到泛型是 UserEntity：
 * 1. 读取 @TableName("user")，知道表名是 user
 * 2. 读取 @TableField("nickname")，知道字段是 nickname
 * 3. 自动生成 SQL：INSERT INTO user (nickname, password, ...) VALUES (?, ?, ...)
 * 
 * ===========================================
 * 【老师讲解】Mapper 和 Entity 的关系
 * ===========================================
 * Entity 定义数据结构（有哪些字段）
 * Mapper 提供操作方法（增删改查）
 * 
 * 例如：
 * Entity 说："我有 id, nickname, password 字段"
 * Mapper 说："我可以插入、查询、更新这些字段"
 * 
 * ===========================================
 * 【老师讲解】什么时候会被使用？
 * ===========================================
 * 1. 用户登录时：
 *    UserService 调用 userMapper.selectById(userId)
 *    
 * 2. 用户注册时：
 *    UserService 调用 userMapper.insert(userEntity)
 *    
 * 3. 更新头像时：
 *    UserService 调用 userMapper.updateById(userEntity)
 *    
 * 4. 搜索用户时：
 *    UserService 调用 userMapper.selectList(queryWrapper)
 * 
 * ===========================================
 * 【老师讲解】数据流动图
 * ===========================================
 * 浏览器发送请求
 *       ↓
 *   Controller（接收请求）
 *       ↓
 *   Service（业务逻辑处理）
 *       ↓ 调用
 *   UserMapper（访问数据库）
 *       ↓ 生成 SQL
 *   MySQL（执行查询）
 *       ↓ 返回结果
 *   UserMapper（转换成 UserEntity）
 *       ↓ 返回对象
 *   Service（继续业务处理）
 *       ↓
 *   Controller（返回响应）
 *       ↓
 *   浏览器（显示数据）
 * 
 * ===========================================
 * 【老师讲解】为什么不编写 SQL？
 * ===========================================
 * 因为继承了 BaseMapper，MyBatis Plus 自动生成 SQL！
 * 
 * 如果自己写 SQL：
 * @Select("SELECT * FROM user WHERE id = #{id}")
 * UserEntity selectById(Long id);
 * 
 * 但 BaseMapper 已经提供了这个方法，不需要重复写！
 * 
 * 只有复杂查询才需要自定义 SQL，BaseMapper 满足 90% 的需求。
 * 
 * ===========================================
 * 【老师讲解】为什么不能写业务逻辑？
 * ===========================================
 * Mapper 的职责：只负责访问数据库
 * 
 * ❌ 错误示范（在 Mapper 里写业务逻辑）：
 * // 这个不应该写在 Mapper 里！
 * if (user.getPassword().equals(inputPassword)) {
 *     return user;
 * }
 * 
 * ✅ 正确示范（Mapper 只返回数据，业务逻辑在 Service）：
 * UserEntity user = userMapper.selectById(id);
 * // Service 层判断密码是否正确
 * 
 * 原因：
 * 1. Mapper 层应该保持简单，只做数据访问
 * 2. 业务逻辑放在 Service 层，便于复用和测试
 * 3. 遵循单一职责原则（Single Responsibility Principle）
 * 
 * ===========================================
 * 【老师讲解】泛型 <UserEntity> 的作用
 * ===========================================
 * 告诉 BaseMapper 操作的是 UserEntity 对象。
 * 
 * 具体作用：
 * 1. 生成 SQL 时，读取 UserEntity 的注解（@TableName, @TableField）
 * 2. 查询时，把 ResultSet 映射成 UserEntity 对象
 * 3. 编译时类型检查，防止传错对象
 * 
 * 例如：
 * UserMapper mapper = ...;
 * mapper.selectById(1L);  // 返回类型是 UserEntity
 * 
 * 如果是其他 Mapper：
 * FriendMapper mapper2 = ...;
 * mapper2.selectById(1L);  // 返回类型是 FriendEntity
 * 
 * 泛型让类型安全，避免运行时类型转换错误。
 */
@Mapper
public interface UserMapper extends BaseMapper<UserEntity> {
    
    /**
     * 继承 BaseMapper 后，自动拥有以下方法（不用写！）：
     * 
     * // 增
     * int insert(UserEntity entity);              // 插入一条记录
     * 
     * // 删
     * int deleteById(Serializable id);            // 根据 ID 删除
     * int deleteByMap(Map<String, Object> map);   // 根据 map 删除
     * int delete(Wrapper<UserEntity> wrapper);    // 根据条件删除
     * 
     * // 改
     * int updateById(UserEntity entity);          // 根据 ID 更新
     * int update(UserEntity entity, Wrapper<UserEntity> wrapper); // 根据条件更新
     * 
     * // 查
     * UserEntity selectById(Serializable id);     // 根据 ID 查询
     * List<UserEntity> selectList(Wrapper<UserEntity> wrapper);    // 根据条件查询列表
     * List<UserEntity> selectList();              // 查询所有
     * long selectCount(Wrapper<UserEntity> wrapper);               // 根据条件查询数量
     * 
     * 注意：这些方法都是 MyBatis Plus 自动生成的，不需要自己写！
     */
    
}