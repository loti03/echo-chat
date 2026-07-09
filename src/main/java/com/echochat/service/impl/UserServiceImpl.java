package com.echochat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.echochat.dto.LoginDTO;
import com.echochat.dto.RegisterDTO;
import com.echochat.entity.UserEntity;
import com.echochat.mapper.UserMapper;
import com.echochat.service.UserService;
import com.echochat.util.JwtUtil;
import com.echochat.vo.LoginResultVO;
import com.echochat.vo.UserVO;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 用户服务实现类
 * 
 * ===========================================
 * 【老师讲解】为什么使用 @Service 注解？
 * ===========================================
 * @Service 注解告诉 Spring：
 * 1. 这是一个服务类，需要被 Spring 管理
 * 2. Spring 启动时会创建这个类的实例
 * 3. 把实例放入 Spring 容器
 * 4. 其他组件可以通过 @Autowired 或构造器注入使用它
 * 
 * 如果没有 @Service：
 * - Spring 不认识这个类
 * - 无法通过依赖注入使用
 * - 报错：Could not autowire. No beans of 'UserService' type found.
 * 
 * ===========================================
 * 【老师讲解】为什么使用构造器注入？
 * ===========================================
 * 构造器注入（Constructor Injection）是推荐的依赖注入方式：
 * 
 * ✅ 优点：
 * 1. 强制依赖：类创建时必须传入依赖，防止空指针异常
 * 2. 不可变：依赖是 final 的，线程安全
 * 3. 易于测试：可以手动传入 Mock 对象
 * 4. 代码清晰：一眼就能看到类的所有依赖
 * 
 * ❌ 字段注入（不推荐）：
 * @Autowired
 * private UserMapper userMapper;  // 依赖不明显，可能为空
 * 
 * ✅ 构造器注入（推荐）：
 * private final UserMapper userMapper;
 * 
 * public UserServiceImpl(UserMapper userMapper) {
 *     this.userMapper = userMapper;
 * }
 * 
 * ===========================================
 * 【老师讲解】接口和实现类的关系
 * ===========================================
 * UserService（接口）：定义方法签名
 * UserServiceImpl（实现类）：实现接口的方法
 * 
 * Controller 依赖接口，不依赖具体实现：
 * @Autowired
 * private UserService userService;  // 注入接口
 * 
 * Spring 自动注入实现类：
 * userService 实际指向的是 UserServiceImpl 的实例
 * 
 * ===========================================
 * 【老师讲解】为什么暂时不实现业务方法？
 * ===========================================
 * 当前阶段先建立完整的项目结构，后续再逐步实现业务逻辑。
 * 这样可以确保：
 * 1. 所有层都已创建（Entity → Mapper → Service）
 * 2. 依赖关系正确（Service 依赖 Mapper）
 * 3. 编译通过（所有类都能正确编译）
 * 4. 后续可以专注于实现业务逻辑
 */
@Service
public class UserServiceImpl implements UserService {

    /**
     * 用户数据访问层（Mapper）
     * 
     * ===========================================
     * 【老师讲解】为什么是 final？
     * ===========================================
     * - final 表示不可变，一旦赋值就不能改变
     * - 线程安全：多线程环境下不会被意外修改
     * - 依赖注入后不会改变，符合单一职责原则
     * 
     * ===========================================
     * 【老师讲解】为什么不使用 @Autowired？
     * ===========================================
     * Spring 4.3+ 支持构造器注入时自动装配，不需要 @Autowired。
     * 只要构造器只有一个，Spring 会自动注入依赖。
     * 
     * 如果有多个构造器，需要用 @Autowired 指定使用哪个。
     */
    private final UserMapper userMapper;

