package com.echochat.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.echochat.common.Result;
import com.echochat.dto.MarkAsReadDTO;
import com.echochat.dto.SendMessageDTO;
import com.echochat.entity.GroupMemberEntity;
import com.echochat.entity.MessageEntity;
import com.echochat.entity.UserEntity;
import com.echochat.mapper.GroupMemberMapper;
import com.echochat.mapper.UserMapper;
import com.echochat.service.MessageService;
import com.echochat.util.JwtUtil;
import com.echochat.vo.MessageVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 消息控制器
 * 
 * ===========================================
 * 【老师讲解】接口设计说明
 * ===========================================
 * 本 Controller 负责以下消息相关接口：
 * 
 * 1. POST   /message/send       - 发送消息
 * 2. GET    /message/history    - 获取历史消息
 * 3. PUT    /message/read       - 标记消息已读
 * 4. DELETE /message/{id}       - 删除消息
 * 5. GET    /message/unread     - 获取未读消息数量
 */
@RestController
@RequestMapping("/message")
public class MessageController {

    private final MessageService messageService;
    
    /**
     * 用户数据访问层（Mapper）
     * 
     * ===========================================
     * 【老师讲解】为什么需要 UserMapper？
     * ===========================================
     * 发送消息后需要返回完整的消息信息给前端，包括：
     * - 发送者昵称
     * - 发送者头像
     * 这些信息需要从 User 表查询。
     */
    private final UserMapper userMapper;
    
    private final GroupMemberMapper groupMemberMapper;

    public MessageController(MessageService messageService, UserMapper userMapper, GroupMemberMapper groupMemberMapper) {
        this.messageService = messageService;
        this.userMapper = userMapper;
        this.groupMemberMapper = groupMemberMapper;
    }

    /**
     * 发送消息接口（测试）
     * 
     * ===========================================
     * 【老师讲解】测试接口的目的
     * ===========================================
     * 此接口仅用于演示统一返回格式，不包含业务逻辑。
     * 
     * 路径：POST /message/send/test
     * 
     * @return Result<Void> 成功结果
     */
    @PostMapping("/send/test")
    public Result<Void> sendMessageTest() {
        // TODO: 后续实现发送消息接口
        // 当前仅测试统一返回格式
        return Result.success("发送消息测试成功");
    }

    /**
     * 发送消息接口
     * 
     * ===========================================
     * 【老师讲解】接口说明
     * ===========================================
     * 路径：POST /message/send
     * 
     * 请求头：
     * - Authorization: Bearer <JWT Token>
     * 
     * 请求体：
     * {
     *   "receiverId": 2,      // 接收者 ID（用户或群组）
     *   "receiverType": 0,    // 接收者类型（0=私聊, 1=群聊）
     *   "type": 0,            // 消息类型（0=文本, 1=图片, 2=文件）
     *   "content": "你好"     // 消息内容
     * }
     * 
     * 返回值：
     * {
     *   "code": 200,
     *   "message": "success",
     *   "data": {
     *     "id": 1,
     *     "senderId": 1,
     *     "senderNickname": "林小夏",
     *     "senderAvatar": "",
     *     "receiverId": 2,
     *     "receiverType": 0,
     *     "type": 0,
     *     "content": "你好",
     *     "isRead": 0,
     *     "createdAt": "2024-01-01T12:00:00"
     *   }
     * }
     * 
     * ===========================================
     * 【老师讲解】数据流向
     * ===========================================
     * 1. 前端发送 POST /message/send
     * 2. 请求头携带 Authorization: Bearer <token>
     * 3. 请求体包含 receiverId, receiverType, type, content
     * 4. 本接口从请求头提取 Token，解析出 senderId
     * 5. 调用 messageService.sendMessage(senderId, receiverId, receiverType, content)
     * 6. 查询发送者用户信息（昵称、头像）
     * 7. 将 MessageEntity 转换为 MessageVO
     * 8. 返回 Result.success(messageVO)
     * 
     * ===========================================
     * 【老师讲解】为什么 senderId 不从请求体获取？
     * ===========================================
     * 安全考虑：
     * - 如果允许前端指定 senderId，任何人都可以冒充他人发送消息
     * - senderId 必须从 JWT Token 中获取，确保身份真实
     * 
     * ===========================================
     * 【老师讲解】为什么返回 MessageVO 而不是 MessageEntity？
     * ===========================================
     * MessageEntity 只有消息字段：senderId, receiverId, content...
     * MessageVO 包含发送者信息：senderNickname, senderAvatar
     * 前端需要发送者信息来显示消息气泡。
     * 
     * @param sendMessageDTO 发送消息请求DTO
     * @param request HttpServletRequest 对象，用于获取请求头
     * @return Result<MessageVO> 包含消息信息的统一结果
     */
    @PostMapping("/send")
    public Result<MessageVO> sendMessage(@Valid @RequestBody SendMessageDTO sendMessageDTO, HttpServletRequest request) {
        // 1. 从请求头获取 Authorization
        String authorization = request.getHeader("Authorization");
        
        // 2. 验证 Token 是否存在且格式正确
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new RuntimeException("未登录，请先登录");
        }
        
