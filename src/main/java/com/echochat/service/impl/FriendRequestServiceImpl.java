package com.echochat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.echochat.entity.FriendEntity;
import com.echochat.entity.FriendRequestEntity;
import com.echochat.entity.UserEntity;
import com.echochat.mapper.FriendMapper;
import com.echochat.mapper.FriendRequestMapper;
import com.echochat.mapper.UserMapper;
import com.echochat.service.ConversationService;
import com.echochat.service.FriendRequestService;
import com.echochat.vo.FriendRequestVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 好友申请服务实现类。
 *
 * 职责：
 * 1. 发送好友申请。
 * 2. 查询当前用户收到的待处理申请。
 * 3. 同意好友申请并创建双向好友关系。
 * 4. 拒绝好友申请。
 */
@Service
public class FriendRequestServiceImpl implements FriendRequestService {

    private final FriendRequestMapper friendRequestMapper;
    private final UserMapper userMapper;
    private final FriendMapper friendMapper;
    private final ConversationService conversationService;

    public FriendRequestServiceImpl(FriendRequestMapper friendRequestMapper,
                                    UserMapper userMapper,
                                    FriendMapper friendMapper,
                                    ConversationService conversationService) {
        this.friendRequestMapper = friendRequestMapper;
        this.userMapper = userMapper;
        this.friendMapper = friendMapper;
        this.conversationService = conversationService;
    } //构造函数，将依赖注入到字段中

    /**
     * 发送好友申请。
     *
     * 业务规则：
     * 1. 不能添加自己。
     * 2. 接收者必须存在。
     * 3. 已经是好友时不能重复申请。
     * 4. 同方向已有待处理申请时不能重复发送。
     * 5. 对方已经给自己发过待处理申请时，引导用户去申请列表处理。
     * 6. 如果历史申请已拒绝，可以重新发送，复用原记录并把状态改回待处理。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)//Spring 事务管理注解，加在类方法上，让这段代码变成一个数据库事务。
    public FriendRequestEntity sendRequest(Long senderId, Long receiverId, String message) {//发送好友申请，
        if (senderId == null || receiverId == null) {
            throw new RuntimeException("发送者或接收者不能为空");
        }
        if (senderId.equals(receiverId)) {
            throw new RuntimeException("不能添加自己为好友");
        }
        if (userMapper.selectById(receiverId) == null) {
            throw new RuntimeException("接收者不存在");
        }
        if (isFriend(senderId, receiverId)) {
            throw new RuntimeException("你们已经是好友");
        }
        if (hasPendingRequest(receiverId, senderId)) {
            throw new RuntimeException("对方已发送好友申请，请到好友申请中处理");
        }

        FriendRequestEntity existingRequest = findRequest(senderId, receiverId);//查询是否存在已发送的申请
        LocalDateTime now = LocalDateTime.now();//获取当前时间
        String safeMessage = message == null ? "" : message.trim();//处理空消息

        if (existingRequest != null) {
            if (Integer.valueOf(0).equals(existingRequest.getStatus())) {//0为已发送，1为已拒绝，2为已同意
                throw new RuntimeException("好友申请已发送，请等待对方处理");
            }
            existingRequest.setStatus(0);
            existingRequest.setMessage(safeMessage);
            existingRequest.setUpdatedAt(now);
            friendRequestMapper.updateById(existingRequest);
            return existingRequest;
        }

        FriendRequestEntity request = new FriendRequestEntity();
        request.setSenderId(senderId);
        request.setReceiverId(receiverId);
        request.setStatus(0);
        request.setMessage(safeMessage);
        request.setCreatedAt(now);
        request.setUpdatedAt(now);
        friendRequestMapper.insert(request);
        return request;
    }

    /**
     * 查询当前用户收到的待处理好友申请。
     */
    @Override
    public List<FriendRequestVO> getPendingRequests(Long userId) {
        LambdaQueryWrapper<FriendRequestEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FriendRequestEntity::getReceiverId, userId)
                .eq(FriendRequestEntity::getStatus, 0)
                .orderByDesc(FriendRequestEntity::getCreatedAt);

        List<FriendRequestEntity> requestEntities = friendRequestMapper.selectList(queryWrapper);
        List<FriendRequestVO> requestVOs = new ArrayList<>();

