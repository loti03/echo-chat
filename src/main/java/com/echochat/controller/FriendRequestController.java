package com.echochat.controller;

import com.echochat.common.Result;
import com.echochat.dto.SendFriendRequestDTO;
import com.echochat.entity.FriendRequestEntity;
import com.echochat.service.FriendRequestService;
import com.echochat.util.JwtUtil;
import com.echochat.vo.FriendRequestVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 好友请求控制器
 * 
 * ===========================================
 * 【老师讲解】接口设计说明
 * ===========================================
 * 本 Controller 负责以下好友请求相关接口：
 * 
 * 1. POST /friend-request/send      - 发送好友请求
 * 2. GET  /friend-request/list      - 获取待处理请求列表（本次实现）
 * 3. PUT  /friend-request/accept    - 同意好友请求
 * 4. PUT  /friend-request/reject    - 拒绝好友请求
 * 5. GET  /friend-request/history   - 获取历史请求记录
 */
@RestController
@RequestMapping("/friend-request")
public class FriendRequestController {

    private final FriendRequestService friendRequestService;

    public FriendRequestController(FriendRequestService friendRequestService) {
        this.friendRequestService = friendRequestService;
    }

    /**
     * 获取待处理请求列表接口
     * 
     * ===========================================
     * 【老师讲解】接口说明
     * ===========================================
     * 路径：GET /friend-request/list
     * 
     * 请求头：
     * - Authorization: Bearer <JWT Token>
     * 
     * 返回值：
     * {
     *   "code": 200,
     *   "message": "success",
     *   "data": [
     *     {
     *       "requestId": 1,
     *       "senderId": 2,
     *       "senderNickname": "林小雨",
     *       "senderAvatar": "",
     *       "senderBio": "热爱摄影 & 旅行",
     *       "status": 0,
     *       "message": "加个好友吧",
     *       "createdAt": "2024-01-01T12:00:00"
     *     }
     *   ]
     * }
     * 
     * ===========================================
     * 【老师讲解】数据流向
     * ===========================================
     * 1. 前端发送 GET 请求到 /friend-request/list
     * 2. 请求头携带 Authorization: Bearer <token>
     * 3. 本接口从请求头提取 Token
     * 4. 调用 JwtUtil.getUserIdFromToken(token) 获取 userId
     * 5. 调用 friendRequestService.getPendingRequests(userId) 查询
     * 6. 返回 Result<List<FriendRequestVO>>
     * 
     * @param request HttpServletRequest 对象，用于获取请求头
     * @return Result<List<FriendRequestVO>> 待处理请求列表
     */
    @GetMapping("/list")
    public Result<List<FriendRequestVO>> getPendingRequests(HttpServletRequest request) {
        // 1. 从请求头获取 Authorization
        String authorization = request.getHeader("Authorization");
        
        // 2. 验证 Token 是否存在且格式正确
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new RuntimeException("未登录，请先登录");
        }
        
        // 3. 提取 Token（去掉 "Bearer " 前缀）
        String token = authorization.substring(7);
        
        // 4. 解析 Token 获取当前用户 ID
        // JwtUtil.getUserIdFromToken() 会验证 Token 的有效性
        // 如果 Token 过期或无效，会抛出异常，由全局异常处理器处理
        Long userId = JwtUtil.getUserIdFromToken(token);
        
        // 5. 调用 Service 查询待处理请求列表
        // FriendRequestService.getPendingRequests() 返回当前用户收到的、
        // 状态为待确认的好友请求，并关联查询发起者信息
        List<FriendRequestVO> requests = friendRequestService.getPendingRequests(userId);
        
