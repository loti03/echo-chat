package com.echochat.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 会话目标请求 DTO。
 *
 * 用于创建会话、删除会话、清零未读数等接口。
 * 当前登录用户不允许由前端传入，后端统一从 JWT 中解析，避免伪造身份。
 */
@Data
public class ConversationTargetDTO {

    /**
     * 会话目标 ID。
     *
     * targetType = 0 时表示好友用户 ID。
     * targetType = 1 时表示群组 ID。
     */
    @NotNull(message = "会话目标ID不能为空")
    private Long targetId;

    /**
     * 会话目标类型。
     *
     * 0 = 私聊好友会话。
     * 1 = 群聊会话。
     */
    @NotNull(message = "会话目标类型不能为空")
    private Integer targetType;
}