    /**
     * 密码加密器（BCryptPasswordEncoder）
     * 
     * ===========================================
     * 【老师讲解】为什么需要 PasswordEncoder？
     * ===========================================
     * - 密码不能明文存储，必须加密后再存入数据库
     * - PasswordEncoder 是 Spring Security 提供的密码加密接口
     * - BCryptPasswordEncoder 是其实现类，使用 BCrypt 算法
     * - 我们在 SecurityConfig 中注册了这个 Bean
     * 
     * ===========================================
     * 【老师讲解】BCryptPasswordEncoder 的核心方法
     * ===========================================
     * 1. encode(String rawPassword)：加密原始密码
     *    - 自动生成随机盐值
     *    - 返回加密后的密文（包含盐值和成本因子）
     *    - 每次加密同一个密码结果都不同
     * 
     * 2. matches(String rawPassword, String encodedPassword)：验证密码
     *    - 从密文中提取盐值和成本因子
     *    - 使用相同的参数重新计算哈希
     *    - 比较两个哈希值是否相等
     *    - 不需要解密！
     * 
     * ===========================================
     * 【老师讲解】为什么每次加密结果不同？
     * ===========================================
     * BCrypt 每次加密都会生成随机的盐值（Salt），并将盐值嵌入到加密结果中。
     * 格式：$2a$10$[盐值][哈希值]
     * 
     * 这样做的好处：
     * 1. 防止彩虹表攻击（无法预先计算）
     * 2. 即使两个用户密码相同，存储的密文也不同
     * 3. 增加暴力破解难度
     */
    private final PasswordEncoder passwordEncoder;

