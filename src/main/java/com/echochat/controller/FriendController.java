package com.echochat.controller;

import java.util.List;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.echochat.common.Result;
import com.echochat.dto.AddFriendDTO;
import com.echochat.entity.FriendEntity;
import com.echochat.service.FriendService;
import com.echochat.util.JwtUtil;
import com.echochat.vo.FriendVO;
import com.echochat.vo.UserVO;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 好友控制器
 * 
 * ===========================================
 * 【老师讲解】接口设计说明
 * ===========================================
 * 本 Controller 负责以下好友相关接口：
 * 
 * 1. GET  /friend/list       - 获取好友列表
 * 2. GET  /friend/search     - 搜索好友
 * 3. POST /friend/add        - 添加好友
 * 4. DELETE /friend/{id}     - 删除好友
 * 5. PUT  /friend/remark     - 修改备注名
 * 6. PUT  /friend/pinned     - 设置置顶
 * 7. PUT  /friend/muted      - 设置免打扰
 * 8. PUT  /friend/alert      - 设置特别关注
 * 
 * ===========================================
 * 【老师讲解】为什么每个方法都返回 Result？
 * ===========================================
 * 为了统一返回格式，所有接口都返回 Result 对象。
 * 
 * 优点：
 * 1. 前端可以写通用的解析逻辑
 * 2. 代码清晰，易于维护
 * 3. 统一错误处理
 * 4. 符合团队协作规范
 */
@RestController
@RequestMapping("/friend")
public class FriendController {

    private final FriendService friendService;

    public FriendController(FriendService friendService) {
        this.friendService = friendService;
    }

    /**
     * 获取好友列表接口（测试）
     * 
     * ===========================================
     * 【老师讲解】测试接口的目的
     * ===========================================
     * 此接口仅用于演示统一返回格式，不包含业务逻辑。
     * 
     * 路径：GET /friend/list/test
     * 
     * @return Result<String> 包含测试数据
     */
    @GetMapping("/list/test")
    public Result<Void> getFriendListTest() {
        // TODO: 后续实现获取好友列表接口
        // 当前仅测试统一返回格式
        return Result.success("好友列表测试数据");
    }

    /**
     * 获取好友列表接口
     * 
     * ===========================================
     * 【老师讲解】这是完整的获取好友列表接口！
     * ===========================================
     * 
     * 完整调用链：
     * 浏览器 → Authorization Header → Controller → JwtUtil.parseToken() → Service → Mapper → MySQL → FriendVO → Result → JSON → 浏览器
     * 
     * ===========================================
     * 【老师讲解】为什么使用 GET 请求？
     * ===========================================
     * 获取好友列表是查询操作，不修改数据，符合 RESTful 规范：
     * - GET：查询数据（幂等操作）
     * - POST：创建数据
     * - PUT：更新数据
     * - DELETE：删除数据
     * 
     * ===========================================
     * 【老师讲解】HttpServletRequest 的作用
     * ===========================================
     * HttpServletRequest 是 Servlet API 提供的请求对象。
     * 
     * 在这里用于：
     * 1. 获取请求头中的 Authorization 字段
     * 2. 解析 JWT Token
     * 3. 提取当前用户 ID
     * 
     * ===========================================
     * 【老师讲解】如何从 Token 中获取用户 ID？
     * ===========================================
     * 1. 从请求头获取 Authorization: Bearer xxx
     * 2. 截取 Token 部分（去掉 "Bearer " 前缀）
     * 3. 使用 JwtUtil.getUserIdFromToken() 解析 Token
     * 4. 获取 userId（subject）
     * 
     * ===========================================
     * 【老师讲解】Controller 的职责
     * ===========================================
     * Controller 只负责：
     * 1. 接收 HTTP 请求
     * 2. 从 Token 中获取当前用户 ID
     * 3. 调用 Service 处理业务
     * 4. 返回统一格式的响应
     * 
     * Controller 不负责：
     * 1. 不直接操作数据库
     * 2. 不包含业务逻辑（查询逻辑在 Service 层）
     * 3. 不处理 Token 验证的细节
     * 
     * ===========================================
     * 【老师讲解】完整流程
     * ===========================================
     * 1. 前端发送 GET /friend/list
     * 2. 请求头携带 Authorization: Bearer xxx
     * 3. DispatcherServlet 路由到 FriendController
     * 4. @GetMapping("/list") 匹配路径
     * 5. 从 HttpServletRequest 获取 Authorization 头
     * 6. 截取 Token 字符串
     * 7. JwtUtil.getUserIdFromToken(token) 解析 Token，获取 userId
     * 8. 调用 friendService.getFriendList(userId)
     * 9. Service 查询好友关系表和用户表，组装 FriendVO
     * 10. Service 返回 FriendVO 列表
     * 11. Controller 返回 Result.success(friendVOs)
     * 12. Jackson 将 Result 序列化为 JSON
     * 13. 返回 JSON 给前端
     * 
     * ===========================================
     * 【老师讲解】为什么新注册用户返回空列表？
     * ===========================================
     * - 新注册用户没有添加任何好友
     * - friend 表中没有该用户的好友关系记录
     * - Service 返回空列表 []
     * - 前端显示"暂无好友"
     * 
     * @param request HTTP 请求对象（用于获取 Token）
     * @return Result<List<FriendVO>> 包含好友列表的统一结果
     */
    @GetMapping("/list")
    public Result<List<FriendVO>> getFriendList(HttpServletRequest request) {
        // 1. 从请求头获取 Authorization
        // Authorization 格式：Bearer xxx（空格分隔）
        String authorization = request.getHeader("Authorization");
        
        // 2. 验证 Token 是否存在且格式正确
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new RuntimeException("未登录，请先登录");
        }
        
