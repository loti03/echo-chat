package com.echochat.controller;

import com.echochat.common.Result;
import com.echochat.dto.CreateGroupDTO;
import com.echochat.entity.ChatGroupEntity;
import com.echochat.service.ChatGroupService;
import com.echochat.util.JwtUtil;
import com.echochat.vo.ChatGroupVO;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 群组控制器
 * 
 * ===========================================
 * 【老师讲解】接口设计说明
 * ===========================================
 * 本 Controller 负责以下群组相关接口：
 * 
 * 1. POST   /group/create     - 创建群组
 * 2. GET    /group/list       - 获取群组列表
 * 3. GET    /group/info/{id}  - 获取群组详情
 * 4. PUT    /group/update     - 更新群组信息
 * 5. DELETE /group/{id}       - 删除群组
 * 6. GET    /group/search     - 搜索群组
 */
@RestController
@RequestMapping("/group")
public class ChatGroupController {

    private final ChatGroupService chatGroupService;

    public ChatGroupController(ChatGroupService chatGroupService) {
        this.chatGroupService = chatGroupService;
    }

    /**
     * 创建群组接口
     * 
     * ===========================================
     * 【老师讲解】接口说明
     * ===========================================
     * 路径：POST /group/create
     * 
     * 请求体：
     * {
     *   "name": "技术交流群",      // 群组名称（必填）
     *   "description": "技术交流", // 群组描述（可选）
     *   "initialMembers": [2, 3]  // 初始成员列表（用户 ID，可选）
     * }
     * 
     * ===========================================
     * 【老师讲解】业务流程
     * ===========================================
     * 1. 从 Token 中获取当前用户 ID（创建者）
     * 2. 调用 chatGroupService.createGroup() 创建群组
     * 3. 返回 Result.success() 包含群组信息
     * 
     * @param request HTTP 请求（用于获取 Token）
     * @param dto 创建群组请求参数
     * @return Result<ChatGroupVO> 包含群组信息
     */
    @PostMapping("/create")
    public Result<ChatGroupVO> createGroup(HttpServletRequest request, @RequestBody CreateGroupDTO dto) {
        Long creatorId = getCurrentUserId(request);
        ChatGroupEntity group = chatGroupService.createGroup(
                creatorId,
                dto.getName(),
                dto.getDescription(),
                dto.getInitialMembers()
        );
        return Result.success(toChatGroupVO(group));
    }

    /**
     * 创建群组接口（测试）
     * 
     * ===========================================
     * 【老师讲解】测试接口的目的
     * ===========================================
     * 此接口仅用于演示统一返回格式，不包含业务逻辑。
     * 
     * 路径：POST /group/create/test
     * 
     * @return Result<Void> 成功结果
     */
    @PostMapping("/create/test")
    public Result<Void> createGroupTest() {
        return Result.success("创建群组测试成功");
    }

    /**
     * 获取群组列表接口
     * 
     * ===========================================
     * 【老师讲解】接口说明
     * ===========================================
     * 路径：GET /group/list
     * 
     * ===========================================
     * 【老师讲解】业务流程
     * ===========================================
     * 1. 从 Token 中获取当前用户 ID
     * 2. 调用 chatGroupService.getGroupList() 获取群组列表
     * 3. 返回 Result.success() 包含群组列表
     * 
     * @param request HTTP 请求（用于获取 Token）
     * @return Result<List<ChatGroupVO>> 包含群组列表
     */
    @GetMapping("/list")
    public Result<List<ChatGroupVO>> getGroupList(HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        List<ChatGroupEntity> groups = chatGroupService.getGroupList(userId);
        List<ChatGroupVO> result = groups.stream()
                .map(this::toChatGroupVO)
                .collect(Collectors.toList());
        return Result.success(result);
    }

    /**
     * 获取群组列表接口（测试）
     * 
     * ===========================================
     * 【老师讲解】测试接口的目的
     * ===========================================
     * 此接口仅用于演示统一返回格式，不包含业务逻辑。
     * 
     * 路径：GET /group/list/test
     * 
     * @return Result<Void> 包含测试数据
     */
    @GetMapping("/list/test")
    public Result<Void> getGroupListTest() {
        return Result.success("群组列表测试数据");
    }

    /**
     * 获取群组详情接口
     * 
     * ===========================================
     * 【老师讲解】接口说明
     * ===========================================
     * 路径：GET /group/info/{id}
     * 
     * 路径参数：
     * - id: 群组 ID
     * 
     * ===========================================
     * 【老师讲解】业务流程
     * ===========================================
     * 1. 使用 @PathVariable 接收群组 ID
     * 2. 调用 chatGroupService.getGroupById() 获取群组详情
     * 3. 返回 Result.success() 包含群组信息
     * 
     * @param id 群组 ID
     * @return Result<ChatGroupVO> 包含群组信息
     */
    @GetMapping("/info/{id}")
    public Result<ChatGroupVO> getGroupInfo(@PathVariable Long id) {
        ChatGroupEntity group = chatGroupService.getGroupById(id);
        return Result.success(toChatGroupVO(group));
    }

