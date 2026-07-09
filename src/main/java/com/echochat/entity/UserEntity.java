package com.echochat.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;

/**
 * 用户实体类
 * 
 * ===========================================
 * 【老师讲解】为什么这个类存在？
 * ===========================================
 * 用户是聊天系统的核心，所有功能都围绕用户展开：
 * - 登录需要验证用户账号密码
 * - 聊天需要知道谁发送了消息
 * - 好友关系需要知道谁和谁是好友
 * 
 * Entity 的作用就是把数据库中的用户记录，变成 Java 中的对象，
 * 这样我们就可以用面向对象的方式来操作数据了。
 * 
 * ===========================================
 * 【老师讲解】属于MVC哪一层？
 * ===========================================
 * Entity 属于 Model 层（模型层）。
 * 
 * MVC 三层架构：
 * ┌──────────────┐
 * │   View       │ ← 视图层（前端页面）
 * ├──────────────┤
 * │ Controller   │ ← 控制层（接收请求、返回响应）
 * ├──────────────┤
 * │   Model      │ ← 模型层（数据和业务逻辑）
 * │   ├── Entity │ ← 数据模型（映射数据库）
 * │   └── Service│ ← 业务逻辑
 * └──────────────┘
 * 
 * Entity 是 Model 层中最底层的部分，专门负责数据持久化。
 * 
 * ===========================================
 * 【老师讲解】和数据库是什么关系？
 * ===========================================
 * 本类对应数据库中的 `user` 表，是一对一的映射关系：
 * 
 * MySQL user 表的一行记录
 *       ↓
 *  UserEntity 对象的一个实例
 * 
 * 表的每一列 → Entity 的每一个字段
 * 表的每一行 → Entity 的一个对象
 * 
 * ===========================================
 * 【老师讲解】什么时候会被使用？
 * ===========================================
 * 1. 用户登录时：查询数据库，返回 UserEntity 对象
 * 2. 用户注册时：创建 UserEntity 对象，插入数据库
 * 3. 查看个人资料时：查询数据库，返回 UserEntity 对象
 * 4. 搜索好友时：查询数据库，返回匹配的 UserEntity 列表
 */
@TableName("user")
public class UserEntity {

    /**
     * 用户ID，主键
     * 
     * ===========================================
     * 【老师讲解】@TableId 注解
     * ===========================================
     * - 为什么存在？告诉 MyBatis Plus 哪个字段是数据库的主键
     * - 底层作用？MyBatis Plus 用它来生成 `WHERE id = ?` 这样的查询条件
     * - value = "id"：指定数据库列名是 id
     * - type = IdType.AUTO：数据库自动生成主键值（自增）
     * 
     * ===========================================
     * 【老师讲解】数据库设计原因
     * ===========================================
     * - 使用 BIGINT 类型：支持最多 922 亿用户，足够用了
     * - 自增主键：数据库自动分配ID，简单可靠，性能好
     * - 主键唯一：每个用户有唯一的标识
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 账号（手机号/邮箱），用于登录
     * 
     * ===========================================
     * 【老师讲解】@TableField 注解
     * ===========================================
     * - 为什么存在？指定 Java 字段名和数据库列名的映射关系
     * - 当 Java 字段名和数据库列名一致时可以省略
     * - 这里 accountId（驼峰）对应 account_id（下划线），所以必须指定
     * 
     * ===========================================
     * 【老师讲解】数据库设计原因
     * ===========================================
     * - 用户需要通过账号密码登录系统
     * - 账号必须唯一（数据库有唯一索引）
     * - 支持手机号或邮箱作为账号
     */
    @TableField("account_id")
    private String accountId;

    /**
     * 密码（BCrypt加密存储）
     * 
     * ===========================================
     * 【老师讲解】数据库设计原因
     * ===========================================
     * - 密码必须加密存储，绝对不能明文保存！
     * - BCrypt 是安全的密码哈希算法，自带随机盐值
     * - VARCHAR(128) 足够存储 BCrypt 加密后的字符串（约60字符）
     * 
     * ===========================================
     * 【老师讲解】@JsonIgnore 注解
     * ===========================================
     * @JsonIgnore 告诉 Jackson 在序列化时忽略这个字段。
     * 
     * 作用：
     * - 将 UserEntity 转换为 JSON 时，password 字段不会出现在 JSON 中
     * - 不需要手动设置 password = null
     * - 防止密码泄露到前端
     * 
     * 如果没有 @JsonIgnore：
     * - password 会被序列化为 JSON 的一部分
     * - 即使是加密后的密码，也可能被暴力破解
     * - 前端不需要密码，只需要用户的公开信息
     */
    @TableField("password")
    @JsonIgnore
    private String password;

    /**
     * 昵称，显示名称
     * 
     * ===========================================
     * 【老师讲解】数据库设计原因
     * ===========================================
     * - 用户需要一个展示名称，比如"林小夏"
     * - 昵称可以重复，不像账号那样要求唯一
     * - 限制 20 个字符，防止过长影响界面显示
     */
    @TableField("nickname")
    private String nickname;

    /**
     * 头像URL
     * 
     * ===========================================
     * 【老师讲解】数据库设计原因
     * ===========================================
     * - 用户可以上传自定义头像
     * - 存储图片路径或 CDN 地址（不是直接存图片文件）
     * - 默认为空字符串，不是 NULL，避免空指针问题
     */
    @TableField("avatar")
    private String avatar;

