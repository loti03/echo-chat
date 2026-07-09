package com.echochat.controller;

import com.echochat.common.Result;
import com.echochat.dto.LoginDTO;
import com.echochat.dto.RegisterDTO;
import com.echochat.dto.UpdateBackgroundDTO;
import com.echochat.dto.UpdateProfileDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.echochat.entity.UserEntity;
import com.echochat.service.FileUploadService;
import com.echochat.service.TokenBlacklistService;
import com.echochat.service.UserService;
import com.echochat.util.JwtUtil;
import com.echochat.vo.LoginResultVO;
import com.echochat.vo.UserVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;

/**
 * 用户控制器
 * 
 * ===========================================
 * 【老师讲解】为什么使用 @RestController？
 * ===========================================
 * @RestController 是 Spring Boot 提供的组合注解，等于 @Controller + @ResponseBody。
 * 
 * 作用：
 * 1. @Controller：告诉 Spring 这是一个控制器类，负责接收 HTTP 请求
 * 2. @ResponseBody：告诉 Spring 把方法返回的 Java 对象转换成 JSON 格式
 * 
 * 适用场景：
 * - 前后端分离项目（本项目）
 * - 提供 RESTful API 接口
 * 
 * 如果使用 @Controller：
 * - 默认返回视图（HTML 页面）
 * - 需要在每个方法上添加 @ResponseBody 才能返回 JSON
 * 
 * ===========================================
 * 【老师讲解】为什么使用 @RequestMapping("/user")？
 * ===========================================
 * @RequestMapping 设置了该 Controller 的统一访问路径前缀。
 * 
 * 效果：
 * - 该类中所有方法的 URL 都会自动加上 /user 前缀
 * - 例如：@PostMapping("/login") 实际访问路径是 POST /user/login
 * 
 * 好处：
 * 1. 代码清晰：一眼就能看出这是用户相关的接口
 * 2. 便于管理：所有用户接口都在 /user 路径下
 * 3. 易于扩展：后续可以添加版本号，如 /v1/user
 * 
 * ===========================================
 * 【老师讲解】为什么使用构造器注入？
 * ===========================================
 * 构造器注入是推荐的依赖注入方式：
 * 1. 强制依赖：类创建时必须传入依赖，防止空指针异常
 * 2. 不可变：依赖是 final 的，线程安全
 * 3. 易于测试：可以手动传入 Mock 对象
 * 4. 代码清晰：一眼就能看到类的所有依赖
 * 
 * ===========================================
 * 【老师讲解】Controller 的职责
 * ===========================================
 * Controller 只负责：
 * 1. 接收 HTTP 请求
 * 2. 参数校验（后续实现）
 * 3. 调用 Service 处理业务
 * 4. 返回统一格式的响应（Result 对象）
 * 
 * Controller 不负责：
 * 1. 不直接操作数据库
 * 2. 不包含业务逻辑
 * 3. 不处理事务
 * 
 * ===========================================
 * 【老师讲解】接口设计说明
 * ===========================================
 * 本 Controller 负责以下用户相关接口：
 * 
 * 1. POST /user/login      - 用户登录
 * 2. POST /user/register   - 用户注册
 * 3. GET  /user/info/{id}  - 获取用户信息
 * 4. PUT  /user/profile    - 修改个人资料
 * 5. PUT  /user/status     - 更新在线状态
 * 
 * 暂时不实现具体逻辑，只预留接口位置。
 */
@RestController
@RequestMapping("/user")
public class UserController {

    /**
     * 用户服务层（Service）
     * 
     * ===========================================
     * 【老师讲解】为什么是 final？
     * ===========================================
     * - final 表示不可变，线程安全
     * - 依赖注入后不会改变，符合单一职责原则
     * 
     * ===========================================
     * 【老师讲解】为什么不使用 @Autowired？
     * ===========================================
     * Spring 4.3+ 支持构造器注入时自动装配，不需要 @Autowired。
     * 只要构造器只有一个，Spring 会自动注入依赖。
     */
    private final UserService userService;//用户服务层，负责用户相关的业务逻辑和数据库操作
    private final TokenBlacklistService tokenBlacklistService;//令牌黑名单服务，用于处理登录过期问题
    private final FileUploadService fileUploadService;//文件上传服务
    private final ObjectMapper objectMapper;

    public UserController(UserService userService, TokenBlacklistService tokenBlacklistService, FileUploadService fileUploadService, ObjectMapper objectMapper) {
        this.userService = userService;
        this.tokenBlacklistService = tokenBlacklistService;
        this.fileUploadService = fileUploadService;
        this.objectMapper = objectMapper;
    }

