package com.echochat.vo;

import java.time.LocalDateTime;

/**
 * 群成员视图对象
 * 
 * ===========================================
 * 【老师讲解】为什么需要这个 VO？
 * ===========================================
 * 获取群成员列表时，前端需要展示：成员的用户信息 + 成员在群中的角色。
 * 
 * 如果直接返回 GroupMemberEntity：
 * 1. GroupMemberEntity 只有关系字段（groupId, userId, role...）
 * 2. 没有成员的昵称、头像等用户信息
 * 3. 前端需要额外请求获取成员的用户信息，性能差
 * 
 * 使用 GroupMemberVO 的好处：
 * 1. 组合成员关系信息和用户信息
 * 2. 前端一次请求就能获取所有需要的数据
 * 3. 隐藏不需要的字段（如 groupId，因为群ID已经知道）
 * 
 * ===========================================
 * 【老师讲解】为什么返回这些字段？
 * ===========================================
 * - userId：成员的用户ID，用于操作（如踢人、设管理员）
 * - nickname：成员昵称，显示在成员列表
 * - avatar：成员头像，显示在成员列表
 * - echoId：成员的 Echo ID，用于展示
 * - role：成员角色（0=成员, 1=管理员, 2=群主），用于显示身份标识
 * - groupNickname：群昵称（成员在群中的自定义昵称），如果为空则显示默认昵称
 * - status：成员在线状态，显示在线/离线
 * - joinedAt：加入时间，用于排序或显示
 * 
 * ===========================================
 * 【老师讲解】在 MVC 中的位置
 * ===========================================
 * Service → GroupMemberVO → Controller → JSON → 浏览器
 * 
 * VO 在 Service 层创建，然后传给 Controller，再序列化为 JSON 返回给前端。
 */
public class GroupMemberVO {

    /**
     * 成员用户ID
     * 
     * ===========================================
     * 【老师讲解】为什么需要返回？
     * ===========================================
     * 前端需要成员ID来：
     * - 移除成员（操作参数）
     * - 修改角色（操作参数）
     * - 查看成员资料
     * 
     * 这是成员的唯一标识。
     */
    private Long userId;

    /**
     * 成员昵称
     * 
     * ===========================================
     * 【老师讲解】为什么需要返回？
     * ===========================================
     * 昵称是成员的显示名称，用于成员列表展示。
     * 如果成员设置了群昵称，优先显示群昵称。
     */
    private String nickname;

    /**
     * 成员头像URL
     * 
     * ===========================================
     * 【老师讲解】为什么需要返回？
     * ===========================================
     * 头像用于成员列表展示，让用户更容易识别。
     */
    private String avatar;

    /**
     * 成员 Echo ID，用于展示和搜索
     */
    private String echoId;

    /**
     * 成员角色：0=成员, 1=管理员, 2=群主
     * 
     * ===========================================
     * 【老师讲解】为什么需要返回？
     * ===========================================
     * 不同角色有不同的权限标识：
     * - 群主：显示群主标识
     * - 管理员：显示管理员标识
     * - 普通成员：无特殊标识
     * 
     * 前端根据此字段显示角色图标。
     */
    private Integer role;

    /**
     * 群昵称（成员在群中的自定义昵称）
     * 
     * ===========================================
     * 【老师讲解】为什么需要返回？
     * ===========================================
     * 用户可以在群组中使用自定义昵称。
     * 如果为空，前端显示用户的默认昵称。
     */
    private String groupNickname;

    /**
     * 成员在线状态：0=离线, 1=在线
     * 
     * ===========================================
     * 【老师讲解】为什么需要返回？
     * ===========================================
     * 显示成员的在线状态，方便用户判断是否可以聊天。
     */
    private Integer status;

    /**
     * 加入时间
     * 
     * ===========================================
     * 【老师讲解】为什么需要返回？
     * ===========================================
     * 用于按加入时间排序成员列表。
     * 也可以显示"加入多久了"。
     */
    private LocalDateTime joinedAt;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public String getEchoId() {
        return echoId;
    }

    public void setEchoId(String echoId) {
        this.echoId = echoId;
    }

    public Integer getRole() {
        return role;
    }

    public void setRole(Integer role) {
        this.role = role;
    }

    public String getGroupNickname() {
        return groupNickname;
    }

    public void setGroupNickname(String groupNickname) {
        this.groupNickname = groupNickname;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }

    public void setJoinedAt(LocalDateTime joinedAt) {
        this.joinedAt = joinedAt;
    }
}