        // 3. 提取 Token（去掉 "Bearer " 前缀）
        String token = authorization.substring(7);
        
        // 4. 解析 Token 获取当前用户 ID（发送者）
        Long senderId = JwtUtil.getUserIdFromToken(token);
        
        // 5. 调用 Service 发送消息
        // SendMessageDTO 包含：receiverId, receiverType, type, content
        MessageEntity message = messageService.sendMessage(
            senderId,
            sendMessageDTO.getReceiverId(),
            sendMessageDTO.getReceiverType(),
            sendMessageDTO.getType(),
            sendMessageDTO.getContent()
        );
        
        // 6. 查询发送者用户信息（用于构建 MessageVO）
        UserEntity sender = userMapper.selectById(senderId);
        
        // 7. 将 MessageEntity 转换为 MessageVO
        // MessageVO 包含发送者昵称和头像，方便前端显示
        MessageVO messageVO = new MessageVO();
        messageVO.setId(message.getId());
        messageVO.setSenderId(message.getSenderId());
        messageVO.setSenderNickname(sender != null ? sender.getNickname() : "");
        messageVO.setSenderAvatar(sender != null ? sender.getAvatar() : "");
        messageVO.setReceiverId(message.getReceiverId());
        messageVO.setReceiverType(message.getReceiverType());
        messageVO.setType(message.getType());
        messageVO.setContent(message.getContent());
        messageVO.setIsRead(message.getIsRead());
        messageVO.setCreatedAt(message.getCreatedAt());
        