    /**
     * 用户登录接口（测试）
     * 
     * ===========================================
     * 【老师讲解】测试接口的目的
     * ===========================================
     * 此接口仅用于演示统一返回格式，不包含业务逻辑。
     * 
     * 实际的登录接口后续会实现，这里只是返回一个成功的 Result 对象，
     * 用于测试 Result 类是否正常工作。
     * 
     * 路径：POST /user/login/test
     * 
     * ===========================================
     * 【老师讲解】为什么返回 Result.success()？
     * ===========================================
     * Result.success() 返回一个成功的结果，包含：
     * - code: 200
     * - message: "success"
     * - data: null
     * 
     * Jackson 会自动将 Result 对象转换为 JSON：
     * {
     *   "code": 200,
     *   "message": "success",
     *   "data": null
     * }
     * 
     * ===========================================
     * 【老师讲解】为什么使用 @PostMapping？
     * ===========================================
     * @PostMapping 映射 POST 请求，适合提交数据的接口。
     * 
     * @return Result<Void> 成功结果
     */
    @PostMapping("/login/test")
    public Result<Void> loginTest() {
        // TODO: 后续实现登录接口
        // 当前仅测试统一返回格式
        return Result.success("登录接口测试成功");
    }

    /**
     * 用户登录接口
     * 
     * ===========================================
     * 【老师讲解】这是第一个完整的业务接口！
     * ===========================================
     * 完整调用链：
     * 浏览器 → JSON → LoginDTO → Controller → Service → Mapper → MySQL → Entity → VO → Result → JSON → 浏览器
     * 
     * ===========================================
     * 【老师讲解】为什么使用 @PostMapping？
     * ===========================================
     * @PostMapping 映射 POST 请求，适合提交数据的接口。
     * 登录是提交数据的操作，所以使用 POST。
     * 
     * ===========================================
     * 【老师讲解】@RequestBody 的作用
     * ===========================================
     * @RequestBody 告诉 Spring Boot：
     * 1. 从 HTTP 请求体中读取 JSON 数据
     * 2. 使用 Jackson 将 JSON 转换为 LoginDTO 对象
     * 3. 注入到方法参数中
     * 
     * 如果没有 @RequestBody：
     * - loginDTO 参数会是 null
     * - 前端发送的数据无法被接收
     * 
     * ===========================================
     * 【老师讲解】@Valid 的作用
     * ===========================================
     * @Valid 触发 Jakarta Bean Validation 校验：
     * 1. 检查 @NotBlank：accountId 和 password 不能为空
     * 2. 检查 @Size：账号长度 6-64，密码长度 6-32
     * 3. 如果校验失败，抛出 MethodArgumentNotValidException
     * 4. 全局异常处理器（GlobalExceptionHandler）会捕获并返回错误信息
     * 
     * ===========================================
     * 【老师讲解】为什么返回 Result<UserVO>？ Result在common文件夹下，有code、message、data三个字段
     * ===========================================
     * 1. Result：统一返回格式，包含 code、message、data
     * 2. UserVO：用户视图对象，不包含敏感信息（密码）
     * 3. 前端可以通过 code 判断成功/失败
     * 4. 通过 data 获取用户信息
     * 
     * ===========================================
     * 【老师讲解】Controller 的职责
     * ===========================================
     * Controller 只负责：
     * 1. 接收 HTTP 请求（@RequestBody LoginDTO）
     * 2. 参数校验（@Valid）
     * 3. 调用 Service 处理业务（userService.login(loginDTO)）
     * 4. 返回统一格式的响应（Result.success(userVO)）
     * 
     * Controller 不负责：
     * 1. 不直接操作数据库
     * 2. 不包含业务逻辑（密码校验、用户查询）
     * 3. 不处理事务
     * 
     * ===========================================
     * 【老师讲解】数据流向详解
     * ===========================================
     * 1. 前端发送 POST /user/login，请求体是 JSON
     * 2. Spring Boot 的 DispatcherServlet 路由到 UserController
     * 3. @PostMapping("/login") 匹配路径
     * 4. @RequestBody 将 JSON 转换为 LoginDTO 对象
     * 5. @Valid 触发参数校验
     * 6. 调用 userService.login(loginDTO)
     * 7. UserServiceImpl 使用 LambdaQueryWrapper 查询用户
     * 8. MyBatis Plus 生成 SQL：SELECT * FROM user WHERE account_id = ?
     * 9. MySQL 返回用户记录
     * 10. Service 校验密码、更新在线状态、转换为 UserVO
     * 11. Service 返回 UserVO 给 Controller
     * 12. Controller 返回 Result.success(userVO)
     * 13. Jackson 将 Result 序列化为 JSON
     * 14. 返回 JSON 给前端
     * 
     * @param loginDTO 登录请求DTO（包含账号和密码）
     * @return Result<UserVO> 包含用户信息的统一结果
     */
    @PostMapping("/login")
    public Result<LoginResultVO> login(@Valid @RequestBody LoginDTO loginDTO) {
        // Result在common文件夹下，有code、message、data三个字段
        // 1. 调用 Service 处理登录业务
        // Service 会：查询用户、校验密码、更新状态、转换为 VO、生成 Token
        LoginResultVO loginResult = userService.login(loginDTO);
        
        // 2. 返回成功结果
        // Result.success(loginResult) 创建一个成功的响应对象：
        // { "code": 200, "message": "success", "data": { "user": {...}, "token": "xxx" } }
        // 
        // 前端收到后：
        // - 保存 Token：localStorage.setItem("token", loginResult.getToken())
        // - 保存用户信息：localStorage.setItem("user", JSON.stringify(loginResult.getUser()))
        // - 后续请求：headers.append("Authorization", "Bearer " + token)
        return Result.success(loginResult);
    }