    /**
     * 获取群组详情接口（测试）
     * 
     * ===========================================
     * 【老师讲解】测试接口的目的
     * ===========================================
     * 此接口仅用于演示统一返回格式，不包含业务逻辑。
     * 
     * 路径：GET /group/info/1/test
     * 
     * @return Result<Void> 包含测试数据
     */
    @GetMapping("/info/{id}/test")
    public Result<Void> getGroupInfoTest() {
        return Result.success("群组详情测试数据");
    }

    /**
     * 更新群组信息接口（测试）
     * 
     * ===========================================
     * 【老师讲解】测试接口的目的
     * ===========================================
     * 此接口仅用于演示统一返回格式，不包含业务逻辑。
     * 
     * 路径：PUT /group/update/test
     * 
     * @return Result<Void> 成功结果
     */
    @PutMapping("/update/test")
    public Result<Void> updateGroupTest() {
        // TODO: 后续实现更新群组信息接口
        // 当前仅测试统一返回格式
        return Result.success("更新群组信息测试成功");
    }

    /**
     * 更新群组信息接口
     * 
     * ===========================================
     * 【老师讲解】接口说明
     * ===========================================
     * 路径：PUT /group/update
     * 
     * 请求体：
     * {
     *   "id": 1,                    // 群组 ID
     *   "name": "新群名",            // 新群组名称
     *   "description": "新描述"      // 新群组描述（可选）
     * }
     * 
     * ===========================================
     * 【老师讲解】业务流程
     * ===========================================
     * 1. 从 Token 中获取当前用户 ID
     * 2. 使用 @RequestBody 接收群组更新参数
     * 3. 调用 chatGroupService.updateGroup() 更新群组信息
     * 4. 返回 Result.success() 包含更新后的群组信息
     * 
     * @param request HTTP 请求（用于获取 Token）
     * @param dto 群组更新参数
     * @return Result<ChatGroupVO> 包含更新后的群组信息
     */
    @PutMapping("/update")
    public Result<ChatGroupVO> updateGroup(HttpServletRequest request, @RequestBody ChatGroupEntity dto) {
        Long userId = getCurrentUserId(request);
        
        ChatGroupEntity group = new ChatGroupEntity();
        group.setId(dto.getId());
        group.setName(dto.getName());
        group.setDescription(dto.getDescription());
        
        ChatGroupEntity updatedGroup = chatGroupService.updateGroup(group);
        return Result.success(toChatGroupVO(updatedGroup));
    }

    /**
     * 删除群组接口（测试）
     * 
     * ===========================================
     * 【老师讲解】测试接口的目的
     * ===========================================
     * 此接口仅用于演示统一返回格式，不包含业务逻辑。
     * 
     * 路径：DELETE /group/1/test
     * 
     * @return Result<Void> 成功结果
     */
    @DeleteMapping("/{id}/test")
    public Result<Void> deleteGroupTest() {
        return Result.success("删除群组测试成功");
    }

    /**
     * 解散群聊接口
     * 
     * ===========================================
     * 【老师讲解】接口说明
     * ===========================================
     * 路径：DELETE /group/{id}
     * 
     * 业务逻辑：
     * 1. 从 Token 中获取当前用户 ID（操作人）
     * 2. 使用 @PathVariable 接收群组 ID
     * 3. 调用 chatGroupService.deleteGroup() 解散群聊
     * 4. 返回 Result.success()
     * 
     * ===========================================
     * 【老师讲解】权限说明
     * ===========================================
     * - 只有群主可以解散群聊
     * - 解散后，所有成员的会话记录、群成员关系记录都会被删除
     * 
     * @param request HTTP 请求（用于获取 Token）
     * @param id 群组 ID
     * @return Result<Void> 成功结果
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteGroup(HttpServletRequest request, @PathVariable Long id) {
        Long operatorId = getCurrentUserId(request);
        chatGroupService.deleteGroup(id, operatorId);
        return Result.success("群聊已解散");
    }

    /**
     * 退出群聊接口
     * 
     * ===========================================
     * 【老师讲解】接口说明
     * ===========================================
     * 路径：DELETE /group/{id}/leave
     * 
     * 业务逻辑：
     * 1. 从 Token 中获取当前用户 ID
     * 2. 使用 @PathVariable 接收群组 ID
     * 3. 调用 chatGroupService.leaveGroup() 退出群聊
     * 4. 返回 Result.success()
     * 
     * ===========================================
     * 【老师讲解】权限说明
     * ===========================================
     * - 普通成员可以退出群聊
     * - 群主不能退出群聊（需要先解散群聊）
     * - 退出后，该用户的会话记录和群成员记录会被删除
     * - 群组继续存在，其他成员不受影响
     * 
     * @param request HTTP 请求（用于获取 Token）
     * @param id 群组 ID
     * @return Result<Void> 成功结果
     */
    @DeleteMapping("/{id}/leave")
    public Result<Void> leaveGroup(HttpServletRequest request, @PathVariable Long id) {
        Long userId = getCurrentUserId(request);
        chatGroupService.leaveGroup(id, userId);
        return Result.success("已退出群聊");
    }

