package com.echochat.controller;

import com.echochat.common.Result;
import com.echochat.entity.GroupMemberEntity;
import com.echochat.service.GroupMemberService;
import com.echochat.util.JwtUtil;
import com.echochat.vo.GroupMemberVO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 群组成员控制器
 * 
 * ===========================================
 * 【老师讲解】接口设计说明
 * ===========================================
 * 本 Controller 负责以下群组成员相关接口：
 * 
 * 1. GET    /group-member/list     - 获取群成员列表
 * 2. POST   /group-member/add      - 添加群成员
 * 3. DELETE /group-member/{id}     - 移除群成员
 * 4. PUT    /group-member/role     - 修改成员角色
 * 5. GET    /group-member/role     - 检查成员权限
 */
@RestController
@RequestMapping("/group-member")
public class GroupMemberController {

    private final GroupMemberService groupMemberService;

    public GroupMemberController(GroupMemberService groupMemberService) {
        this.groupMemberService = groupMemberService;
    }

    /**
     * 获取群成员列表接口（测试）
     * 
     * ===========================================
     * 【老师讲解】测试接口的目的
     * ===========================================
     * 此接口仅用于演示统一返回格式，不包含业务逻辑。
     * 
     * 路径：GET /group-member/list/test
     * 
     * @return Result<String> 包含测试数据
     */
    @GetMapping("/list/test")
    public Result<Void> getMemberListTest() {
        // TODO: 后续实现获取群成员列表接口
        // 当前仅测试统一返回格式
        return Result.success("群成员列表测试数据");
    }

    /**
     * 获取群成员列表接口
     * 
     * ===========================================
     * 【老师讲解】完整的获取群成员列表接口实现！
     * ===========================================
     * 
     * 完整调用链：
     * 浏览器 → GET /group-member/list?groupId=1 → Controller → Service → Mapper → MySQL → Result → JSON → 浏览器
     * 
     * ===========================================
     * 【老师讲解】为什么使用 GET 请求？
     * ===========================================
     * 获取群成员列表是查询操作，不会修改数据库，符合 RESTful 规范：
     * - GET：查询数据（幂等操作）
     * - POST：创建数据
     * - PUT：更新数据
     * - DELETE：删除数据
     * 
     * ===========================================
     * 【老师讲解】数据流向
     * ===========================================
     * 1. 前端发送 GET 请求到 /group-member/list?groupId=1
     * 2. Controller 接收 groupId 参数
     * 3. 调用 groupMemberService.getMemberList(groupId)
     * 4. Service 查询 group_member 表获取成员关系记录
     * 5. Service 根据 userId 批量查询 user 表获取用户信息
     * 6. Service 组装 GroupMemberVO 列表并按角色排序
     * 7. 返回 Result.success() 包含成员列表
     * 
     * ===========================================
     * 【老师讲解】为什么不需要 Token？
     * ===========================================
     * 获取群成员列表不需要验证身份，因为：
     * - 群成员列表是公开信息（任何人都可以查看）
     * - 实际项目中可能需要验证用户是否是群成员
     * - 这里为了简化，暂时不做身份验证
     * 
     * 路径：GET /group-member/list
     * 
     * 查询参数：
     * - groupId: 群组 ID（必填）
     * 
     * @param groupId 群组 ID
     * @return Result<List<GroupMemberVO>> 包含成员列表
     */
    @GetMapping("/list")
    public Result<List<GroupMemberVO>> getMemberList(@RequestParam Long groupId) {
        // 1. 参数校验
        if (groupId == null) {
            throw new RuntimeException("群组ID不能为空");
        }
        
        // 2. 调用 Service 查询群成员列表
        // Service 会：查询 group_member 表 → 批量查询 user 表 → 组装 VO → 排序
        List<GroupMemberVO> memberList = groupMemberService.getMemberList(groupId);
        
        // 3. 返回成功结果
        return Result.success(memberList);
    }