    /**
     * 用户注册接口（测试）
     * 
     * ===========================================
     * 【老师讲解】测试接口的目的
     * ===========================================
     * 此接口仅用于演示统一返回格式，不包含业务逻辑。
     * 
     * 路径：POST /user/register/test
     * 
     * @return Result<Void> 成功结果
     */
    @PostMapping("/register/test")
    public Result<Void> registerTest() {
        // TODO: 后续实现注册接口
        // 当前仅测试统一返回格式
        return Result.success("注册接口测试成功");
    }

    /**
     * 用户注册接口
     * 
     * ===========================================
     * 【老师讲解】这是完整的注册接口实现！
     * ===========================================
     * 完整调用链：
     * 浏览器 → JSON → RegisterDTO → Controller → Service → Mapper → MySQL → Entity → VO → Result → JSON → 浏览器
     * 
     * ===========================================
     * 【老师讲解】为什么使用 @PostMapping？
     * ===========================================
     * @PostMapping 映射 POST 请求，适合提交数据的接口。
     * 注册是创建新数据的操作，所以使用 POST。
     * 
     * ===========================================
     * 【老师讲解】@RequestBody 的作用
     * ===========================================
     * @RequestBody 告诉 Spring Boot：
     * 1. 从 HTTP 请求体中读取 JSON 数据
     * 2. 使用 Jackson 将 JSON 转换为 RegisterDTO 对象
     * 3. 注入到方法参数中
     * 
     * 如果没有 @RequestBody：
     * - registerDTO 参数会是 null
     * - 前端发送的数据无法被接收
     * 
     * ===========================================
     * 【老师讲解】@Valid 的作用
     * ===========================================
     * @Valid 触发 Jakarta Bean Validation 校验：
     * 1. 检查 @NotBlank：accountId、password、nickname 不能为空
     * 2. 检查 @Size：各字段长度限制
     * 3. 检查 @Pattern：accountId 必须是手机号或邮箱格式
     * 4. 检查 @Email：email 必须是邮箱格式（如果是邮箱）
     * 5. 如果校验失败，抛出 MethodArgumentNotValidException
     * 6. 全局异常处理器会捕获并返回错误信息
     * 
     * ===========================================
     * 【老师讲解】Controller 的职责
     * ===========================================
     * Controller 只负责：
     * 1. 接收 HTTP 请求（@RequestBody RegisterDTO）
     * 2. 参数校验（@Valid）
     * 3. 调用 Service 处理业务（userService.register(registerDTO)）
     * 4. 返回统一格式的响应（Result.success(userVO)）
     * 
     * Controller 不负责：
     * 1. 不直接操作数据库
     * 2. 不包含业务逻辑（唯一性校验、密码加密）
     * 3. 不处理事务
     * 
     * ===========================================
     * 【老师讲解】数据流向详解
     * ===========================================
     * 1. 前端发送 POST /user/register，请求体是 JSON
     *    {
     *      "accountId": "13800009999",
     *      "password": "123456",
     *      "confirmPassword": "123456",
     *      "nickname": "小明",
     *      "email": "xiaoming@example.com",
     *      "phone": "+86 138 0000 9999"
     *    }
     * 
     * 2. Spring Boot 的 DispatcherServlet 路由到 UserController
     * 3. @PostMapping("/register") 匹配路径
     * 4. @RequestBody 将 JSON 转换为 RegisterDTO 对象
     * 5. @Valid 触发参数校验
     * 6. 调用 userService.register(registerDTO)
     * 
     * 【Service 层处理】
     * 7. Service 校验两次密码是否一致
     * 8. Service 使用 LambdaQueryWrapper 查询 account_id 是否已存在
     * 9. Service 使用 LambdaQueryWrapper 查询 email 是否已存在
     * 10. Service 使用 LambdaQueryWrapper 查询 phone 是否已存在
     * 11. Service 创建 UserEntity，设置默认字段
     * 12. Service 调用 userMapper.insert(user)
     * 13. MyBatis Plus 生成 SQL：INSERT INTO user ...
     * 14. MySQL 返回成功，插入新用户记录
     * 15. Service 将 UserEntity 转换为 UserVO（不包含密码）
     * 16. Service 返回 UserVO 给 Controller
     * 
     * 【返回响应】
     * 17. Controller 返回 Result.success(userVO)
     * 18. Jackson 将 Result 序列化为 JSON
     * 19. 返回 JSON 给前端：
     *     {
     *       "code": 200,
     *       "message": "success",
     *       "data": {
     *         "id": 4,
     *         "accountId": "13800009999",
     *         "nickname": "小明",
     *         ...
     *       }
     *     }
     * 
     * ===========================================
     * 【老师讲解】与登录接口的区别
     * ===========================================
     * 登录（POST /user/login）：
     * - 操作：查询（SELECT）
     * - 逻辑：校验密码、更新状态
     * 
     * 注册（POST /user/register）：
     * - 操作：插入（INSERT）
     * - 逻辑：校验唯一性、设置默认值
     * 
     * ===========================================
     * 【老师讲解】为什么返回 Result<UserVO>？
     * ===========================================
     * 1. Result：统一返回格式，包含 code、message、data
     * 2. UserVO：用户视图对象，不包含敏感信息（密码）
     * 3. 前端可以通过 code 判断成功/失败
     * 4. 通过 data 获取新创建的用户信息
     * 
     * 为什么新用户信息需要返回给前端？
     * - 用户注册成功后，自动登录
     * - 前端需要保存用户信息到 localStorage
     * - 显示用户昵称、头像等信息
     * 
     * @param registerDTO 注册请求DTO（包含账号、密码、昵称、邮箱、手机号）
     * @return Result<UserVO> 包含新用户信息的统一结果
     */
    @PostMapping("/register")
    public Result<UserVO> register(@Valid @RequestBody RegisterDTO registerDTO) {
        // 1. 调用 Service 处理注册业务
        // Service 会：校验唯一性、创建用户、转换为 VO
        UserVO userVO = userService.register(registerDTO);
        
        // 2. 返回成功结果
        // Result.success(userVO) 创建一个成功的响应对象：
        // { "code": 200, "message": "success", "data": { ... } }
        return Result.success(userVO);
    }