    /**
     * 构造器注入依赖
     * 
     * ===========================================
     * 【老师讲解】构造器的作用
     * ===========================================
     * 1. 接收 UserMapper 和 PasswordEncoder 依赖
     * 2. 赋值给 final 字段
     * 3. Spring 启动时自动调用此构造器
     * 
     * ===========================================
     * 【老师讲解】为什么推荐构造器注入？
     * ===========================================
     * 1. **强制依赖**：如果没有依赖，编译报错，不会运行时才发现
     * 2. **不可变**：final 字段，线程安全
     * 3. **易于测试**：测试时可以手动传入 Mock 对象
     * 4. **代码清晰**：一眼就能看到类的所有依赖
     * 
     * ===========================================
     * 【老师讲解】Spring 如何注入依赖？
     * ===========================================
     * 1. Spring 扫描到 @Service 注解
     * 2. Spring 发现构造器需要 UserMapper 和 PasswordEncoder
     * 3. Spring 在容器中查找这两个 Bean 的实例
     * 4. UserMapper 有 @Mapper 注解，Spring 已经创建了代理对象
     * 5. PasswordEncoder 在 SecurityConfig 中通过 @Bean 注册
     * 6. Spring 把两个依赖传入构造器
     * 7. 创建 UserServiceImpl 的实例并放入容器
     * 
     * @param userMapper 用户数据访问层
     * @param passwordEncoder 密码加密器
     */
    public UserServiceImpl(UserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * 用户登录
     * 
     * ===========================================
     * 【老师讲解】完整的登录业务逻辑实现
     * ===========================================
     * 
     * 数据流向：
     * LoginDTO → UserEntity (查询) → UserVO (转换) → Controller
     * 
     * 步骤详解：
     * 1. 使用 LambdaQueryWrapper 根据 accountId 查询用户
     * 2. 判断用户是否存在，不存在则抛出异常
     * 3. 校验密码（当前使用明文比较，后续改为 BCrypt）
     * 4. 更新用户在线状态为在线（status = 1）
     * 5. 将 UserEntity 转换为 UserVO（隐藏敏感字段）
     * 6. 返回 UserVO
     * 
     * ===========================================
     * 【老师讲解】为什么使用 LambdaQueryWrapper？
     * ===========================================
     * BaseMapper 的 selectById() 只能根据主键 ID 查询。
     * 登录时用户输入的是账号（accountId），不是主键 ID，
     * 所以需要使用 LambdaQueryWrapper 构建查询条件。
     * 
     * LambdaQueryWrapper 的优点：
     * 1. 类型安全：使用方法引用，编译时检查字段名
     * 2. 代码清晰：queryWrapper.eq(UserEntity::getAccountId, accountId)
     * 3. 自动生成 SQL：WHERE account_id = ?
     * 
     * ===========================================
     * 【老师讲解】为什么在 Service 层做密码校验？
     * ===========================================
     * 密码校验是业务逻辑，不是数据库操作：
     * 1. Mapper 层只负责查询数据，不包含业务逻辑
     * 2. Service 层集中处理业务，便于复用和测试
     * 3. 遵循单一职责原则
     * 
     * ===========================================
     * 【老师讲解】为什么先明文比较？
     * ===========================================
     * 当前阶段先实现完整的登录流程，密码加密放在下一章节。
     * 这样可以先验证整个流程是否通畅。
     * 后续会改为 BCrypt.checkpw(password, user.getPassword())
     * 
     * ===========================================
     * 【老师讲解】Entity 到 VO 的转换
     * ===========================================
     * UserEntity 包含所有数据库字段，包括 password。
     * UserVO 只包含前端需要的字段，不包含敏感信息。
     * 
     * 转换过程：
     * 1. 创建 UserVO 对象
     * 2. 逐一复制非敏感字段
     * 3. 不复制 password 字段（安全）
     * 4. 对 accountId 进行脱敏处理（可选）
     * 
     * @param loginDTO 登录请求DTO（包含账号和密码）
     * @return 用户视图对象（不包含敏感信息）
     * @throws RuntimeException 用户不存在或密码错误时抛出
     */
    @Override
    public LoginResultVO login(LoginDTO loginDTO) {
        // 1. 获取登录参数
        // loginDTO 已经通过 @Valid 验证，accountId 和 password 非空
        String accountId = loginDTO.getAccountId();
        String password = loginDTO.getPassword();
        
        // 2. 根据 accountId 查询用户
        // 使用 LambdaQueryWrapper 构建查询条件
        // eq(UserEntity::getAccountId, accountId) 等价于 WHERE account_id = ?
        LambdaQueryWrapper<UserEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserEntity::getAccountId, accountId);
        
        // selectOne() 返回唯一匹配的记录
        // 如果有多个匹配，会抛出 TooManyResultsException
        // 因为 accountId 在数据库中是唯一的（unique key），所以只会有一条记录
        UserEntity user = userMapper.selectOne(queryWrapper);
        
        // 3. 判断用户是否存在
        if (user == null) {
            // 用户不存在，抛出异常
            // 后续会使用自定义异常类，当前使用 RuntimeException
            throw new RuntimeException("账号不存在");
        }
        
        // 4. 校验密码是否正确
        // ==========================================
        // 【关键步骤】使用 BCrypt 验证密码
        // ==========================================
        
        // 为什么不能直接使用 equals()？
        // - 数据库中存储的是加密后的密文（如 $2a$10$...）
        // - 用户输入的是明文密码（如 123456）
        // - equals() 比较的是字符串字面量，永远不相等
        
        // 为什么 matches() 可以？
        // - matches() 方法会从密文中提取盐值和成本因子
        // - 使用相同的参数对用户输入的明文重新计算哈希
        // - 比较两个哈希值是否相等
        // - 不需要解密！这是单向哈希的核心特性
        
        // passwordEncoder.matches() 做了什么？
        // 1. 从 user.getPassword()（密文）中提取盐值和成本因子
        // 2. 使用相同的盐值和成本因子对 password（明文）进行哈希计算
        // 3. 比较新计算的哈希值与存储的哈希值是否相等
        // 4. 返回 true（密码正确）或 false（密码错误）
        
        // 数据流向：
        // password（明文）→ passwordEncoder.matches() ← user.getPassword()（密文，来自数据库）
        // 比较结果 → true/false
        
        if (!passwordEncoder.matches(password, user.getPassword())) {
            // 密码错误，抛出异常
            throw new RuntimeException("密码错误");
        }
        
        // 5. 更新用户在线状态为在线
        // status = 1 表示在线
        user.setStatus(1);
        
        // 更新到数据库
        // updateById() 根据主键 ID 更新记录
        // MyBatis Plus 生成 SQL：UPDATE user SET status = ?, updated_at = ? WHERE id = ?
        userMapper.updateById(user);
        
        // 6. 将 UserEntity 转换为 UserVO
        // 手动复制字段，不包含 password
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
        userVO.setBackground(user.getBackground());
        
        // 7. 生成 JWT Token
        // ==========================================
        // 【关键步骤】登录成功后生成 JWT Token
        // ==========================================
        
        // JwtUtil.generateToken() 做了什么？
        // 1. 创建 JWT Builder
        // 2. 设置 Payload：userId（作为 subject）、nickname（作为 claim）
        // 3. 设置过期时间（24小时）
        // 4. 使用 HS256 算法和密钥签名
        // 5. 转换为字符串格式
        
        // 为什么需要生成 Token？
        // - 用户登录成功后，需要一个身份证明
        // - 后续请求需要携带 Token，服务器验证后才允许访问
        // - Token 包含用户 ID，服务器可以从中解析出当前用户
        // - 这是无状态认证的核心
        
        // 数据流向：
        // user.getId(), user.getNickname() → JwtUtil.generateToken() → token 字符串
        
        String token = JwtUtil.generateToken(user.getId(), user.getNickname());
        
        // 8. 返回 LoginResultVO（包含用户信息和 Token）
        // LoginResultVO 封装了 UserVO 和 Token，一次性返回给前端
        // 前端收到后：
        // - 保存 Token 到 localStorage/sessionStorage
        // - 使用 UserVO 显示用户信息
        // - 后续请求携带 Token 在 Authorization 头中
        
        return new LoginResultVO(userVO, token);
    }