    /**
     * 添加群成员接口（测试）
     * 
     * ===========================================
     * 【老师讲解】测试接口的目的
     * ===========================================
     * 此接口仅用于演示统一返回格式，不包含业务逻辑。
     * 
     * 路径：POST /group-member/add/test
     * 
     * @return Result<Void> 成功结果
     */
    @PostMapping("/add/test")
    public Result<Void> addMemberTest() {
        // TODO: 后续实现添加群成员接口
        // 当前仅测试统一返回格式
        return Result.success("添加群成员测试成功");
    }

    /**
     * 添加群成员接口
     * 
     * ===========================================
     * 【老师讲解】完整的添加群成员接口实现！
     * ===========================================
     * 
     * 完整调用链：
     * 浏览器 → POST /group-member/add → Authorization Header → Controller → JwtUtil → Service → Mapper → MySQL → Result → JSON → 浏览器
     * 
     * ===========================================
     * 【老师讲解】为什么需要 Token？
     * ===========================================
     * 添加群成员需要验证操作人的身份：
     * - 只有群主或管理员才能添加成员
     * - 需要从 Token 中解析操作人 ID
     * 
     * ===========================================
     * 【老师讲解】数据流向
     * ===========================================
     * 1. 前端发送 POST 请求到 /group-member/add
     * 2. 请求头携带 Authorization: Bearer <token>
     * 3. 请求体携带 groupId 和 userId
     * 4. Controller 从 Token 中解析操作人 ID
     * 5. 调用 groupMemberService.addMember(groupId, userId, operatorId)
     * 6. Service 检查权限 → 检查是否已是成员 → 插入 group_member → 返回
     * 7. 返回 Result.success() 包含成员信息
     * 
     * 路径：POST /group-member/add
     * 
     * 请求体：
     * {
     *   "groupId": 1,       // 群组 ID
     *   "userId": 2         // 用户 ID
     * }
     * 
     * @param groupId 群组 ID
     * @param userId 用户 ID
     * @param request HTTP 请求对象（用于获取 Token）
     * @return Result<GroupMemberEntity> 包含成员信息
     */
    @PostMapping("/add")
    public Result<GroupMemberEntity> addMember(@RequestParam Long groupId,
                                               @RequestParam Long userId,
                                               HttpServletRequest request) {
        // 1. 从 Token 中解析操作人 ID
        Long operatorId = getCurrentUserId(request);
        
        // 2. 参数校验
        if (groupId == null || userId == null) {
            throw new RuntimeException("群组ID和用户ID不能为空");
        }
        
        // 3. 调用 Service 添加群成员
        // Service 会：检查权限 → 检查是否已是成员 → 检查用户是否存在 → 插入 group_member
        GroupMemberEntity member = groupMemberService.addMember(groupId, userId, operatorId);
        
        // 4. 返回成功结果
        return Result.success(member, "添加群成员成功");
    }

    /**
     * 移除群成员接口（测试）
     * 
     * ===========================================
     * 【老师讲解】测试接口的目的
     * ===========================================
     * 此接口仅用于演示统一返回格式，不包含业务逻辑。
     * 
     * 路径：DELETE /group-member/1/test
     * 
     * @return Result<Void> 成功结果
     */
    @DeleteMapping("/{userId}/test")
    public Result<Void> removeMemberTest() {
        // TODO: 后续实现移除群成员接口
        // 当前仅测试统一返回格式
        return Result.success("移除群成员测试成功");
    }