        for (FriendRequestEntity request : requestEntities) {
            FriendRequestVO requestVO = new FriendRequestVO();
            requestVO.setRequestId(request.getId());
            requestVO.setSenderId(request.getSenderId());
            requestVO.setStatus(request.getStatus());
            requestVO.setMessage(request.getMessage());
            requestVO.setCreatedAt(request.getCreatedAt());

            UserEntity sender = userMapper.selectById(request.getSenderId());
            if (sender != null) {
                requestVO.setSenderNickname(sender.getNickname());
                requestVO.setSenderAvatar(sender.getAvatar());
                requestVO.setSenderBio(sender.getBio());
            }

            requestVOs.add(requestVO);
        }

        return requestVOs;
    }

    /**
     * 同意好友申请。
     *
     * 使用事务保证“更新申请状态”和“创建双向好友关系”一起成功或一起回滚。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void acceptRequest(Long requestId, Long currentUserId) {
        FriendRequestEntity request = getPendingRequestForCurrentUser(requestId, currentUserId);

        request.setStatus(1);
        request.setUpdatedAt(LocalDateTime.now());
        friendRequestMapper.updateById(request);

        insertFriendIfAbsent(request.getSenderId(), request.getReceiverId(), request);
        insertFriendIfAbsent(request.getReceiverId(), request.getSenderId(), request);

        conversationService.createConversation(request.getSenderId(), request.getReceiverId(), 0);
        conversationService.createConversation(request.getReceiverId(), request.getSenderId(), 0);
    }

    /**
     * 拒绝好友申请。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rejectRequest(Long requestId, Long currentUserId) {
        FriendRequestEntity request = getPendingRequestForCurrentUser(requestId, currentUserId);
        request.setStatus(2);
        request.setUpdatedAt(LocalDateTime.now());
        friendRequestMapper.updateById(request);
    }

    @Override
    public List<FriendRequestEntity> getHistoryRequests(Long userId) {
        // TODO: 后续实现查询历史请求业务逻辑
        return null;
    }

    private FriendRequestEntity getPendingRequestForCurrentUser(Long requestId, Long currentUserId) {
        FriendRequestEntity request = friendRequestMapper.selectById(requestId);
        if (request == null) {
            throw new RuntimeException("好友请求不存在");
        }
        if (!Integer.valueOf(0).equals(request.getStatus())) {
            throw new RuntimeException("请求状态无效");
        }
        if (!request.getReceiverId().equals(currentUserId)) {
            throw new RuntimeException("无权处理该请求");
        }
        return request;
    }

    private boolean isFriend(Long userId, Long friendId) {
        LambdaQueryWrapper<FriendEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FriendEntity::getUserId, userId)
                .eq(FriendEntity::getFriendId, friendId);
        return friendMapper.selectCount(queryWrapper) > 0;
    }

    private boolean hasPendingRequest(Long senderId, Long receiverId) {
        LambdaQueryWrapper<FriendRequestEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FriendRequestEntity::getSenderId, senderId)
                .eq(FriendRequestEntity::getReceiverId, receiverId)
                .eq(FriendRequestEntity::getStatus, 0);
        return friendRequestMapper.selectCount(queryWrapper) > 0;
    }

    private FriendRequestEntity findRequest(Long senderId, Long receiverId) {
        LambdaQueryWrapper<FriendRequestEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FriendRequestEntity::getSenderId, senderId)
                .eq(FriendRequestEntity::getReceiverId, receiverId)
                .orderByDesc(FriendRequestEntity::getUpdatedAt)
                .last("LIMIT 1");
        List<FriendRequestEntity> requests = friendRequestMapper.selectList(queryWrapper);
        return requests.isEmpty() ? null : requests.get(0);
    }

    private void insertFriendIfAbsent(Long userId, Long friendId, FriendRequestEntity request) {
        if (isFriend(userId, friendId)) {
            return;
        }

        FriendEntity friend = new FriendEntity();
        friend.setUserId(userId);
        friend.setFriendId(friendId);
        friend.setRemark(null);
        friend.setPinned(0);
        friend.setMuted(0);
        friend.setAlert(0);
        friend.setCreatedAt(request.getCreatedAt() == null ? LocalDateTime.now() : request.getCreatedAt());
        friendMapper.insert(friend);
    }
}