    /**
     * 用户注册
     * 
     * ===========================================
     * 【老师讲解】完整的注册业务逻辑实现
     * ===========================================
     * 
     * 数据流向：
     * RegisterDTO → UserEntity (创建) → UserVO (转换) → Controller
     * 
     * 步骤详解：
     * 1. 校验两次密码输入是否一致
     * 2. 校验账号是否已存在（SELECT * FROM user WHERE account_id = ?）
     * 3. 校验邮箱是否已存在（SELECT * FROM user WHERE email = ?）
     * 4. 校验手机号是否已存在（SELECT * FROM user WHERE phone = ?）
     * 5. 创建 UserEntity 对象
     * 6. 设置默认字段（status=1, gender="other"）
     * 7. 保存到数据库（INSERT INTO user ...）
     * 8. 将 UserEntity 转换为 UserVO（隐藏密码）
     * 9. 返回 UserVO
     * 
     * ===========================================
     * 【老师讲解】为什么需要校验密码确认？
     * ===========================================
     * 防止用户输入错误。两次输入一致才能确保密码正确。
     * 用户可能在输入密码时打错，导致无法登录。
     * 
     * ===========================================
     * 【老师讲解】为什么需要校验三个字段的唯一性？
     * ===========================================
     * - account_id：登录凭证，必须唯一
     * - email：用于找回密码、接收通知，必须唯一
     * - phone：用于快捷登录、接收通知，必须唯一
     * 
     * 注意：这些校验是为了提供友好的错误提示。
     * 数据库层的唯一约束是最后防线！
     * 
     * ===========================================
     * 【老师讲解】为什么使用 LambdaQueryWrapper？
     * ===========================================
     * MyBatis Plus 的 selectOne() 方法：
     * - 用于查询单条记录
     * - 如果有多条匹配，抛出异常
     * - 如果没有匹配，返回 null
     * 
     * selectOne() + LambdaQueryWrapper 等价于：
     * SELECT * FROM user WHERE account_id = ? LIMIT 1
     * 
     * ===========================================
     * 【老师讲解】为什么返回 UserVO 而不是 UserEntity？
     * ===========================================
     * 1. 安全：UserVO 不包含 password 字段
     * 2. 隐私：可以对 phone 等敏感字段进行脱敏处理
     * 3. 简洁：只返回前端需要的字段
     * 
     * ===========================================
     * 【老师讲解】默认字段设置说明
     * ===========================================
     * - status = 1：新用户注册后默认在线
     * - gender = "other"：默认性别为"未知"
     * - echoId：后续章节实现自动生成
     * 
     * @param registerDTO 注册请求DTO（包含账号、密码、昵称、邮箱、手机号）
     * @return 用户视图对象（不包含敏感信息）
     * @throws RuntimeException 密码不一致、账号/邮箱/手机号已被注册时抛出
     */
    @Override
    public UserVO register(RegisterDTO registerDTO) {
        // ==========================================
        // 【步骤1】校验两次密码输入是否一致
        // ==========================================
        // registerDTO 已经通过 @Valid 验证，所有必填字段非空
        // 现在校验两次密码是否相同
        if (!registerDTO.getPassword().equals(registerDTO.getConfirmPassword())) {
            // 两次密码不一致，抛出异常
            throw new RuntimeException("两次密码输入不一致");
        }
        
        // ==========================================
        // 【步骤2】校验账号是否已存在
        // ==========================================
        // 使用 LambdaQueryWrapper 构建查询条件
        // eq(UserEntity::getAccountId, registerDTO.getAccountId()) 
        // 等价于 WHERE account_id = ?
        LambdaQueryWrapper<UserEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserEntity::getAccountId, registerDTO.getAccountId());
        