    /**
     * 移除群成员接口
     * 
     * ===========================================
     * 【老师讲解】完整的移除群成员接口实现！
     * ===========================================
     * 
     * 完整调用链：
     * 浏览器 → DELETE /group-member/2?groupId=1 → Authorization Header → Controller → JwtUtil → Service → Mapper → MySQL → Result → JSON → 浏览器
     * 
     * ===========================================
     * 【老师讲解】为什么使用 DELETE 请求？
     * ===========================================
     * 移除群成员是删除操作，符合 RESTful 规范：
     * - DELETE：删除数据
     * 
     * ===========================================
     * 【老师讲解】数据流向
     * ===========================================
     * 1. 前端发送 DELETE 请求到 /group-member/{userId}?groupId=1
     * 2. 请求头携带 Authorization: Bearer <token>
     * 3. Controller 从 Token 中解析操作人 ID
     * 4. 调用 groupMemberService.removeMember(groupId, userId, operatorId)
     * 5. Service 检查权限 → 检查是否是群主 → 删除 group_member → 返回
     * 6. 返回 Result.success()
     * 
     * 路径：DELETE /group-member/{userId}
     * 
     * 查询参数：
     * - groupId: 群组 ID（必填）
     * 
     * 路径参数：
     * - userId: 用户 ID（必填）
     * 
     * @param userId 用户 ID
     * @param groupId 群组 ID
     * @param request HTTP 请求对象（用于获取 Token）
     * @return Result<Void> 成功结果
     */
    @DeleteMapping("/{userId}")
    public Result<Void> removeMember(@PathVariable Long userId,
                                     @RequestParam Long groupId,
                                     HttpServletRequest request) {
        // 1. 从 Token 中解析操作人 ID
        Long operatorId = getCurrentUserId(request);
        
        // 2. 参数校验
        if (groupId == null || userId == null) {
            throw new RuntimeException("群组ID和用户ID不能为空");
        }
        
        // 3. 调用 Service 移除群成员
        // Service 会：检查权限 → 检查目标用户 → 检查是否是群主 → 删除 group_member
        groupMemberService.removeMember(groupId, userId, operatorId);
        
        // 4. 返回成功结果
        return Result.success("移除群成员成功");
    }

    /**
     * 修改成员角色接口（测试）
     * 
     * ===========================================
     * 【老师讲解】测试接口的目的
     * ===========================================
     * 此接口仅用于演示统一返回格式，不包含业务逻辑。
     * 
     * 路径：PUT /group-member/role/test
     * 
     * @return Result<Void> 成功结果
     */
    @PutMapping("/role/test")
    public Result<Void> updateRoleTest() {
        // TODO: 后续实现修改成员角色接口
        // 当前仅测试统一返回格式
        return Result.success("修改成员角色测试成功");
    }

    /**
     * 修改成员角色接口
     * 
     * ===========================================
     * 【老师讲解】完整的修改成员角色接口实现！
     * ===========================================
     * 
     * 完整调用链：
     * 浏览器 → PUT /group-member/role → Authorization Header → Controller → JwtUtil → Service → Mapper → MySQL → Result → JSON → 浏览器
     * 
     * ===========================================
     * 【老师讲解】为什么使用 PUT 请求？
     * ===========================================
     * 修改成员角色是更新操作，符合 RESTful 规范：
     * - PUT：更新数据
     * 
     * ===========================================
     * 【老师讲解】数据流向
     * ===========================================
     * 1. 前端发送 PUT 请求到 /group-member/role
     * 2. 请求头携带 Authorization: Bearer <token>
     * 3. 请求体携带 groupId、userId 和 role
     * 4. Controller 从 Token 中解析操作人 ID
     * 5. 调用 groupMemberService.updateRole(groupId, userId, role, operatorId)
     * 6. Service 检查权限 → 检查目标用户 → 更新角色 → 返回
     * 7. 返回 Result.success() 包含更新后的成员信息
     * 
     * 路径：PUT /group-member/role
     * 
     * 请求体：
     * {
     *   "groupId": 1,       // 群组 ID
     *   "userId": 2,        // 用户 ID
     *   "role": 1           // 角色（0=成员, 1=管理员）
     * }
     * 
     * @param groupId 群组 ID
     * @param userId 用户 ID
     * @param role 角色（0=成员, 1=管理员）
     * @param request HTTP 请求对象（用于获取 Token）
     * @return Result<GroupMemberEntity> 包含更新后的成员信息
     */
    @PutMapping("/role")
    public Result<GroupMemberEntity> updateRole(@RequestParam Long groupId,
                                                @RequestParam Long userId,
                                                @RequestParam Integer role,
                                                HttpServletRequest request) {
        // 1. 从 Token 中解析操作人 ID
        Long operatorId = getCurrentUserId(request);
        
        // 2. 参数校验
        if (groupId == null || userId == null || role == null) {
            throw new RuntimeException("群组ID、用户ID和角色不能为空");
        }
        
        // 3. 调用 Service 修改成员角色
        // Service 会：检查权限 → 检查目标用户 → 检查角色合法性 → 更新角色
        GroupMemberEntity member = groupMemberService.updateRole(groupId, userId, role, operatorId);
        
        // 4. 返回成功结果
        return Result.success(member, "修改成员角色成功");
    }

