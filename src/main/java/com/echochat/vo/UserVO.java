package com.echochat.vo;

import java.time.LocalDateTime;

/**
 * 用户视图对象
 * 
 * ===========================================
 * 【老师讲解】为什么需要这个 VO？
 * ===========================================
 * 查询用户信息时，前端需要展示：昵称、头像、签名等。
 * 
 * 如果直接返回 UserEntity：
 * 1. 密码会泄露（password 字段）
 * 2. 数据库内部字段不需要返回（createdAt, updatedAt）
 * 3. 某些字段可能涉及隐私（phone, birthYear）
 * 
 * 使用 UserVO 的好处：
 * 1. 隐藏敏感信息（密码、手机号等）
 * 2. 只返回前端需要的字段
 * 3. 可以自定义字段格式（如时间格式）
 * 
 * ===========================================
 * 【老师讲解】为什么返回这些字段？
 * ===========================================
 * - id：用户唯一标识，前端需要用于各种操作
 * - accountId：账号（脱敏显示，如"138****1111"）
 * - nickname：昵称，显示在界面上
 * - avatar：头像URL，显示用户头像
 * - bio：个人签名，展示用户个性
 * - echoId：EchoID，用于添加好友
 * - gender：性别，可选展示
 * - birthYear：出生年份，可选展示
 * - status：在线状态，用于显示在线/离线
 * 
 * ===========================================
 * 【老师讲解】为什么不能返回数据库全部字段？
 * ===========================================
 * ❌ 安全风险：password 字段绝对不能返回
 * ❌ 隐私泄露：phone 字段可能涉及用户隐私
 * ❌ 数据冗余：createdAt, updatedAt 对前端没用
 * ❌ 字段格式：数据库字段名可能不符合前端规范
 * 
 * ===========================================
 * 【老师讲解】哪些字段属于隐私信息？
 * ===========================================
 * - password：密码，绝对不能返回
 * - phone：手机号，需要脱敏处理（如"138****1111"）
 * - birthYear：出生年份，部分用户不想公开
 * - gender：性别，部分用户不想公开
 * 
 * ===========================================
 * 【老师讲解】在 MVC 中的位置
 * ===========================================
 * Service → UserVO → Controller → JSON → 浏览器
 * 
 * VO 在 Service 层创建，然后传给 Controller，再序列化为 JSON 返回给前端。
 */
public class UserVO {

    /**
     * 用户ID
     * 
     * ===========================================
     * 【老师讲解】为什么需要返回？
     * ===========================================
     * 前端需要用户ID来：
     * - 发送消息（senderId）
     * - 添加好友（friendId）
     * - 查看资料（userId）
     * 
     * 这是用户的唯一标识。
     */
    private Long id;

    /**
     * 账号（手机号或邮箱，脱敏显示）
     * 
     * ===========================================
     * 【老师讲解】为什么需要脱敏？
     * ===========================================
     * 手机号是敏感信息，不能完全暴露。
     * 显示格式：138****1111 或 ****@xxx.com
     * 在 Service 层进行脱敏处理。
     */
    private String accountId;

    /**
     * 昵称
     * 
     * ===========================================
     * 【老师讲解】为什么需要返回？
     * ===========================================
     * 昵称是用户的显示名称，用于界面展示。
     * 所有用户列表都需要显示昵称。
     */
    private String nickname;

    /**
     * 头像URL
     * 
     * ===========================================
     * 【老师讲解】为什么需要返回？
     * ===========================================
     * 头像用于界面展示，让用户更容易识别。
     * 如果为空，前端显示默认头像。
     */
    private String avatar;

    /**
     * 个人签名
     * 
     * ===========================================
     * 【老师讲解】为什么需要返回？
     * ===========================================
     * 签名是用户的个人介绍，展示个性。
     * 在个人资料页面显示。
     */
    private String bio;

    /**
     * EchoID（用户自定义的唯一ID）
     * 
     * ===========================================
     * 【老师讲解】为什么需要返回？
     * ===========================================
     * EchoID 是用户自定义的ID，用于添加好友。
     * 用户可以通过 EchoID 搜索好友。
     */
    private String echoId;

    /**
     * 性别：male/female/other
     * 
     * ===========================================
     * 【老师讲解】为什么是可选的？
     * ===========================================
     * 用户可能不想公开自己的性别。
     * 如果为空，前端不显示性别信息。
     */
    private String gender;

    /**
     * 出生年份
     * 
     * ===========================================
     * 【老师讲解】为什么只返回年份？
     * ===========================================
     * 保护用户隐私，不暴露具体生日。
     * 用户可以选择不填写，此时为 null。
     */
    private Integer birthYear;

    /**
     * 状态：0=离线, 1=在线
     * 
     * ===========================================
     * 【老师讲解】为什么需要返回？
     * ===========================================
     * 前端需要显示用户的在线状态：
     * - 在线：绿色圆点
     * - 离线：灰色圆点
     * 
     * 用于好友列表和会话列表。
     */
    private Integer status;

    /**
     * 背景图配置（JSON格式）
     * 
     * ===========================================
     * 【老师讲解】为什么需要返回？
     * ===========================================
     * - 用户自定义的聊天背景图配置
     * - 前端需要在登录后加载用户的背景图设置
     * - 格式：{"type": "none"|"color"|"image", "value": "..."}
     */
    private String background;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getAccountId() {
        return accountId;
    }

    public void setAccountId(String accountId) {
        this.accountId = accountId;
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

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public String getEchoId() {
        return echoId;
    }

    public void setEchoId(String echoId) {
        this.echoId = echoId;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public Integer getBirthYear() {
        return birthYear;
    }

    public void setBirthYear(Integer birthYear) {
        this.birthYear = birthYear;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getBackground() {
        return background;
    }

    public void setBackground(String background) {
        this.background = background;
    }
}