        // 3. 截取 Token 部分（去掉 "Bearer " 前缀，共 7 个字符）
        String token = authorization.substring(7);
        
        // 4. 解析 Token，获取用户 ID
        // JwtUtil.getUserIdFromToken() 会验证签名和过期时间
        // 如果验证失败，会抛出异常
        Long userId = JwtUtil.getUserIdFromToken(token);
        
        // 5. 调用 Service 获取好友列表
        // Service 会：查询好友关系、查询用户信息、组装 FriendVO、排序
        List<FriendVO> friendVOs = friendService.getFriendList(userId);
        
        // 6. 返回成功结果
        // Result.success(friendVOs) 创建一个成功的响应对象：
        // { "code": 200, "message": "success", "data": [{...}, {...}] }
        return Result.success(friendVOs);
    }

    /**
     * 搜索好友接口（测试）
     * 
     * ===========================================
     * 【老师讲解】测试接口的目的
     * ===========================================
     * 此接口仅用于演示统一返回格式，不包含业务逻辑。
     * 
     * 路径：GET /friend/search/test
     * 
     * @return Result<String> 包含测试数据
     */
    @GetMapping("/search/test")
    public Result<Void> searchFriendTest() {
        // TODO: 后续实现搜索好友接口
        // 当前仅测试统一返回格式
        return Result.success("搜索好友测试数据");
    }

    /**
     * 搜索好友接口
     * 
     * ===========================================
     * 【老师讲解】这是完整的搜索好友接口实现！
     * ===========================================
     * 
     * 完整调用链：
     * 浏览器 → Authorization Header → Controller → JwtUtil.parseToken() → Service → Mapper → MySQL → UserVO → Result → JSON → 浏览器
     * 
     * ===========================================
     * 【老师讲解】为什么使用 GET 请求？
     * ===========================================
     * 搜索好友是查询操作，不修改数据，符合 RESTful 规范：
     * - GET：查询数据（幂等操作）
     * - POST：创建数据
     * - PUT：更新数据
     * - DELETE：删除数据
     * 
     * ===========================================
     * 【老师讲解】@RequestParam 的作用
     * ===========================================
     * @RequestParam 用于从 URL 查询参数中获取值。
     * 
     * 示例：
     * URL: GET /friend/search?keyword=Tom
     * @RequestParam("keyword") String keyword → keyword = "Tom"
     * 
     * 如果没有 @RequestParam：
     * - 无法获取 URL 中的参数
     * - keyword 参数会是 null
     * 
     * ===========================================
     * 【老师讲解】HttpServletRequest 的作用
     * ===========================================
     * HttpServletRequest 是 Servlet API 提供的请求对象。
     * 
     * 在这里用于：
     * 1. 获取请求头中的 Authorization 字段
     * 2. 解析 JWT Token
     * 3. 提取当前用户 ID
     * 
     * ===========================================
     * 【老师讲解】如何从 Token 中获取用户 ID？
     * ===========================================
     * 1. 从请求头获取 Authorization: Bearer xxx
     * 2. 截取 Token 部分（去掉 "Bearer " 前缀）
     * 3. 使用 JwtUtil.parseToken() 解析 Token
     * 4. 从 Claims 中获取 userId（subject）
     * 
     * 数据流向：
     * Request Header → Authorization: Bearer xxx → 截取 xxx → JwtUtil.parseToken(xxx) → userId
     * 
     * ===========================================
     * 【老师讲解】Controller 的职责
     * ===========================================
     * Controller 只负责：
     * 1. 接收 HTTP 请求
     * 2. 从 Token 中获取当前用户 ID
     * 3. 参数校验（关键词不能为空）
     * 4. 调用 Service 处理业务
     * 5. 返回统一格式的响应
     * 
     * Controller 不负责：
     * 1. 不直接操作数据库
     * 2. 不包含业务逻辑（搜索逻辑在 Service 层）
     * 3. 不处理 Token 验证的细节（工具类处理）
     * 
     * ===========================================
     * 【老师讲解】为什么需要验证 Token？
     * ===========================================
     * - 确保用户已登录
     * - 防止未授权访问
     * - 获取当前用户 ID（用于排除自己）
     * - 记录操作日志（谁搜索了谁）
     * 
     * ===========================================
     * 【老师讲解】完整流程
     * ===========================================
     * 1. 前端发送 GET /friend/search?keyword=Tom
     * 2. 请求头携带 Authorization: Bearer xxx
     * 3. DispatcherServlet 路由到 FriendController
     * 4. @GetMapping("/search") 匹配路径
     * 5. @RequestParam 获取 keyword = "Tom"
     * 6. 从 HttpServletRequest 获取 Authorization 头
     * 7. 截取 Token 字符串
     * 8. JwtUtil.parseToken(token) 解析 Token，获取 userId
     * 9. 调用 friendService.searchFriend(userId, keyword)
     * 10. Service 构建查询条件，执行数据库查询
     * 11. Service 将 UserEntity 转换为 UserVO
     * 12. Service 返回 UserVO 列表
     * 13. Controller 返回 Result.success(userVOList)
     * 14. Jackson 将 Result 序列化为 JSON
     * 15. 返回 JSON 给前端
     * 
     * @param keyword 搜索关键词（昵称、账号、Echo ID）
     * @param request HTTP 请求对象（用于获取 Token）
     * @return Result<List<UserVO>> 包含匹配用户列表的统一结果
     */
    @GetMapping("/search")
    public Result<List<UserVO>> searchFriend(@RequestParam("keyword") String keyword, HttpServletRequest request) {
        // 1. 从请求头获取 Authorization
        // Authorization 格式：Bearer xxx（空格分隔）
        String authorization = request.getHeader("Authorization");
        
        // 2. 验证 Token 是否存在
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            // Token 不存在或格式错误，抛出异常
            // 全局异常处理器会捕获并返回错误信息
            throw new RuntimeException("未登录，请先登录");
        }
        
        // 3. 截取 Token 部分（去掉 "Bearer " 前缀，共 7 个字符）
        String token = authorization.substring(7);
        
        // 4. 解析 Token，获取用户 ID
        // JwtUtil.parseToken() 会验证签名和过期时间
        // 如果验证失败，会抛出异常
        Long userId = JwtUtil.getUserIdFromToken(token);
        
        // 5. 参数校验：关键词不能为空
        if (keyword == null || keyword.trim().isEmpty()) {
            throw new RuntimeException("搜索关键词不能为空");
        }
        
        // 6. 调用 Service 处理搜索业务
        // Service 会：构建查询条件、执行数据库查询、转换为 VO、排除当前用户
        List<UserVO> userVOs = friendService.searchFriend(userId, keyword.trim());
        
        // 7. 返回成功结果
        // Result.success(userVOs) 创建一个成功的响应对象：
        // { "code": 200, "message": "success", "data": [{...}, {...}] }
        return Result.success(userVOs);
    }

    /**
     * 添加好友接口（测试）
     * 
     * ===========================================
     * 【老师讲解】测试接口的目的
     * ===========================================
     * 此接口仅用于演示统一返回格式，不包含业务逻辑。
     * 
     * 路径：POST /friend/add/test
     * 
     * @return Result<Void> 成功结果
     */
    @PostMapping("/add/test")
    public Result<Void> addFriendTest() {
        // TODO: 后续实现添加好友接口
        // 当前仅测试统一返回格式
        return Result.success("添加好友测试成功");
    }

    /**
     * 添加好友接口
     * 
     * ===========================================
     * 【老师讲解】完整的添加好友接口实现！
     * ===========================================
     * 
     * 完整调用链：
     * 浏览器 → Authorization Header → Controller → JwtUtil.parseToken() → Service → Mapper → MySQL → Result → JSON → 浏览器
     * 
     * ===========================================
     * 【老师讲解】为什么使用 POST 请求？
     * ===========================================
     * 添加好友是创建操作，会修改数据库（插入两条好友关系记录），符合 RESTful 规范：
     * - GET：查询数据（幂等操作）
     * - POST：创建数据
     * - PUT：更新数据
     * - DELETE：删除数据
     * 
     * ===========================================
     * 【老师讲解】数据流向
     * ===========================================
     * 1. 前端发送 POST 请求到 /friend/add
     * 2. 请求头携带 Authorization: Bearer <token>
     * 3. 请求体携带 friendId（对方用户ID）
     * 4. Controller 从 Token 中获取当前用户 ID
     * 5. 调用 friendService.addFriend(userId, friendId)
     * 6. Service 创建双向好友关系和会话记录
     * 7. 返回 Result.success()
     * 
     * 路径：POST /friend/add
     * 
     * 请求体：
     * {
     *   "friendId": 2    // 好友用户 ID
     * }
     * 
     * @param friendId 好友用户 ID
     * @param request HTTP 请求对象（用于获取 Token）
     * @return Result<Void> 成功结果
     */
    @PostMapping("/add")
    public Result<FriendEntity> addFriend(@RequestParam("friendId") Long friendId, HttpServletRequest request) {
        // 1. 从请求头获取 Authorization
        String authorization = request.getHeader("Authorization");
        
        // 2. 验证 Token 是否存在且格式正确
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new RuntimeException("未登录，请先登录");
        }
        
        // 3. 截取 Token 部分（去掉 "Bearer " 前缀）
        String token = authorization.substring(7);
        
        // 4. 解析 Token 获取当前用户 ID
        Long userId = JwtUtil.getUserIdFromToken(token);
        
        // 5. 参数校验：好友ID不能为空
        if (friendId == null) {
            throw new RuntimeException("好友ID不能为空");
        }
        
        // 6. 调用 Service 处理添加好友业务
        // Service 会：检查参数、检查是否已是好友、创建双向好友关系、创建会话
        FriendEntity friend = friendService.addFriend(userId, friendId);
        
        // 7. 返回成功结果
        return Result.success(friend, "添加好友成功");
    }

    /**
     * 删除好友接口
     * 
     * ===========================================
     * 【老师讲解】接口说明
     * ===========================================
     * 路径：DELETE /friend/{friendId}
     * 
     * 请求头：
     * - Authorization: Bearer <JWT Token>
     * 
     * 路径参数：
     * - friendId: 好友用户 ID
     * 
     * 返回值：
     * {
     *   "code": 200,
     *   "message": "success",
     *   "data": null
     * }
     * 
     * ===========================================
     * 【老师讲解】数据流向
     * ===========================================
     * 1. 前端发送 DELETE 请求到 /friend/{friendId}
     * 2. 请求头携带 Authorization: Bearer <token>
     * 3. 本接口从请求头提取 Token
     * 4. 调用 JwtUtil.getUserIdFromToken(token) 获取 userId（当前用户）
     * 5. 调用 friendService.removeFriend(userId, friendId) 处理业务
     * 6. 返回 Result.success()
     * 
     * ===========================================
     * 【老师讲解】业务逻辑
     * ===========================================
     * removeFriend 方法会执行：
     * 1. 删除 userId → friendId 的关系记录
     * 2. 删除 friendId → userId 的关系记录
     * 
     * ===========================================
     * 【老师讲解】为什么使用 DELETE 请求？
     * ===========================================
     * RESTful 规范：
     * - GET：查询数据（幂等操作）
     * - POST：创建数据
     * - PUT：更新数据
     * - DELETE：删除数据
     * 
     * 删除好友是删除操作，符合 DELETE 的语义。
     * 
     * @param friendId 好友用户 ID
     * @param request HttpServletRequest 对象，用于获取请求头
     * @return Result<Void> 成功结果
     */
    @DeleteMapping("/{friendId}")
    public Result<Void> removeFriend(@PathVariable Long friendId, HttpServletRequest request) {
        // 1. 从请求头获取 Authorization
        String authorization = request.getHeader("Authorization");
        
        // 2. 验证 Token 是否存在且格式正确
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new RuntimeException("未登录，请先登录");
        }
        
        // 3. 提取 Token（去掉 "Bearer " 前缀）
        String token = authorization.substring(7);
        
        // 4. 解析 Token 获取当前用户 ID
        Long userId = JwtUtil.getUserIdFromToken(token);
        
        // 5. 调用 Service 处理删除好友
        // FriendService.removeFriend() 会：
        // - 删除 userId → friendId 的关系记录
        // - 删除 friendId → userId 的关系记录
        friendService.removeFriend(userId, friendId);
        
        // 6. 返回成功结果
        return Result.success();
    }

    /**
     * 修改备注名接口（测试）
     * 
     * ===========================================
     * 【老师讲解】测试接口的目的
     * ===========================================
     * 此接口仅用于演示统一返回格式，不包含业务逻辑。
     * 
     * 路径：PUT /friend/remark/test
     * 
     * @return Result<Void> 成功结果
     */
    @PutMapping("/remark/test")
    public Result<Void> updateRemarkTest() {
        // TODO: 后续实现修改备注名接口
        // 当前仅测试统一返回格式
        return Result.success("修改备注名测试成功");
    }

    /**
     * 修改备注名接口
     * 
     * 路径：PUT /friend/remark
     * 
     * @param friendId 好友用户 ID
     * @param remark 备注名
     * @param request HTTP 请求对象（用于获取 Token）
     * @return Result<Void> 成功结果
     */
    @PutMapping("/remark")
    public Result<Void> updateRemark(@RequestParam("friendId") Long friendId, 
                                      @RequestParam("remark") String remark,
                                      HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new RuntimeException("未登录，请先登录");
        }
        
        String token = authorization.substring(7);
        Long userId = JwtUtil.getUserIdFromToken(token);
        
        friendService.updateRemark(userId, friendId, remark);
        
        return Result.success("备注名更新成功");
    }

    /**
     * 设置置顶接口
     * 
     * 路径：PUT /friend/pinned
     * 
     * @param friendId 好友用户 ID
     * @param pinned 是否置顶（0=否, 1=是）
     * @param request HTTP 请求对象（用于获取 Token）
     * @return Result<Void> 成功结果
     */
    @PutMapping("/pinned")
    public Result<Void> setPinned(@RequestParam("friendId") Long friendId,
                                   @RequestParam("pinned") Integer pinned,
                                   HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new RuntimeException("未登录，请先登录");
        }
        
        String token = authorization.substring(7);
        Long userId = JwtUtil.getUserIdFromToken(token);
        
        friendService.setPinned(userId, friendId, pinned);
        
        return Result.success("置顶设置成功");
    }

    /**
     * 设置免打扰接口
     * 
     * 路径：PUT /friend/muted
     * 
     * @param friendId 好友用户 ID
     * @param muted 是否免打扰（0=否, 1=是）
     * @param request HTTP 请求对象（用于获取 Token）
     * @return Result<Void> 成功结果
     */
    @PutMapping("/muted")
    public Result<Void> setMuted(@RequestParam("friendId") Long friendId,
                                  @RequestParam("muted") Integer muted,
                                  HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new RuntimeException("未登录，请先登录");
        }
        
        String token = authorization.substring(7);
        Long userId = JwtUtil.getUserIdFromToken(token);
        
        friendService.setMuted(userId, friendId, muted);
        
        return Result.success("免打扰设置成功");
    }

    /**
     * 设置特别关注接口
     * 
     * 路径：PUT /friend/alert
     * 
     * @param friendId 好友用户 ID
     * @param alert 是否特别关注（0=否, 1=是）
     * @param request HTTP 请求对象（用于获取 Token）
     * @return Result<Void> 成功结果
     */
    @PutMapping("/alert")
    public Result<Void> setAlert(@RequestParam("friendId") Long friendId,
                                  @RequestParam("alert") Integer alert,
                                  HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new RuntimeException("未登录，请先登录");
        }
        
        String token = authorization.substring(7);
        Long userId = JwtUtil.getUserIdFromToken(token);
        
        friendService.setAlert(userId, friendId, alert);
        
        return Result.success("特别关注设置成功");
    }
}