        // 6. 返回成功结果
        // Result.success() 包装数据为统一格式
        return Result.success(requests);
    }

    /**
     * 发送好友请求接口（测试）
     * 
     * @return Result<Void> 成功结果
     */
    @PostMapping("/send/test")
    public Result<Void> sendRequestTest() {
        return Result.success("发送好友请求测试成功");
    }

    /**
     * 发送好友请求接口
     */
    public void sendRequest() {
        // TODO: 后续实现发送好友请求接口
    }

    /**
     * 获取待处理请求列表接口（测试）
     * 
     * @return Result<String> 包含测试数据
     */
    @GetMapping("/pending/test")
    public Result<Void> getPendingRequestsTest() {
        return Result.success("待处理请求列表测试数据");
    }

    /**
     * 同意好友请求接口
     * 
     * ===========================================
     * 【老师讲解】接口说明
     * ===========================================
     * 路径：PUT /friend-request/accept/{requestId}
     * 
     * 请求头：
     * - Authorization: Bearer <JWT Token>
     * 
     * 路径参数：
     * - requestId: 好友请求ID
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
     * 1. 前端发送 PUT 请求到 /friend-request/accept/{requestId}
     * 2. 请求头携带 Authorization: Bearer <token>
     * 3. 本接口从请求头提取 Token
     * 4. 调用 JwtUtil.getUserIdFromToken(token) 获取 userId（接收者）
     * 5. 调用 friendRequestService.acceptRequest(requestId) 处理业务
     * 6. 返回 Result.success()
     * 
     * ===========================================
     * 【老师讲解】业务逻辑
     * ===========================================
     * acceptRequest 方法会执行：
     * 1. 查询好友请求记录
     * 2. 更新请求状态为已同意（status=1）
     * 3. 创建双向好友关系（两条记录）
     * 
     * @param requestId 请求 ID
     * @param request HttpServletRequest 对象，用于获取请求头
     * @return Result<Void> 成功结果
     */
    @PutMapping("/accept/{requestId}")
    public Result<Void> acceptRequest(@PathVariable Long requestId, HttpServletRequest request) {
        // 1. 从请求头获取 Authorization
        String authorization = request.getHeader("Authorization");
        
        // 2. 验证 Token 是否存在且格式正确
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new RuntimeException("未登录，请先登录");
        }
        
        // 3. 提取 Token（去掉 "Bearer " 前缀）
        String token = authorization.substring(7);
        
        // 4. 解析 Token 获取当前用户 ID
        // 虽然本接口不需要 userId 参数（通过 requestId 查询请求记录即可），
        // 但仍然需要验证用户已登录，防止未授权访问
        Long userId = JwtUtil.getUserIdFromToken(token);
        
        // 5. 调用 Service 处理同意好友请求
        // FriendRequestService.acceptRequest() 会：
        // - 查询好友请求记录
        // - 更新请求状态为已同意
        // - 创建双向好友关系
        friendRequestService.acceptRequest(requestId, userId);
        
        // 6. 返回成功结果
        return Result.success();
    }

    /**
     * 拒绝好友请求接口
     * 
     * ===========================================
     * 【老师讲解】接口说明
     * ===========================================
     * 路径：PUT /friend-request/reject/{requestId}
     * 
     * 请求头：
     * - Authorization: Bearer <JWT Token>
     * 
     * 路径参数：
     * - requestId: 好友请求ID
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
     * 1. 前端发送 PUT 请求到 /friend-request/reject/{requestId}
     * 2. 请求头携带 Authorization: Bearer <token>
     * 3. 本接口从请求头提取 Token
     * 4. 调用 JwtUtil.getUserIdFromToken(token) 获取 userId（接收者）
     * 5. 调用 friendRequestService.rejectRequest(requestId) 处理业务
     * 6. 返回 Result.success()
     * 
     * ===========================================
     * 【老师讲解】业务逻辑
     * ===========================================
     * rejectRequest 方法会执行：
     * 1. 查询好友请求记录
     * 2. 更新请求状态为已拒绝（status=2）
     * 
     * @param requestId 请求 ID
     * @param request HttpServletRequest 对象，用于获取请求头
     * @return Result<Void> 成功结果
     */
    @PutMapping("/reject/{requestId}")
    public Result<Void> rejectRequest(@PathVariable Long requestId, HttpServletRequest request) {
        // 1. 从请求头获取 Authorization
        String authorization = request.getHeader("Authorization");
        
        // 2. 验证 Token 是否存在且格式正确
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new RuntimeException("未登录，请先登录");
        }
        
        // 3. 提取 Token（去掉 "Bearer " 前缀）
        String token = authorization.substring(7);
        
        // 4. 解析 Token 获取当前用户 ID
        // 虽然本接口不需要 userId 参数（通过 requestId 查询请求记录即可），
        // 但仍然需要验证用户已登录，防止未授权访问
        Long userId = JwtUtil.getUserIdFromToken(token);
        
        // 5. 调用 Service 处理拒绝好友请求
        // FriendRequestService.rejectRequest() 会：
        // - 查询好友请求记录
        // - 更新请求状态为已拒绝
        friendRequestService.rejectRequest(requestId, userId);
        
        // 6. 返回成功结果
        return Result.success();
    }

    /**
     * 获取历史请求记录接口（测试）
     * 
     * @return Result<String> 包含测试数据
     */
    @GetMapping("/history/test")
    public Result<Void> getHistoryRequestsTest() {
        return Result.success("历史请求记录测试数据");
    }

    /**
     * 获取历史请求记录接口
     */
    @PostMapping("/send")
    public Result<FriendRequestEntity> sendRequestReal(@Valid @RequestBody SendFriendRequestDTO dto,
                                                       HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new RuntimeException("未登录，请先登录");
        }

        String token = authorization.substring(7);
        Long senderId = JwtUtil.getUserIdFromToken(token);
        FriendRequestEntity friendRequest = friendRequestService.sendRequest(
                senderId,
                dto.getReceiverId(),
                dto.getMessage()
        );

        return Result.success(friendRequest, "好友申请已发送");
    }

    public void getHistoryRequests() {
        // TODO: 后续实现获取历史请求记录接口
    }
}