        // selectOne() 返回唯一匹配的记录
        // 如果有多个匹配（不应该发生，因为数据库有唯一约束），会抛出异常
        // 如果没有匹配，返回 null
        UserEntity existingByAccountId = userMapper.selectOne(queryWrapper);
        
        if (existingByAccountId != null) {
            // 账号已存在，抛出异常
            throw new RuntimeException("账号已被注册");
        }
        
        // ==========================================
        // 【步骤3】校验邮箱是否已存在（可选字段，可能为空）
        // ==========================================
        // 只有邮箱不为空时才进行校验
        if (registerDTO.getEmail() != null && !registerDTO.getEmail().isEmpty()) {
            // 清空查询条件，重新设置
            queryWrapper.clear();
            queryWrapper.eq(UserEntity::getEmail, registerDTO.getEmail());
            
            UserEntity existingByEmail = userMapper.selectOne(queryWrapper);
            
            if (existingByEmail != null) {
                // 邮箱已存在，抛出异常
                throw new RuntimeException("邮箱已被注册");
            }
        }
        
        // ==========================================
        // 【步骤4】校验手机号是否已存在（可选字段，可能为空）
        // ==========================================
        // 只有手机号不为空时才进行校验
        if (registerDTO.getPhone() != null && !registerDTO.getPhone().isEmpty()) {
            // 清空查询条件，重新设置
            queryWrapper.clear();
            queryWrapper.eq(UserEntity::getPhone, registerDTO.getPhone());
            
            UserEntity existingByPhone = userMapper.selectOne(queryWrapper);
            
            if (existingByPhone != null) {
                // 手机号已存在，抛出异常
                throw new RuntimeException("手机号已被注册");
            }
        }
        
        // ==========================================
        // 【步骤5】创建 UserEntity 对象
        // ==========================================
        // 创建一个新的用户实体
        UserEntity user = new UserEntity();
        
        // 设置用户基本信息
        user.setAccountId(registerDTO.getAccountId());  // 账号
        
        // ==========================================
        // 【关键步骤】使用 BCrypt 加密密码
        // ==========================================
        // 为什么要加密？
        // 1. 防止数据库泄露时密码被明文获取
        // 2. 符合安全合规要求
        // 3. 即使 DBA 也无法知道用户密码
        
        // passwordEncoder.encode() 做了什么？
        // 1. 自动生成随机盐值（Salt）
        // 2. 使用 BCrypt 算法进行哈希计算
        // 3. 将盐值和成本因子嵌入到密文中
        // 4. 返回加密后的密文（格式：$2a$10$...）
        
        // 数据流向：
        // registerDTO.getPassword()（明文）→ passwordEncoder.encode() → user.setPassword()（密文）→ userMapper.insert() → 数据库
        
        String encodedPassword = passwordEncoder.encode(registerDTO.getPassword());
        user.setPassword(encodedPassword);              // 密码（BCrypt 加密后）
        
        user.setNickname(registerDTO.getNickname());    // 昵称
        
        // 设置可选信息
        user.setEmail(registerDTO.getEmail());          // 邮箱（可能为空）
        user.setPhone(registerDTO.getPhone());          // 手机号（可能为空）
        
        // 设置默认字段
        user.setStatus(1);                              // 在线状态：1=在线
        user.setGender("other");                        // 性别：默认"未知"
        user.setBio("");                                // 个人简介：默认空
        user.setAvatar(registerDTO.getAvatar() != null ? registerDTO.getAvatar() : "");  // 头像URL：使用注册时上传的头像或默认空
        
        // Echo ID 后续章节实现自动生成（当前暂时使用 accountId）
        user.setEchoId("echo_" + registerDTO.getAccountId());
        
        // ==========================================
        // 【步骤6】保存到数据库
        // ==========================================
        // insert() 是 BaseMapper 提供的方法
        // MyBatis Plus 自动生成 SQL：
        // INSERT INTO user (account_id, password, nickname, email, phone, 
        //                   status, gender, bio, avatar, echo_id)
        // VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        // 
        // 数据库自动生成：
        // - id：自增主键
        // - created_at：自动设置为当前时间
        // - updated_at：自动设置为当前时间
        userMapper.insert(user);
        
        // insert() 方法执行后，user 对象会被填充自增的 id
        // 这是 MyBatis Plus 的特性：通过反射设置主键值
        
