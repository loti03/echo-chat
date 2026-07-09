package com.echochat.service;

import com.echochat.entity.ConversationEntity;
import com.echochat.entity.MessageEntity;
import com.echochat.vo.ConversationVO;

import java.util.List;

/**
 * 会话服务接口。
 *
 * 会话模块负责“最近会话”列表：
 * 1. 查询当前用户的最近会话。
 * 2. 创建或打开一个会话。
 * 3. 发送消息后同步最后一条消息和未读数。
 * 4. 删除会话。
 * 5. 清零未读数量。
 */
public interface ConversationService {

    /**
     * 查询当前用户的最近会话列表。
     *
     * @param userId 当前登录用户 ID
     * @return 带有会话目标信息的 VO 列表
     */
    List<ConversationVO> getConversationList(Long userId);

    /**
     * 创建或获取已有会话。
     *
     * @param userId 当前登录用户 ID
     * @param targetId 会话目标 ID
     * @param targetType 会话目标类型：0=私聊，1=群聊
     * @return 会话实体
     */
    ConversationEntity createConversation(Long userId, Long targetId, Integer targetType);

    /**
     * 更新会话最后消息。
     *
     * 该方法保留给后续模块使用；本次发送消息后主要调用 syncAfterMessage。
     */
    ConversationEntity updateConversation(Long userId, Long targetId, Integer targetType, Long lastMsgId, String lastMsgContent);

    /**
     * 根据新消息同步相关用户的会话记录。
     *
     * 私聊：更新发送者和接收者各自的会话。
     * 群聊：更新所有群成员的会话。
     */
    void syncAfterMessage(MessageEntity message);

    /**
     * 删除当前用户的某个会话。
     */
    void deleteConversation(Long userId, Long targetId, Integer targetType);

    /**
     * 清零当前用户某个会话的未读数量。
     */
    void clearUnreadCount(Long userId, Long targetId, Integer targetType);
}
