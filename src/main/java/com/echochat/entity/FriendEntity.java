package com.echochat.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 好友关系实体类
 * 
 * ===========================================
 * 【老师讲解】为什么需要这个类？
 * ===========================================
 * 好友关系是聊天系统的核心功能之一：
 * - 用户需要添加好友才能进行私聊
 * - 需要记录好友之间的关系设置（备注、置顶、免打扰等）
 * - 需要记录好友添加时间
 * 
 * Entity 的作用就是把数据库中的好友关系记录，变成 Java 中的对象。
 * 
 * ===========================================
 * 【老师讲解】和数据库的关系
 * ===========================================
 * 本类对应数据库中的 `friend` 表，是一对一的映射关系：
 * 
 * MySQL friend 表的一行记录
 *       ↓
 *  FriendEntity 对象的一个实例
 * 
 * ===========================================
 * 【老师讲解】双向好友关系
 * ===========================================
 * 好友关系是双向的：
 * - 用户A 添加 用户B 为好友
 * - 会创建两条记录：A→B 和 B→A
 * - 这样双方都能在好友列表中看到对方
 * 
 * 好处：
 * - 查询好友列表时，只需要查询自己的记录
 * - 可以设置不同的备注（A 对 B 的备注 和 B 对 A 的备注可以不同）
 * - 可以设置不同的免打扰状态
 */
@Data
@TableName("friend")
public class FriendEntity {

    /**
     * 主键ID
     * 
     * ===========================================
     * 【老师讲解】@TableId 注解
     * ===========================================
     * - value = "id"：指定数据库列名是 id
     * - type = IdType.AUTO：数据库自动生成主键值（自增）
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 用户ID（当前用户）
     * 
     * ===========================================
     * 【老师讲解】字段含义
     * ===========================================
     * 表示谁的好友列表中的记录。
     * 例如：userId=1, friendId=2 表示用户1的好友列表中有用户2。
     */
    @TableField("user_id")
    private Long userId;

    /**
     * 好友ID（对方用户）
     * 
     * ===========================================
     * 【老师讲解】字段含义
     * ===========================================
     * 表示好友是谁。
     * 例如：userId=1, friendId=2 表示用户1的好友是用户2。
     */
    @TableField("friend_id")
    private Long friendId;

    /**
     * 备注名
     * 
     * ===========================================
     * 【老师讲解】字段含义
     * ===========================================
     * 用户对好友的自定义称呼。
     * 例如：好友的昵称是"张三"，用户可以设置备注为"大学同学"。
     * 
     * 备注名优先于昵称显示。
     */
    @TableField("remark")
    private String remark;

    /**
     * 是否置顶：0=否, 1=是
     * 
     * ===========================================
     * 【老师讲解】字段含义
     * ===========================================
     * 置顶的好友会显示在好友列表的最前面。
     * 方便用户快速找到重要的好友。
     */
    @TableField("pinned")
    private Integer pinned;

    /**
     * 是否免打扰：0=否, 1=是
     * 
     * ===========================================
     * 【老师讲解】字段含义
     * ===========================================
     * 开启免打扰后，该好友的消息不会有通知提醒。
     * 适用于消息较多但不需要及时回复的好友。
     */
    @TableField("muted")
    private Integer muted;

    /**
     * 是否特别关注：0=否, 1=是
     * 
     * ===========================================
     * 【老师讲解】字段含义
     * ===========================================
     * 特别关注的好友发送消息时会有强提醒。
     * 适用于重要的好友（如家人、上司）。
     */
    @TableField("alert")
    private Integer alert;

    /**
     * 创建时间（好友添加时间）
     * 
     * ===========================================
     * 【老师讲解】字段含义
     * ===========================================
     * 记录好友添加的时间。
     * 用于好友列表的排序（最新添加的在前面）。
     */
    @TableField("created_at")
    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getFriendId() {
        return friendId;
    }

    public void setFriendId(Long friendId) {
        this.friendId = friendId;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public Integer getPinned() {
        return pinned;
    }

    public void setPinned(Integer pinned) {
        this.pinned = pinned;
    }

    public Integer getMuted() {
        return muted;
    }

    public void setMuted(Integer muted) {
        this.muted = muted;
    }

    public Integer getAlert() {
        return alert;
    }

    public void setAlert(Integer alert) {
        this.alert = alert;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}