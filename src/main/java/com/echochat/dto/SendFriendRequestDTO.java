package com.echochat.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 发送好友申请 DTO。
 *
 * 为什么需要 DTO：
 * 1. 前端只需要告诉后端“我要加谁”和“附加留言”。
 * 2. 发送者 senderId 不能由前端传入，必须从 JWT 中解析，防止伪造身份。
 * 3. DTO 只暴露接口需要的字段，避免直接使用 Entity 带来的安全风险。
 */
@Data
public class SendFriendRequestDTO {

    /**
     * 接收好友申请的用户 ID。
     *
     * 这个 ID 来自 /friend/search 的搜索结果。
     */
    @NotNull(message = "接收者ID不能为空")
    private Long receiverId;

    /**
     * 好友申请留言。
     *
     * 留言可以为空；如果填写，最多 100 个字符，对应 friend_request.message 字段长度。
     */
    @Size(max = 100, message = "申请留言不能超过100个字符")
    private String message;
}