    /**
     * 个人简介
     * 
     * ===========================================
     * 【老师讲解】数据库设计原因
     * ===========================================
     * - 用户可以写自我介绍，比如"热爱摄影 & 旅行"
     * - 限制 80 个字符，适合简短的个人描述
     */
    @TableField("bio")
    private String bio;

    /**
     * 手机号
     * 
     * ===========================================
     * 【老师讲解】数据库设计原因
     * ===========================================
     * - 用于联系用户和搜索好友
     * - 可选字段，用户可以选择是否公开
     * - 使用 VARCHAR 而不是 INT：手机号可能有 "+86" 前缀，不能用数字类型
     */
    @TableField("phone")
    private String phone;

    /**
     * 邮箱
     * 
     * ===========================================
     * 【老师讲解】数据库设计原因
     * ===========================================
     * - 用于接收通知和找回密码
     * - 可选字段，用户可以选择是否公开
     * - 使用 VARCHAR 类型存储邮箱地址
     */
    @TableField("email")
    private String email;

    /**
     * Echo ID，系统内唯一标识
     * 
     * ===========================================
     * 【老师讲解】数据库设计原因
     * ===========================================
     * - 类似微信号，用于搜索添加好友
     * - 比手机号更隐私，用户可以自定义
     * - 必须唯一（数据库有唯一索引）
     */
    @TableField("echo_id")
    private String echoId;

    /**
     * 性别：male/female/other
     * 
     * ===========================================
     * 【老师讲解】数据库设计原因
     * ===========================================
     * - 用户基本信息之一
     * - 使用字符串类型，比数字更直观（0/1/2不如male/female清楚）
     * - 默认值为 other，尊重用户隐私
     */
    @TableField("gender")
    private String gender;

    /**
     * 出生年份
     * 
     * ===========================================
     * 【老师讲解】数据库设计原因
     * ===========================================
     * - 用于年龄统计和显示
     * - 只存储年份，不存储具体日期，保护隐私
     * - 允许为空，表示用户不想透露
     * - 使用 Integer 类型，可以存 null
     */
    @TableField("birth_year")
    private Integer birthYear;

    /**
     * 在线状态：0=离线, 1=在线
     * 
     * ===========================================
     * 【老师讲解】数据库设计原因
     * ===========================================
     * - 需要展示用户在线状态
     * - 使用 TINYINT 类型，只占 1 字节，节省空间
     * - 注意：实时状态主要由 WebSocket 维护，数据库只作为持久化备份
     */
    @TableField("status")
    private Integer status;

    /**
     * 是否为AI用户：0=否, 1=是
     * 
     * ===========================================
     * 【老师讲解】为什么需要这个字段？
     * ===========================================
     * - 系统需要区分普通用户和AI用户
     * - 当消息接收者是AI用户时，需要调用AI API获取回复
     * - AI用户可以复用现有的用户查询和消息存储逻辑
     * - 设计模式：将AI用户作为特殊的系统用户，而不是创建独立的AI表
     * 
     * ===========================================
     * 【老师讲解】使用场景
     * ===========================================
     * - 在MessageServiceImpl.sendMessage()中判断接收者是否为AI用户
     * - 如果是AI用户，调用AiChatService获取回复
     * - AI回复也保存到message表，保持聊天记录完整
     */
    @TableField("is_ai_user")
    private Integer isAiUser;

    /**
     * 背景图配置（JSON格式）
     * 
     * ===========================================
     * 【老师讲解】为什么需要这个字段？
     * ===========================================
     * - 用户可以自定义聊天背景图
     * - 存储背景图类型和值：{"type": "none"|"color"|"image", "value": "..."}
     * - type="none"：无背景
     * - type="color"：纯色背景，value为颜色值（如#F2F2F7）
     * - type="image"：图片背景，value为图片URL
     * 
     * ===========================================
     * 【老师讲解】为什么用JSON格式？
     * ===========================================
     * - 背景图配置包含类型和值两个信息
     * - 使用JSON可以灵活扩展更多配置项
     * - 前端可以直接解析使用
     * - VARCHAR(500)足够存储常见的背景图配置
     */
    @TableField("background")
    private String background;

    /**
     * 创建时间
     * 
     * ===========================================
     * 【老师讲解】数据库设计原因
     * ===========================================
     * - 记录用户注册时间
     * - 使用 DATETIME 类型，精确到秒
     * - 自动设置为当前时间（DEFAULT CURRENT_TIMESTAMP）
     */
    @TableField("created_at")
    private LocalDateTime createdAt;

    /**
     * 更新时间
     * 
     * ===========================================
     * 【老师讲解】数据库设计原因
     * ===========================================
     * - 记录用户最后修改时间
     * - 自动更新为当前时间（ON UPDATE CURRENT_TIMESTAMP）
     * - 用于数据同步和缓存失效判断
     */
    @TableField("updated_at")
    private LocalDateTime updatedAt;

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

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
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

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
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

    public Integer getIsAiUser() {
        return isAiUser;
    }

    public void setIsAiUser(Integer isAiUser) {
        this.isAiUser = isAiUser;
    }

    public String getBackground() {
        return background;
    }

    public void setBackground(String background) {
        this.background = background;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