        // ==========================================
        // 【步骤7】将 UserEntity 转换为 UserVO
        // ==========================================
        // 手动复制字段，不包含 password
        UserVO userVO = new UserVO();
        userVO.setId(user.getId());                      // 用户ID
        userVO.setAccountId(user.getAccountId());        // 账号
        userVO.setNickname(user.getNickname());          // 昵称
        userVO.setAvatar(user.getAvatar());              // 头像
        userVO.setBio(user.getBio());                    // 个人简介
        userVO.setEchoId(user.getEchoId());              // Echo ID
        userVO.setGender(user.getGender());              // 性别
        userVO.setBirthYear(user.getBirthYear());        // 出生年份
        userVO.setStatus(user.getStatus());              // 在线状态
        userVO.setBackground(user.getBackground());       // 背景图配置
        
        // ==========================================
        // 【步骤8】返回 UserVO
        // ==========================================
        return userVO;
    }

    /**
     * 根据 ID 查询用户
     * 
     * ===========================================
     * 【老师讲解】为什么这样实现？
     * ===========================================
     * 这是完整的业务流程实现：
     * 1. 调用 userMapper.selectById(id) 查询数据库
     * 2. 直接返回用户实体（密码已通过 @JsonIgnore 自动隐藏）
     * 
     * ===========================================
     * 【老师讲解】为什么隐藏密码？
     * ===========================================
     * - 密码是敏感信息，绝对不能返回给前端
     * - 即使是加密后的密码，也可能被暴力破解
     * - 前端不需要密码，只需要用户的公开信息
     * 
     * ===========================================
     * 【老师讲解】密码如何隐藏？
     * ===========================================
     * UserEntity 的 password 字段使用了 @JsonIgnore 注解。
     * 
     * @JsonIgnore 的作用：
     * - Jackson 在序列化 UserEntity 为 JSON 时，会自动忽略 password 字段
     * - 不需要手动设置 password = null
     * - 返回的 JSON 中不会包含 password 字段
     * 
     * 这样既安全又简洁！
     * 
     * ===========================================
     * 【老师讲解】selectById 的底层原理
     * ===========================================
     * userMapper 继承了 BaseMapper<UserEntity>，selectById(id) 是 BaseMapper 提供的方法。
     * 
     * MyBatis Plus 自动生成 SQL：
     * SELECT id, account_id, password, nickname, avatar, bio, phone, echo_id, gender, birth_year, status, created_at, updated_at 
     * FROM user 
     * WHERE id = ?
     * 
     * 参数：id = 传入的值
     * 
     * 查询结果会自动映射为 UserEntity 对象。
     * 
     * @param id 用户 ID
     * @return 用户实体（密码已通过 @JsonIgnore 自动隐藏）
     */
    @Override
    public UserEntity getUserById(Long id) {
        // 调用 Mapper 查询数据库
        // userMapper 继承了 BaseMapper<UserEntity>
        // selectById(id) 是 BaseMapper 提供的方法
        // MyBatis Plus 自动生成 SQL：SELECT * FROM user WHERE id = ?
        return userMapper.selectById(id);
    }

    @Override
    public UserEntity updateUser(UserEntity user) {
        if (user == null || user.getId() == null) {
            throw new RuntimeException("用户ID不能为空");
        }
        
        UserEntity existingUser = userMapper.selectById(user.getId());
        if (existingUser == null) {
            throw new RuntimeException("用户不存在");
        }
        
        if (user.getNickname() != null) {
            existingUser.setNickname(user.getNickname());
        }
        if (user.getBio() != null) {
            existingUser.setBio(user.getBio());
        }
        if (user.getAvatar() != null) {
            existingUser.setAvatar(user.getAvatar());
        }
        if (user.getGender() != null) {
            existingUser.setGender(user.getGender());
        }
        if (user.getBirthYear() != null) {
            existingUser.setBirthYear(user.getBirthYear());
        }
        if (user.getPhone() != null) {
            existingUser.setPhone(user.getPhone());
        }
        if (user.getEmail() != null) {
            existingUser.setEmail(user.getEmail());
        }
        
        userMapper.updateById(existingUser);
        return existingUser;
    }

    @Override
    public void updateStatus(Long userId, Integer status) {
        if (userId == null) {
            throw new RuntimeException("用户ID不能为空");
        }
        
        UserEntity user = userMapper.selectById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        
        user.setStatus(status);
        userMapper.updateById(user);
    }
}