    /**
     * 检查成员权限接口（测试）
     * 
     * ===========================================
     * 【老师讲解】测试接口的目的
     * ===========================================
     * 此接口仅用于演示统一返回格式，不包含业务逻辑。
     * 
     * 路径：GET /group-member/role/test
     * 
     * @return Result<Integer> 包含测试数据
     */
    @GetMapping("/role/test")
    public Result<Integer> getMemberRoleTest() {
        // TODO: 后续实现检查成员权限接口
        // 当前仅测试统一返回格式
        return Result.success(0, "成员权限测试数据");
    }

    /**
     * 检查成员权限接口
     * 
     * ===========================================
     * 【老师讲解】接口说明
     * ===========================================
     * 路径：GET /group-member/role
     * 
     * 查询参数：
     * - groupId: 群组 ID
     * - userId: 用户 ID
     * 
     * 返回值：
     * - 角色（0=成员, 1=管理员, 2=群主）
     * - 如果不是群成员，返回 null
     * 
     * ===========================================
     * 【老师讲解】业务流程
     * ===========================================
     * 1. 使用 @RequestParam 接收群组 ID 和用户 ID
     * 2. 调用 groupMemberService.getMemberRole() 获取角色
     * 3. 返回 Result.success() 包含角色信息
     * 
     * @param groupId 群组 ID
     * @param userId 用户 ID
     * @return Result<Integer> 包含角色信息
     */
    @GetMapping("/role")
    public Result<Integer> getMemberRole(@RequestParam Long groupId, @RequestParam Long userId) {
        Integer role = groupMemberService.getMemberRole(groupId, userId);
        return Result.success(role);
    }

    /**
     * 设置群昵称接口
     * 
     * ===========================================
     * 【老师讲解】接口说明
     * ===========================================
     * 路径：PUT /group-member/group-nickname
     * 
     * 请求体：
     * {
     *   "groupId": 1,            // 群组 ID
     *   "groupNickname": "昵称"  // 群昵称（可以为空）
     * }
     * 
     * 业务逻辑：
     * 1. 从 Token 中解析当前用户 ID
     * 2. 调用 groupMemberService.updateGroupNickname() 更新群昵称
     * 3. 返回 Result.success() 包含更新后的群成员信息
     * 
     * ===========================================
     * 【老师讲解】为什么用户只能设置自己的群昵称？
     * ===========================================
     * - 群昵称是个人在群中的显示名称
     * - 每个人只能设置自己的群昵称
     * - 群主或管理员不能修改其他成员的群昵称
     * 
     * @param request HTTP 请求对象（用于获取 Token）
     * @param groupId 群组 ID
     * @param groupNickname 群昵称
     * @return Result 成功结果
     */
    @PutMapping("/group-nickname")
    public Result<Void> updateGroupNickname(HttpServletRequest request,
                                            @RequestParam Long groupId,
                                            @RequestParam(required = false) String groupNickname) {
        Long userId = getCurrentUserId(request);
        groupMemberService.updateGroupNickname(groupId, userId, groupNickname);
        return Result.success("群昵称设置成功");
    }

    /**
     * 从 Authorization 请求头中解析当前登录用户 ID。
     * 
     * ===========================================
     * 【老师讲解】解析流程
     * ===========================================
     * 1. 获取 Authorization 请求头
     * 2. 检查是否以 "Bearer " 开头
     * 3. 截取 Token 字符串（去掉 "Bearer " 前缀）
     * 4. 使用 JwtUtil.getUserIdFromToken() 解析用户 ID
     * 
     * @param request HTTP 请求对象
     * @return 当前用户 ID
     */
    private Long getCurrentUserId(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new RuntimeException("未登录，请先登录");
        }
        return JwtUtil.getUserIdFromToken(authorization.substring(7));
    }
}