    /**
     * 搜索群组接口（测试）
     * 
     * ===========================================
     * 【老师讲解】测试接口的目的
     * ===========================================
     * 此接口仅用于演示统一返回格式，不包含业务逻辑。
     * 
     * 路径：GET /group/search/test
     * 
     * @return Result<String> 包含测试数据
     */
    @GetMapping("/search/test")
    public Result<Void> searchGroupTest() {
        // TODO: 后续实现搜索群组接口
        // 当前仅测试统一返回格式
        return Result.success("搜索群组测试数据");
    }

    /**
     * 搜索群组接口
     * 
     * ===========================================
     * 【老师讲解】接口说明
     * ===========================================
     * 路径：GET /group/search
     * 
     * 查询参数：
     * - keyword: 搜索关键词（群组名称）
     * 
     * ===========================================
     * 【老师讲解】业务流程
     * ===========================================
     * 1. 使用 @RequestParam 接收搜索关键词
     * 2. 调用 chatGroupService.searchGroup() 搜索群组
     * 3. 返回 Result.success() 包含匹配的群组列表
     * 
     * @param keyword 搜索关键词
     * @return Result<List<ChatGroupVO>> 包含匹配的群组列表
     */
    @GetMapping("/search")
    public Result<List<ChatGroupVO>> searchGroup(@RequestParam String keyword) {
        List<ChatGroupEntity> groups = chatGroupService.searchGroup(keyword);
        List<ChatGroupVO> result = groups.stream()
                .map(this::toChatGroupVO)
                .collect(Collectors.toList());
        return Result.success(result);
    }

    /**
     * 从 Token 中获取当前用户 ID
     * 
     * ===========================================
     * 【老师讲解】业务逻辑
     * ===========================================
     * 1. 从请求头中获取 Authorization
     * 2. 提取 Bearer Token
     * 3. 使用 JwtUtil 解析 Token 获取用户 ID
     * 
     * @param request HTTP 请求
     * @return 用户 ID
     */
    /**
     * 更新群聊备注接口
     * 
     * ===========================================
     * 【老师讲解】接口说明
     * ===========================================
     * - 路径：PUT /group/remark
     * - 方法：PUT
     * - 参数：groupId（群组ID）、remark（备注名）
     * - 返回值：成功结果
     * 
     * ===========================================
     * 【老师讲解】为什么需要这个接口？
     * ===========================================
     * 用户可以为群组设置备注名，方便识别群组。
     * 不同于好友备注，群聊备注保存在 group_member 表中。
     * 
     * ===========================================
     * 【老师讲解】调用流程
     * ===========================================
     * 1. 获取当前登录用户 ID
     * 2. 调用 chatGroupService.updateGroupRemark() 更新备注
     * 3. 返回成功结果
     * 
     * @param groupId 群组 ID
     * @param remark 备注名
     * @param request HTTP 请求对象
     * @return Result<Void> 成功结果
     */
    @PutMapping("/remark")
    public Result<Void> updateGroupRemark(@RequestParam("groupId") Long groupId,
                                           @RequestParam("remark") String remark,
                                           HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        chatGroupService.updateGroupRemark(groupId, userId, remark);
        return Result.success("群聊备注更新成功");
    }

    private Long getCurrentUserId(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
            return JwtUtil.getUserIdFromToken(token);
        }
        throw new RuntimeException("未登录或 Token 无效");
    }

    /**
     * 将 ChatGroupEntity 转换为 ChatGroupVO
     * 
     * ===========================================
     * 【老师讲解】为什么需要转换？
     * ===========================================
     * - Entity 包含数据库字段，可能包含敏感信息
     * - VO 只返回前端需要的字段
     * - VO 可以组合额外信息（如创建者昵称）
     * 
     * @param entity 群组实体
     * @return 群组视图对象
     */
    private ChatGroupVO toChatGroupVO(ChatGroupEntity entity) {
        ChatGroupVO vo = new ChatGroupVO();
        vo.setId(entity.getId());
        vo.setName(entity.getName());
        vo.setAvatar(entity.getAvatar());
        vo.setDescription(entity.getDescription());
        vo.setCreatorId(entity.getCreatorId());
        vo.setMemberCount(entity.getMemberCount());
        vo.setCreatedAt(entity.getCreatedAt());
        return vo;
    }
}