    /**
     * 获取用户信息接口（测试）
     * 
     * ===========================================
     * 【老师讲解】测试接口的目的
     * ===========================================
     * 此接口仅用于演示统一返回格式，不包含业务逻辑。
     * 
     * 路径：GET /user/info/test
     * 
     * ===========================================
     * 【老师讲解】为什么使用 @GetMapping？
     * ===========================================
     * @GetMapping 映射 GET 请求，适合查询数据的接口。
     * 
     * @return Result<String> 包含测试数据
     */
    @GetMapping("/info/test")
    public Result<Void> getUserInfoTest() {
        // TODO: 后续实现获取用户信息接口
        // 当前仅测试统一返回格式
        return Result.success("用户信息测试数据");
    }

    /**
     * 根据 ID 查询用户接口（完整测试）
     * 
     * ===========================================
     * 【老师讲解】这是第一个完整的业务接口！
     * ===========================================
     * 完整调用链：
     * 浏览器 → Controller → Service → Mapper → MySQL → Mapper → Service → Controller → Result → JSON → 浏览器
     * 
     * ===========================================
     * 【老师讲解】为什么使用 GET？
     * ===========================================
     * 根据 RESTful 规范：
     * - GET：查询数据（幂等操作，不会改变服务器状态）
     * - POST：创建数据
     * - PUT：更新数据
     * - DELETE：删除数据
     * 
     * 查询用户是只读操作，不会改变数据库，所以用 GET。
     * 
     * ===========================================
     * 【老师讲解】为什么路径是 /test/{id}？
     * ===========================================
     * - /test：表示这是测试接口，后续会改成正式接口
     * - {id}：路径参数，用于接收用户 ID
     * - 使用路径参数而不是查询参数，更符合 RESTful 风格
     * 
     * ===========================================
     * 【老师讲解】@PathVariable 注解的作用
     * ===========================================
     * @PathVariable 用于从 URL 路径中提取参数。
     * 
     * 例如：
     * URL: GET /user/test/1
     * @PathVariable("id") Long id → id = 1
     * 
     * 如果没有 @PathVariable：
     * - 无法获取路径中的参数
     * - 方法参数 id 会是 null
     * 
     * ===========================================
     * 【老师讲解】返回类型为什么是 Result<UserEntity>？
     * ===========================================
     * - Result：统一返回格式
     * - <UserEntity>：泛型，指定 data 字段的类型是用户实体
     * - 这样前端可以直接获取用户的所有字段
     * 
     * ===========================================
     * 【老师讲解】为什么不直接返回 UserEntity？
     * ===========================================
     * 如果直接返回 UserEntity，前端收到的是：
     * {
     *   "id": 1,
     *   "nickname": "小明",
     *   ...
     * }
     * 
     * 没有 code 和 message，前端无法判断请求是否成功。
     * 
     * 使用 Result<UserEntity>，前端收到的是：
     * {
     *   "code": 200,
     *   "message": "success",
     *   "data": {
     *     "id": 1,
     *     "nickname": "小明",
     *     ...
     *   }
     * }
     * 
     * 前端可以通过 code 判断成功/失败。
     * 
     * ===========================================
     * 【老师讲解】为什么调用 userService.getUserById(id)？
     * ===========================================
     * Controller 的职责是：
     * 1. 接收请求
     * 2. 参数校验（后续实现）
     * 3. 调用 Service 处理业务
     * 4. 返回响应
     * 
     * Controller 不应该直接调用 Mapper，应该通过 Service 层。
     * 这样可以：
     * 1. 保持代码分层清晰
     * 2. 业务逻辑集中在 Service 层
     * 3. 便于后续添加业务逻辑（如权限校验）
     * 
     * ===========================================
     * 【老师讲解】完整流程
     * ===========================================
     * 1. 浏览器发送 GET /user/test/1
     * 2. DispatcherServlet 路由到 UserController
     * 3. @GetMapping("/test/{id}") 匹配路径
     * 4. @PathVariable("id") 提取 id = 1
     * 5. 调用 userService.getUserById(1)
     * 6. UserServiceImpl 调用 userMapper.selectById(1)
     * 7. MyBatis Plus 生成 SQL：SELECT * FROM user WHERE id = 1
     * 8. MySQL 执行查询，返回结果
     * 9. MyBatis 将结果映射为 UserEntity
     * 10. Service 将 password 设为 null
     * 11. Service 返回 UserEntity 给 Controller
     * 12. Controller 返回 Result.success(user)
     * 13. Jackson 将 Result 序列化为 JSON
     * 14. 返回 JSON 给浏览器
     * 
     * @param id 用户 ID
     * @return Result<UserEntity> 包含用户信息的统一结果
     */
    @GetMapping("/test/{id}")
    public Result<UserEntity> getUserTestById(@PathVariable("id") Long id) {
        // 1. 调用 Service 查询用户
        // Service 会调用 Mapper 查询数据库
        UserEntity user = userService.getUserById(id);
        
        // 2. 判断用户是否存在
        if (user == null) {
            // 用户不存在，返回错误
            return Result.error(404, "用户不存在");
        }
        
        // 3. 用户存在，返回成功结果
        return Result.success(user);
    }

