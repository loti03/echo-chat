package com.echochat.controller;

import com.echochat.common.Result;
import com.echochat.dto.ConversationTargetDTO;
import com.echochat.entity.ConversationEntity;
import com.echochat.service.ConversationService;
import com.echochat.util.JwtUtil;
import com.echochat.vo.ConversationVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 会话控制器。
 *
 * 本控制器负责最近会话模块：
 * 1. 查询最近会话列表。
 * 2. 创建或打开会话。
 * 3. 删除会话。
 * 4. 清零未读数量。
 *
 * 安全规则：
 * 当前用户 ID 只从 JWT token 中解析，前端不能传 userId。
 */
@RestController
@RequestMapping("/conversation")
public class ConversationController {

    private final ConversationService conversationService;

    public ConversationController(ConversationService conversationService) {
        this.conversationService = conversationService;
    }

    /**
     * 获取当前用户最近会话列表。
     *
     * 路径：GET /conversation/list
     */
    @GetMapping("/list")
    public Result<List<ConversationVO>> getConversationList(HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        return Result.success(conversationService.getConversationList(userId));
    }

    /**
     * 创建或获取已有会话。
     *
     * 路径：POST /conversation/create
     */
    @PostMapping("/create")
    public Result<ConversationEntity> createConversation(@Valid @RequestBody ConversationTargetDTO dto,
                                                         HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        ConversationEntity conversation = conversationService.createConversation(
                userId,
                dto.getTargetId(),
                dto.getTargetType()
        );
        return Result.success(conversation);
    }

    /**
     * 删除当前用户视角下的某个会话。
     *
     * 路径：DELETE /conversation/{targetId}?targetType=0
     */
    @DeleteMapping("/{targetId}")
    public Result<Void> deleteConversation(@PathVariable Long targetId,
                                           @RequestParam Integer targetType,
                                           HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        conversationService.deleteConversation(userId, targetId, targetType);
        return Result.success();
    }

    /**
     * 清零当前用户某个会话的未读数量。
     *
     * 路径：PUT /conversation/read
     */
    @PutMapping("/read")
    public Result<Void> clearUnreadCount(@Valid @RequestBody ConversationTargetDTO dto,
                                         HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        conversationService.clearUnreadCount(userId, dto.getTargetId(), dto.getTargetType());
        return Result.success();
    }

    /**
     * 从 Authorization 请求头中解析当前登录用户 ID。
     */
    private Long getCurrentUserId(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new RuntimeException("未登录，请先登录");
        }
        return JwtUtil.getUserIdFromToken(authorization.substring(7));
    }
}