        // 8. 返回成功结果
        return Result.success(messageVO);
    }

    /**
     * 获取历史消息接口（测试）
     * 
     * ===========================================
     * 【老师讲解】测试接口的目的
     * ===========================================
     * 此接口仅用于演示统一返回格式，不包含业务逻辑。
     * 
     * 路径：GET /message/history/test
     * 
     * @return Result<String> 包含测试数据
     */
    @GetMapping("/history/test")
    public Result<Void> getHistoryMessagesTest() {
        // TODO: 后续实现获取历史消息接口
        // 当前仅测试统一返回格式
        return Result.success("历史消息测试数据");
    }

    /**
     * 获取历史消息接口
     * 
     * ===========================================
     * 【老师讲解】接口说明
     * ===========================================
     * 路径：GET /message/history
     * 
     * 请求头：
     * - Authorization: Bearer <JWT Token>
     * 
     * 查询参数：
     * - targetId: 目标 ID（好友或群组），必填
     * - targetType: 目标类型（0=好友, 1=群组），必填
     * - page: 页码，默认0（从0开始）
     * - size: 每页数量，默认20
     * 
     * 返回值：
     * {
     *   "code": 200,
     *   "message": "success",
     *   "data": [
     *     {
     *       "id": 1,
     *       "senderId": 1,
     *       "senderNickname": "林小夏",
     *       "senderAvatar": "",
     *       "receiverId": 2,
     *       "receiverType": 0,
     *       "type": 0,
     *       "content": "你好",
     *       "isRead": 1,
     *       "createdAt": "2024-01-01T12:00:00"
     *     }
     *   ]
     * }
     * 
     * ===========================================
     * 【老师讲解】数据流向
     * ===========================================
     * 1. 前端发送 GET /message/history?targetId=2&targetType=0
     * 2. 请求头携带 Authorization: Bearer <token>
     * 3. 本接口从请求头提取 Token，解析出 userId
     * 4. 调用 messageService.getHistoryMessages(userId, targetId, targetType, page, size)
     * 5. 查询每条消息的发送者信息（昵称、头像）
     * 6. 将 MessageEntity 列表转换为 MessageVO 列表
     * 7. 返回 Result.success(messageVOList)
     * 
     * ===========================================
     * 【老师讲解】为什么 targetId 和 targetType 作为查询参数？
     * ===========================================
     * - GET 请求使用查询参数更符合 RESTful 规范
     * - 前端可以方便地构建 URL
     * - 缓存友好，相同参数的请求可以被浏览器缓存
     * 
     * @param request HttpServletRequest 对象，用于获取请求头
     * @param targetId 目标 ID（好友或群组）
     * @param targetType 目标类型（0=好友, 1=群组）
     * @param page 页码，默认0
     * @param size 每页数量，默认20
     * @return Result<List<MessageVO>> 包含历史消息列表的统一结果
     */
    @GetMapping("/history")
    public Result<List<MessageVO>> getHistoryMessages(HttpServletRequest request,
                                                      @RequestParam Long targetId,
                                                      @RequestParam Integer targetType,
                                                      @RequestParam(defaultValue = "0") Integer page,
                                                      @RequestParam(defaultValue = "20") Integer size) {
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
        
        // 5. 调用 Service 获取历史消息
        List<MessageEntity> messages = messageService.getHistoryMessages(userId, targetId, targetType, page, size);
        
        // 6. 将 MessageEntity 列表转换为 MessageVO 列表
        List<MessageVO> messageVOs = new java.util.ArrayList<>();
        for (MessageEntity message : messages) {
            MessageVO messageVO = new MessageVO();
            messageVO.setId(message.getId());
            messageVO.setSenderId(message.getSenderId());
            
            // 查询发送者信息
            UserEntity sender = userMapper.selectById(message.getSenderId());
            String senderNickname = sender != null ? sender.getNickname() : "";
            
            // 如果是群聊消息，优先使用群昵称
            if (message.getReceiverType() == 1) {
                LambdaQueryWrapper<GroupMemberEntity> memberQuery = new LambdaQueryWrapper<>();
                memberQuery.eq(GroupMemberEntity::getGroupId, message.getReceiverId())
                          .eq(GroupMemberEntity::getUserId, message.getSenderId());
                GroupMemberEntity member = groupMemberMapper.selectOne(memberQuery);
                if (member != null && member.getGroupNickname() != null && !member.getGroupNickname().isEmpty()) {
                    senderNickname = member.getGroupNickname();
                }
            }
            
            messageVO.setSenderNickname(senderNickname);
            messageVO.setSenderAvatar(sender != null ? sender.getAvatar() : "");
            
            messageVO.setReceiverId(message.getReceiverId());
            messageVO.setReceiverType(message.getReceiverType());
            messageVO.setType(message.getType());
            messageVO.setContent(message.getContent());
            messageVO.setIsRead(message.getIsRead());
            messageVO.setCreatedAt(message.getCreatedAt());
            
            messageVOs.add(messageVO);
        }
        
        // 7. 返回成功结果
        return Result.success(messageVOs);
    }

    /**
     * 标记消息已读接口（测试）
     * 
     * ===========================================
     * 【老师讲解】测试接口的目的
     * ===========================================
     * 此接口仅用于演示统一返回格式，不包含业务逻辑。
     * 
     * 路径：PUT /message/read/test
     * 
     * @return Result<Void> 成功结果
     */
    @PutMapping("/read/test")
    public Result<Void> markAsReadTest() {
        // TODO: 后续实现标记消息已读接口
        // 当前仅测试统一返回格式
        return Result.success("标记消息已读测试成功");
    }

    /**
     * 标记消息已读接口
     * 
     * ===========================================
     * 【老师讲解】接口说明
     * ===========================================
     * 路径：PUT /message/read
     * 
     * 请求头：
     * - Authorization: Bearer <JWT Token>
     * 
     * 请求体：
     * {
     *   "targetId": 2,      // 目标 ID（好友或群组），必填
     *   "targetType": 0     // 目标类型（0=好友, 1=群组），必填
     * }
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
     * 1. 前端发送 PUT /message/read
     * 2. 请求头携带 Authorization: Bearer <token>
     * 3. 请求体包含 targetId, targetType
     * 4. 本接口从请求头提取 Token，解析出 userId
     * 5. 调用 messageService.markAsRead(userId, targetId, targetType)
     * 6. 返回 Result.success()
     * 
     * ===========================================
     * 【老师讲解】为什么 userId 不从请求体获取？
     * ===========================================
     * 安全考虑：
     * - 如果允许前端指定 userId，任何人都可以替别人标记消息已读
     * - userId 必须从 JWT Token 中获取，确保身份真实
     * 
     * @param request HttpServletRequest 对象，用于获取请求头
     * @param markAsReadDTO 标记已读请求DTO
     * @return Result<Void> 成功结果
     */
    @PutMapping("/read")
    public Result<Void> markAsRead(HttpServletRequest request, @RequestBody MarkAsReadDTO markAsReadDTO) {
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
        
        // 5. 调用 Service 标记消息已读
        messageService.markAsRead(userId, markAsReadDTO.getTargetId(), markAsReadDTO.getTargetType());
        
        // 6. 返回成功结果
        return Result.success();
    }

    /**
     * 删除消息接口（测试）
     * 
     * ===========================================
     * 【老师讲解】测试接口的目的
     * ===========================================
     * 此接口仅用于演示统一返回格式，不包含业务逻辑。
     * 
     * 路径：DELETE /message/1/test
     * 
     * @return Result<Void> 成功结果
     */
    @DeleteMapping("/{id}/test")
    public Result<Void> deleteMessageTest() {
        // TODO: 后续实现删除消息接口
        // 当前仅测试统一返回格式
        return Result.success("删除消息测试成功");
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteMessage(@PathVariable("id") Long id, HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new RuntimeException("未登录，请先登录");
        }
        
        String token = authorization.substring(7);
        Long userId = JwtUtil.getUserIdFromToken(token);
        
        messageService.deleteMessage(id, userId);
        return Result.success("消息已删除");
    }

    /**
     * 获取未读消息数量接口（测试）
     * 
     * ===========================================
     * 【老师讲解】测试接口的目的
     * ===========================================
     * 此接口仅用于演示统一返回格式，不包含业务逻辑。
     * 
     * 路径：GET /message/unread/test
     * 
     * @return Result<Integer> 包含测试数据
     */
    @GetMapping("/unread/test")
    public Result<Integer> getUnreadCountTest() {
        // TODO: 后续实现获取未读消息数量接口
        // 当前仅测试统一返回格式
        return Result.success(0, "未读消息数量测试数据");
    }

    @GetMapping("/unread")
    public Result<Integer> getUnreadCount(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new RuntimeException("未登录，请先登录");
        }
        
        String token = authorization.substring(7);
        Long userId = JwtUtil.getUserIdFromToken(token);
        
        Integer count = messageService.getUnreadCount(userId);
        return Result.success(count);
    }
}