    @GetMapping("/info/{id}")
    public Result<UserVO> getUserInfo(@PathVariable("id") Long id) {
        if (id == null) {
            throw new RuntimeException("用户ID不能为空");
        }
        
        UserEntity user = userService.getUserById(id);
        if (user == null) {
            return Result.error(404, "用户不存在");
        }
        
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
        
        return Result.success(userVO);
    }

    /**
     * 修改个人资料接口（测试）
     * 
     * ===========================================
     * 【老师讲解】测试接口的目的
     * ===========================================
     * 此接口仅用于演示统一返回格式，不包含业务逻辑。
     * 
     * 路径：PUT /user/profile/test
     * 
     * ===========================================
     * 【老师讲解】为什么使用 @PutMapping？
     * ===========================================
     * @PutMapping 映射 PUT 请求，适合更新数据的接口。
     * 
     * @return Result<Void> 成功结果
     */
    @PutMapping("/profile/test")
    public Result<Void> updateProfileTest() {
        // TODO: 后续实现修改个人资料接口
        // 当前仅测试统一返回格式
        return Result.success("修改个人资料测试成功");
    }

    @PutMapping("/profile")
    public Result<UserVO> updateProfile(@Valid @RequestBody UpdateProfileDTO updateProfileDTO, HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new RuntimeException("未登录，请先登录");
        }
        
        String token = authorization.substring(7);
        Long userId = JwtUtil.getUserIdFromToken(token);
        
        UserEntity user = new UserEntity();
        user.setId(userId);
        user.setNickname(updateProfileDTO.getNickname());
        user.setBio(updateProfileDTO.getBio());
        user.setAvatar(updateProfileDTO.getAvatar());
        user.setGender(updateProfileDTO.getGender());
        user.setBirthYear(updateProfileDTO.getBirthYear());
        user.setPhone(updateProfileDTO.getPhone());
        user.setEmail(updateProfileDTO.getEmail());
        
        UserEntity updatedUser = userService.updateUser(user);
        
        UserVO userVO = new UserVO();
        userVO.setId(updatedUser.getId());
        userVO.setAccountId(updatedUser.getAccountId());
        userVO.setNickname(updatedUser.getNickname());
        userVO.setAvatar(updatedUser.getAvatar());
        userVO.setBio(updatedUser.getBio());
        userVO.setEchoId(updatedUser.getEchoId());
        userVO.setGender(updatedUser.getGender());
        userVO.setBirthYear(updatedUser.getBirthYear());
        userVO.setStatus(updatedUser.getStatus());
        
        return Result.success(userVO);
    }

    /**
     * 更新背景图配置接口
     * 
     * ===========================================
     * 【老师讲解】为什么需要这个接口？
     * ===========================================
     * 用户在聊天页面可以自定义背景图，但刷新页面后背景图会恢复初始状态。
     * 这个接口用于将背景图配置保存到数据库，实现持久化存储。
     * 
     * ===========================================
     * 【老师讲解】数据流向
     * ===========================================
     * 前端选择背景图 → 调用此接口 → 后端更新数据库 → 返回成功
     * 页面刷新 → 获取用户信息接口 → 包含背景图配置 → 前端应用背景
     * 
     * ===========================================
     * 【老师讲解】背景图配置格式
     * ===========================================
     * 格式：{"type": "none"|"color"|"image", "value": "..."}
     * - type="none"：无背景
     * - type="color"：纯色背景，value为颜色值（如#F2F2F7）
     * - type="image"：图片背景，value为图片URL
     * 
     * 路径：PUT /user/background
     * 
     * @param background 背景图配置（JSON字符串）
     * @param request HTTP请求对象
     * @return Result<Void> 成功结果
     */
    @PutMapping("/background")
    public Result<Void> updateBackground(@RequestBody UpdateBackgroundDTO backgroundDTO, HttpServletRequest request) {
        System.out.println("========== 收到更新背景图请求 ==========");
        
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return Result.error(401, "未登录，请先登录");
        }
        
        String token = authorization.substring(7);
        Long userId = JwtUtil.getUserIdFromToken(token);
        
        try {
            // 使用 ObjectMapper 将 DTO 转换为 JSON 字符串存储
            String backgroundJson = objectMapper.writeValueAsString(backgroundDTO);
            
            UserEntity user = new UserEntity();
            user.setId(userId);
            user.setBackground(backgroundJson);
            userService.updateUser(user);
            
            System.out.println("背景图更新成功，用户ID: " + userId + ", 配置: " + backgroundJson);
            return Result.success("背景图更新成功");
        } catch (Exception e) {
            System.out.println("背景图更新失败: " + e.getMessage());
            e.printStackTrace();
            return Result.error(500, "背景图更新失败: " + e.getMessage());
        }
    }

    /**
     * 更新在线状态接口（测试）
     * 
     * ===========================================
     * 【老师讲解】测试接口的目的
     * ===========================================
     * 此接口仅用于演示统一返回格式，不包含业务逻辑。
     * 
     * 路径：PUT /user/status/test
     * 
     * @return Result<Void> 成功结果
     */
    @PutMapping("/status/test")
    public Result<Void> updateStatusTest() {
        // TODO: 后续实现更新在线状态接口
        // 当前仅测试统一返回格式
        return Result.success("更新在线状态测试成功");
    }

    @PutMapping("/status")
    public Result<Void> updateStatus(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new RuntimeException("未登录，请先登录");
        }
        
        String token = authorization.substring(7);
        Long userId = JwtUtil.getUserIdFromToken(token);
        
        userService.updateStatus(userId, 1);
        return Result.success("在线状态已更新");
    }

    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new RuntimeException("未登录，请先登录");
        }
        
        String token = authorization.substring(7);
        Long userId = JwtUtil.getUserIdFromToken(token);
        
        userService.updateStatus(userId, 0);
        
        tokenBlacklistService.addToBlacklist(token);
        
        return Result.success("退出登录成功");
    }

    @PostMapping("/avatar/upload")
    public Result<UserVO> uploadAvatar(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
        System.out.println("========== 收到头像上传请求 ==========");
        
        try {
            System.out.println("[步骤1] 检查文件");
            if (file == null) {
                System.out.println("错误: 文件对象为null");
                return Result.error(400, "文件对象为null");
            }
            if (file.isEmpty()) {
                System.out.println("错误: 文件内容为空");
                return Result.error(400, "文件内容为空");
            }
            
            String originalFilename = file.getOriginalFilename();
            if (originalFilename == null || originalFilename.isEmpty()) {
                System.out.println("错误: 文件名为空");
                return Result.error(400, "文件名为空");
            }
            
            System.out.println("文件名: " + originalFilename);
            System.out.println("文件大小: " + file.getSize() + " bytes");
            System.out.println("Content-Type: " + file.getContentType());
            
            System.out.println("[步骤2] 检查认证");
            String authorization = request.getHeader("Authorization");
            System.out.println("Authorization: " + (authorization != null ? authorization.substring(0, Math.min(30, authorization.length())) + "..." : "null"));
            
            if (authorization == null || !authorization.startsWith("Bearer ")) {
                System.out.println("错误: 未登录或Token格式错误");
                return Result.error(401, "未登录，请先登录");
            }

            String token = authorization.substring(7);
            System.out.println("Token长度: " + token.length());
            
            Long userId = null;
            try {
                userId = JwtUtil.getUserIdFromToken(token);
                System.out.println("用户ID: " + userId);
            } catch (Exception e) {
                System.out.println("错误: Token解析失败 - " + e.getMessage());
                e.printStackTrace();
                return Result.error(401, "Token无效，请重新登录");
            }
            
            if (userId == null) {
                System.out.println("错误: 用户ID为null");
                return Result.error(401, "用户ID无效");
            }
            
            System.out.println("[步骤3] 上传文件");
            String avatarUrl = null;
            try {
                avatarUrl = fileUploadService.uploadAvatar(file, userId);
                System.out.println("头像URL: " + avatarUrl);
            } catch (Exception e) {
                System.out.println("错误: 文件上传失败 - " + e.getMessage());
                e.printStackTrace();
                return Result.error(500, "文件上传失败: " + e.getMessage());
            }
            
            if (avatarUrl == null || avatarUrl.isEmpty()) {
                System.out.println("错误: 头像URL为空");
                return Result.error(500, "头像URL为空");
            }
            
            System.out.println("[步骤4] 更新数据库");
            UserEntity user = new UserEntity();
            user.setId(userId);
            user.setAvatar(avatarUrl);
            
            UserEntity updatedUser = null;
            try {
                updatedUser = userService.updateUser(user);
                System.out.println("更新后的头像: " + updatedUser.getAvatar());
            } catch (Exception e) {
                System.out.println("错误: 数据库更新失败 - " + e.getMessage());
                e.printStackTrace();
                return Result.error(500, "数据库更新失败: " + e.getMessage());
            }
            
            if (updatedUser == null) {
                System.out.println("错误: 更新用户返回null");
                return Result.error(500, "用户不存在");
            }
            
            System.out.println("[步骤5] 构建响应");
            UserVO userVO = new UserVO();
            userVO.setId(updatedUser.getId());
            userVO.setAccountId(updatedUser.getAccountId());
            userVO.setNickname(updatedUser.getNickname());
            userVO.setAvatar(updatedUser.getAvatar());
            userVO.setBio(updatedUser.getBio());
            userVO.setEchoId(updatedUser.getEchoId());
            userVO.setGender(updatedUser.getGender());
            userVO.setBirthYear(updatedUser.getBirthYear());
            userVO.setStatus(updatedUser.getStatus());

            System.out.println("========== 头像上传成功 ==========");
            return Result.success(userVO);
            
        } catch (Exception e) {
            System.out.println("========== 头像上传失败 ==========");
            System.out.println("异常类型: " + e.getClass().getName());
            System.out.println("异常消息: " + (e.getMessage() != null ? e.getMessage() : "null"));
            System.out.println("异常堆栈:");
            e.printStackTrace();
            
            String message = e.getMessage();
            if (message == null || message.isEmpty()) {
                message = "服务器内部错误";
            }
            
            return Result.error(500, message);
        }
    }

    @PostMapping("/avatar/test")
    public Result<Void> testUpload(@RequestParam("file") MultipartFile file) {
        try {
            System.out.println("========== 测试上传接口 ==========");
            System.out.println("文件对象: " + (file != null ? "非空" : "null"));
            System.out.println("文件名: " + (file != null && file.getOriginalFilename() != null ? file.getOriginalFilename() : "null"));
            System.out.println("文件大小: " + (file != null ? file.getSize() : "null"));
            System.out.println("Content-Type: " + (file != null ? file.getContentType() : "null"));
            System.out.println("文件是否为空: " + (file != null ? file.isEmpty() : "N/A"));
            
            if (file == null) {
                return Result.error(400, "文件对象为null");
            }
            
            if (file.isEmpty()) {
                return Result.error(400, "文件内容为空");
            }
            
            String originalFilename = file.getOriginalFilename();
            if (originalFilename == null) {
                return Result.error(400, "文件名为空");
            }
            
            String uploadDir = "uploads/test";
            File dir = new File(uploadDir);
            if (!dir.exists()) {
                dir.mkdirs();
            }
            
            String newFilename = System.currentTimeMillis() + "_" + originalFilename;
            File destFile = new File(dir, newFilename);
            file.transferTo(destFile);
            
            System.out.println("文件保存路径: " + destFile.getAbsolutePath());
            System.out.println("========== 测试上传成功 ==========");
            
            return Result.success("测试上传成功: " + originalFilename + ", 大小: " + file.getSize() + ", 保存路径: " + destFile.getAbsolutePath());
            
        } catch (Exception e) {
            System.out.println("========== 测试上传失败 ==========");
            System.out.println("异常类型: " + e.getClass().getName());
            System.out.println("异常消息: " + e.getMessage());
            e.printStackTrace();
            return Result.error(500, "测试上传失败: " + e.getMessage());
        }
    }

    /**
     * 注册时上传头像（不需要登录）
     * 
     * ===========================================
     * 【老师讲解】为什么需要这个接口？
     * ===========================================
     * 用户注册时需要上传头像，但此时用户还没有登录，
     * 无法使用需要认证的头像上传接口。
     * 
     * 这个接口用于注册流程中上传头像，返回头像URL，
     * 然后在注册请求中传递这个URL。
     * 
     * ===========================================
     * 【老师讲解】安全考虑
     * ===========================================
     * - 限制文件大小（10MB）
     * - 限制文件类型（仅支持图片格式）
     * - 使用随机文件名，防止路径遍历攻击
     * - 上传后需要在注册请求中使用，否则文件会占用空间
     * 
     * @param file 头像文件
     * @return 头像URL
     */
    @PostMapping("/avatar/upload/register")
    public Result<String> uploadAvatarForRegister(@RequestParam("file") MultipartFile file) {
        System.out.println("========== 收到注册头像上传请求 ==========");
        
        try {
            // 检查文件
            if (file == null) {
                return Result.error(400, "文件对象为null");
            }
            if (file.isEmpty()) {
                return Result.error(400, "文件内容为空");
            }
            
            String originalFilename = file.getOriginalFilename();
            if (originalFilename == null || originalFilename.isEmpty()) {
                return Result.error(400, "文件名为空");
            }
            
            // 调用文件上传服务
            String avatarUrl = fileUploadService.uploadAvatar(file, null);
            System.out.println("头像URL: " + avatarUrl);
            
            // 使用带数据和消息的方法，避免与 success(String message) 方法混淆
            return Result.success(avatarUrl, "success");
            
        } catch (Exception e) {
            System.out.println("注册头像上传失败: " + e.getMessage());
            e.printStackTrace();
            return Result.error(500, "头像上传失败: " + e.getMessage());
        }
    }
}