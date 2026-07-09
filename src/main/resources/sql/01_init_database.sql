/**
 * Echo Chat 数据库初始化脚本
 * 
 * 为什么存在？
 * 1. 定义项目所需的所有数据表结构
 * 2. 提供数据库版本管理和迁移的基础
 * 
 * 数据库设计思路：
 * - 用户是核心实体，所有功能围绕用户展开
 * - 好友关系需要记录个性化设置（备注、置顶等）
 * - 消息需要持久化存储，支持历史记录查看
 * - WebSocket 负责实时通信，数据库负责持久化
 */

-- ============================================
-- 第一部分：创建数据库
-- ============================================

-- 如果数据库已存在则删除（开发环境使用，生产环境请注释）
DROP DATABASE IF EXISTS echo_chat;

-- 创建数据库，指定字符集为 UTF-8
CREATE DATABASE echo_chat 
    DEFAULT CHARACTER SET utf8mb4 
    DEFAULT COLLATE utf8mb4_unicode_ci;

-- 切换到当前数据库
USE echo_chat;


-- ============================================
-- 第二部分：User 用户表
-- ============================================

/**
 * 用户表 - 存储所有用户的基本信息
 * 
 * 为什么存在？
 * - 用户是系统的核心实体
 * - 需要存储登录凭证和个人资料
 * 
 * 什么时候使用？
 * - 登录时验证账号密码
 * - 注册时创建新用户
 * - 查看个人资料时查询
 * - 搜索用户时查询
 * 
 * 关联表：
 * - Friend（好友关系）
 * - FriendRequest（好友请求）
 * - Message（消息）
 * - Conversation（会话）
 * - ChatGroup（群组，通过 GroupMember）
 */
CREATE TABLE `user` (
    /**
     * 主键：用户唯一标识
     * 使用 BIGINT + 自增，支持大量用户
     */
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户ID，主键',
    
    /**
     * 账号：用于登录，可以是手机号或邮箱
     * 必须唯一，不允许为空
     */
    `account_id` VARCHAR(64) NOT NULL COMMENT '账号（手机号/邮箱），用于登录',
    
    /**
     * 密码：用户登录密码
     * 使用 BCrypt 加密存储，长度留有余地
     */
    `password` VARCHAR(128) NOT NULL COMMENT '密码（BCrypt加密存储）',
    
    /**
     * 昵称：用户显示名称
     * 最大20个字符
     */
    `nickname` VARCHAR(20) NOT NULL COMMENT '昵称，显示名称',
    
    /**
     * 头像：用户头像图片URL
     * 存储图片路径或 CDN 地址
     */
    `avatar` VARCHAR(255) DEFAULT '' COMMENT '头像URL',
    
    /**
     * 个人简介：用户自我介绍
     * 最大80个字符
     */
    `bio` VARCHAR(80) DEFAULT '' COMMENT '个人简介',
    
    /**
     * 手机号：用户联系方式
     * 可用于搜索好友
     */
    `phone` VARCHAR(20) DEFAULT '' COMMENT '手机号',
    
    /**
     * 邮箱：用户可选联系方式
     * 使用 NULL 作为默认值，避免唯一索引限制多个未填写邮箱的用户
     */
    `email` VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    
    /**
     * Echo ID：系统内唯一标识
     * 用于搜索和添加好友，类似微信号
     */
    `echo_id` VARCHAR(32) NOT NULL COMMENT 'Echo ID，系统内唯一标识',
    
    /**
     * 性别：用户性别
     * male=男, female=女, other=其他
     */
    `gender` VARCHAR(10) DEFAULT 'other' COMMENT '性别：male/female/other',
    
    /**
     * 出生年份：用于年龄统计
     * 整数类型，允许为空
     */
    `birth_year` INT DEFAULT NULL COMMENT '出生年份',
    
    /**
     * 在线状态：用户是否在线
     * 0=离线, 1=在线
     * 注：此字段主要作为持久化备份，实时状态由 WebSocket 维护
     */
    `status` TINYINT UNSIGNED DEFAULT 0 COMMENT '在线状态：0=离线, 1=在线',
    
    /**
     * 创建时间：用户注册时间
     * 自动设置为当前时间
     */
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    
    /**
     * 更新时间：最后修改时间
     * 自动更新为当前时间
     */
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

    -- 主键约束
    PRIMARY KEY (`id`),
    
    -- 唯一索引：账号必须唯一
    UNIQUE KEY `uk_account_id` (`account_id`),
    
    -- 唯一索引：Echo ID 必须唯一
    UNIQUE KEY `uk_echo_id` (`echo_id`),
    
    -- 唯一索引：邮箱填写后必须唯一，NULL 可重复
    UNIQUE KEY `uk_email` (`email`),
    
    -- 普通索引：手机号查询（用于搜索好友）
    KEY `idx_phone` (`phone`),
    
    -- 普通索引：昵称查询（用于搜索好友）
    KEY `idx_nickname` (`nickname`)

) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';


-- ============================================
-- 第三部分：Friend 好友关系表
-- ============================================

/**
 * 好友关系表 - 存储用户之间的好友关系
 * 
 * 为什么存在？
 * - 好友关系需要持久化存储
 * - 需要存储用户对好友的个性化设置（备注、置顶、免打扰）
 * 
 * 什么时候使用？
 * - 获取好友列表时查询
 * - 更新备注名时更新
 * - 切换置顶/免打扰时更新
 * - 删除好友时删除
 * 
 * 设计说明：
 * - user_id 表示"谁的好友列表"
 * - friend_id 表示"好友是谁"
 * - 这是单向关系，如果 A 是 B 的好友，B 也需要添加 A
 */
CREATE TABLE `friend` (
    /**
     * 主键：好友关系唯一标识
     */
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '好友关系ID，主键',
    
    /**
     * 用户ID：当前用户
     * 关联 user 表的 id 字段
     */
    `user_id` BIGINT UNSIGNED NOT NULL COMMENT '当前用户ID',
    
    /**
     * 好友ID：好友用户
     * 关联 user 表的 id 字段
     */
    `friend_id` BIGINT UNSIGNED NOT NULL COMMENT '好友用户ID',
    
    /**
     * 备注名：用户给好友设置的备注
     * 最大20个字符
     */
    `remark` VARCHAR(20) DEFAULT '' COMMENT '备注名',
    
    /**
     * 置顶：是否置顶聊天
     * 0=不置顶, 1=置顶
     * 置顶的好友会显示在会话列表顶部
     */
    `pinned` TINYINT UNSIGNED DEFAULT 0 COMMENT '是否置顶：0=否, 1=是',
    
    /**
     * 免打扰：是否开启消息免打扰
     * 0=正常提醒, 1=免打扰
     */
    `muted` TINYINT UNSIGNED DEFAULT 0 COMMENT '是否免打扰：0=否, 1=是',
    
    /**
     * 特别关注：是否开启强提醒
     * 0=正常, 1=特别关注
     * 特别关注的消息会有更强的提醒效果
     */
    `alert` TINYINT UNSIGNED DEFAULT 0 COMMENT '是否特别关注：0=否, 1=是',
    
    /**
     * 创建时间：添加好友的时间
     */
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '添加好友时间',

    -- 主键约束
    PRIMARY KEY (`id`),
    
    -- 唯一约束：防止重复添加同一好友
    UNIQUE KEY `uk_user_friend` (`user_id`, `friend_id`),
    
    -- 外键约束：user_id 关联 user 表
    CONSTRAINT `fk_friend_user_id` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
    
    -- 外键约束：friend_id 关联 user 表
    CONSTRAINT `fk_friend_friend_id` FOREIGN KEY (`friend_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
    
    -- 普通索引：用于查询某用户的所有好友
    KEY `idx_user_id` (`user_id`),
    
    -- 普通索引：用于查询某好友的所有粉丝（谁加了我）
    KEY `idx_friend_id` (`friend_id`)

) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='好友关系表';


-- ============================================
-- 第四部分：FriendRequest 好友请求表
-- ============================================

/**
 * 好友请求表 - 存储好友请求记录
 * 
 * 为什么存在？
 * - 添加好友需要一个确认流程
 * - 需要跟踪请求状态（待确认/已同意/已拒绝）
 * 
 * 什么时候使用？
 * - 发送好友请求时插入
 * - 对方确认/拒绝时更新状态
 * - 查看待处理请求时查询
 * 
 * 状态说明：
 * - 0 = 待确认（pending）
 * - 1 = 已同意（accepted）
 * - 2 = 已拒绝（rejected）
 */
CREATE TABLE `friend_request` (
    /**
     * 主键：请求唯一标识
     */
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '请求ID，主键',
    
    /**
     * 发送者ID：发起请求的用户
     * 关联 user 表的 id 字段
     */
    `sender_id` BIGINT UNSIGNED NOT NULL COMMENT '请求发起者ID',
    
    /**
     * 接收者ID：接收请求的用户
     * 关联 user 表的 id 字段
     */
    `receiver_id` BIGINT UNSIGNED NOT NULL COMMENT '请求接收者ID',
    
    /**
     * 状态：请求当前状态
     * 0=待确认, 1=已同意, 2=已拒绝
     */
    `status` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '状态：0=待确认, 1=已同意, 2=已拒绝',
    
    /**
     * 附言：添加好友时的留言
     * 最大100个字符
     */
    `message` VARCHAR(100) DEFAULT '' COMMENT '请求附言',
    
    /**
     * 创建时间：发起请求的时间
     */
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '请求发起时间',
    
    /**
     * 更新时间：状态变更时间
     */
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

    -- 主键约束
    PRIMARY KEY (`id`),
    
    -- 唯一约束：防止重复发送相同请求
    UNIQUE KEY `uk_sender_receiver` (`sender_id`, `receiver_id`),
    
    -- 外键约束：sender_id 关联 user 表
    CONSTRAINT `fk_request_sender` FOREIGN KEY (`sender_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
    
    -- 外键约束：receiver_id 关联 user 表
    CONSTRAINT `fk_request_receiver` FOREIGN KEY (`receiver_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
    
    -- 普通索引：查询我发起的请求
    KEY `idx_sender_id` (`sender_id`),
    
    -- 普通索引：查询我收到的请求（按时间倒序）
    KEY `idx_receiver_id` (`receiver_id`)

) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='好友请求表';


-- ============================================
-- 第五部分：Message 消息表
-- ============================================

/**
 * 消息表 - 存储聊天消息记录
 * 
 * 为什么存在？
 * - 聊天消息需要持久化存储
 * - 支持消息历史查看
 * - 支持消息已读状态跟踪
 * 
 * 什么时候使用？
 * - 发送消息时插入
 * - 打开会话时加载历史消息
 * - 更新已读状态时更新
 * 
 * 类型说明：
 * - type = 0: 文本消息
 * - type = 1: 图片消息
 * - type = 2: 文件消息
 * 
 * 设计说明：
 * - sender_id 表示消息发送者
 * - receiver_id 表示消息接收者（可以是用户或群组）
 * - 通过 receiver_type 区分是私聊还是群聊
 */
CREATE TABLE `message` (
    /**
     * 主键：消息唯一标识
     * 使用 BIGINT 支持大量消息
     */
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '消息ID，主键',
    
    /**
     * 发送者ID：发送消息的用户
     * 关联 user 表的 id 字段
     */
    `sender_id` BIGINT UNSIGNED NOT NULL COMMENT '发送者ID',
    
    /**
     * 接收者ID：接收消息的用户或群组
     * 当 receiver_type=0 时指向用户ID
     * 当 receiver_type=1 时指向群组ID
     */
    `receiver_id` BIGINT UNSIGNED NOT NULL COMMENT '接收者ID（用户或群组）',
    
    /**
     * 接收者类型：区分私聊和群聊
     * 0 = 私聊（接收者是用户）
     * 1 = 群聊（接收者是群组）
     */
    `receiver_type` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '接收者类型：0=私聊, 1=群聊',
    
    /**
     * 消息类型：区分消息内容类型
     * 0 = 文本消息
     * 1 = 图片消息
     * 2 = 文件消息
     */
    `type` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '消息类型：0=文本, 1=图片, 2=文件',
    
    /**
     * 消息内容：文本消息内容或文件URL
     * 使用 TEXT 支持长消息
     */
    `content` TEXT COMMENT '消息内容',
    
    /**
     * 是否已读：消息是否被阅读
     * 0 = 未读
     * 1 = 已读
     */
    `is_read` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '是否已读：0=否, 1=是',
    
    /**
     * 创建时间：消息发送时间
     */
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发送时间',

    -- 主键约束
    PRIMARY KEY (`id`),
    
    -- 普通索引：用于查询与某用户的所有消息（私聊）
    KEY `idx_sender_id` (`sender_id`),
    KEY `idx_receiver_id` (`receiver_id`),
    
    -- 复合索引：查询某会话的消息历史（按时间排序）
    KEY `idx_conversation` (`sender_id`, `receiver_id`, `created_at`),
    
    -- 复合索引：查询群组消息（按时间排序）
    KEY `idx_group_message` (`receiver_id`, `receiver_type`, `created_at`),
    
    -- 外键约束：sender_id 关联 user 表
    CONSTRAINT `fk_message_sender` FOREIGN KEY (`sender_id`) REFERENCES `user` (`id`) ON DELETE CASCADE

) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='消息表';


-- ============================================
-- 第六部分：Conversation 会话表（可选优化表）
-- ============================================

/**
 * 会话表 - 优化会话列表查询性能
 * 
 * 为什么存在？
 * - 如果直接从 Message 表查询最后一条消息，性能较差
 * - 会话列表需要快速展示最近消息预览和未读数量
 * 
 * 什么时候使用？
 * - 加载会话列表时查询
 * - 发送新消息时更新
 * - 打开会话时重置未读数量
 * 
 * 设计说明：
 * - 这是优化表，不是必须的
 * - 每次发送消息时更新此表
 * - 打开会话时重置未读数量
 */
CREATE TABLE `conversation` (
    /**
     * 主键：会话唯一标识
     */
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '会话ID，主键',
    
    /**
     * 用户ID：会话所属用户
     * 关联 user 表的 id 字段
     */
    `user_id` BIGINT UNSIGNED NOT NULL COMMENT '会话所属用户ID',
    
    /**
     * 目标ID：会话对象（好友或群组）
     * 当 target_type=0 时指向用户ID
     * 当 target_type=1 时指向群组ID
     */
    `target_id` BIGINT UNSIGNED NOT NULL COMMENT '会话目标ID（好友或群组）',
    
    /**
     * 目标类型：区分好友会话和群会话
     * 0 = 好友会话
     * 1 = 群会话
     */
    `target_type` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '目标类型：0=好友, 1=群组',
    
    /**
     * 最后消息ID：最后一条消息的ID
     * 用于快速定位最后一条消息
     */
    `last_msg_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '最后一条消息ID',
    
    /**
     * 最后消息预览：最后一条消息的文本预览
     * 用于会话列表展示，最大200字符
     */
    `last_msg_content` VARCHAR(200) DEFAULT '' COMMENT '最后消息预览',
    
    /**
     * 未读数量：该会话的未读消息数
     */
    `unread_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '未读消息数',
    
    /**
     * 更新时间：最后有新消息的时间
     * 用于会话列表排序
     */
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

    -- 主键约束
    PRIMARY KEY (`id`),
    
    -- 唯一约束：每个用户与每个目标只能有一个会话
    UNIQUE KEY `uk_user_target` (`user_id`, `target_id`, `target_type`),
    
    -- 普通索引：查询某用户的所有会话（按更新时间排序）
    KEY `idx_user_updated` (`user_id`, `updated_at`),
    
    -- 外键约束：user_id 关联 user 表
    CONSTRAINT `fk_conversation_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE

) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='会话表（优化查询性能）';


-- ============================================
-- 第七部分：ChatGroup 群组表
-- ============================================

/**
 * 群组表 - 存储群组信息
 * 
 * 为什么存在？
 * - 前端数据中已经有群组概念
 * - 需要支持群聊功能
 * 
 * 什么时候使用？
 * - 创建群组时插入
 * - 查看群组资料时查询
 * - 发送群消息时使用
 */
CREATE TABLE `chat_group` (
    /**
     * 主键：群组唯一标识
     */
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '群组ID，主键',
    
    /**
     * 群组名称：群组显示名称
     * 最大50个字符
     */
    `name` VARCHAR(50) NOT NULL COMMENT '群组名称',
    
    /**
     * 群组头像：群组头像URL
     */
    `avatar` VARCHAR(255) DEFAULT '' COMMENT '群组头像URL',
    
    /**
     * 群组描述：群组简介
     * 最大200个字符
     */
    `description` VARCHAR(200) DEFAULT '' COMMENT '群组描述',
    
    /**
     * 创建者ID：群组创建者
     * 关联 user 表的 id 字段
     */
    `creator_id` BIGINT UNSIGNED NOT NULL COMMENT '创建者ID',
    
    /**
     * 成员数量：当前成员数量
     * 用于显示群人数
     */
    `member_count` INT UNSIGNED NOT NULL DEFAULT 1 COMMENT '成员数量',
    
    /**
     * 创建时间：群组创建时间
     */
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',

    -- 主键约束
    PRIMARY KEY (`id`),
    
    -- 普通索引：查询某用户创建的群组
    KEY `idx_creator_id` (`creator_id`),
    
    -- 外键约束：creator_id 关联 user 表
    CONSTRAINT `fk_group_creator` FOREIGN KEY (`creator_id`) REFERENCES `user` (`id`) ON DELETE CASCADE

) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='群组表';


-- ============================================
-- 第八部分：GroupMember 群组成员表
-- ============================================

/**
 * 群组成员表 - 存储群组成员关系
 * 
 * 为什么存在？
 * - 群组和用户是多对多关系
 * - 需要记录每个成员在群组中的角色
 * 
 * 什么时候使用？
 * - 加入群组时插入
 * - 查看群成员时查询
 * - 移除成员时删除
 * 
 * 角色说明：
 * - role = 0: 普通成员
 * - role = 1: 管理员
 * - role = 2: 群主（创建者）
 */
CREATE TABLE `group_member` (
    /**
     * 主键：成员关系唯一标识
     */
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '成员ID，主键',
    
    /**
     * 群组ID：所属群组
     * 关联 chat_group 表的 id 字段
     */
    `group_id` BIGINT UNSIGNED NOT NULL COMMENT '群组ID',
    
    /**
     * 用户ID：成员用户
     * 关联 user 表的 id 字段
     */
    `user_id` BIGINT UNSIGNED NOT NULL COMMENT '成员用户ID',
    
    /**
     * 角色：成员在群组中的角色
     * 0 = 普通成员
     * 1 = 管理员
     * 2 = 群主
     */
    `role` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '角色：0=成员, 1=管理员, 2=群主',
    
    /**
     * 群昵称：成员在群中的自定义昵称
     */
    `group_nickname` VARCHAR(50) DEFAULT NULL COMMENT '群昵称（成员在群中的自定义昵称）',
    
    /**
     * 加入时间：加入群组的时间
     */
    `joined_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',

    -- 主键约束
    PRIMARY KEY (`id`),
    
    -- 唯一约束：防止重复加入同一群组
    UNIQUE KEY `uk_group_user` (`group_id`, `user_id`),
    
    -- 普通索引：查询某群组的所有成员
    KEY `idx_group_id` (`group_id`),
    
    -- 普通索引：查询某用户加入的所有群组
    KEY `idx_user_id` (`user_id`),
    
    -- 外键约束：group_id 关联 chat_group 表
    CONSTRAINT `fk_member_group` FOREIGN KEY (`group_id`) REFERENCES `chat_group` (`id`) ON DELETE CASCADE,
    
    -- 外键约束：user_id 关联 user 表
    CONSTRAINT `fk_member_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE

) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='群组成员表';


-- ============================================
-- 第九部分：初始化测试数据（可选）
-- ============================================

/**
 * 以下是测试数据，用于开发测试
 * 实际使用时可以注释掉
 */

-- 插入测试用户（密码都是 123456，使用 BCrypt 加密）
INSERT INTO `user` (`account_id`, `password`, `nickname`, `avatar`, `bio`, `phone`, `email`, `echo_id`, `gender`, `birth_year`, `status`) VALUES
('13800001111', '$2a$10$9YFxA7HP7iJa/WuEsc101uNNEDvC3vSEOwNGqPQxCFg37yGQFw8rS', '林小夏', '', '分享生活的每一刻', '+86 138 0000 1111', NULL, 'echo_linxiaxia', 'female', 1995, 1),
('13800002222', '$2a$10$9YFxA7HP7iJa/WuEsc101uNNEDvC3vSEOwNGqPQxCFg37yGQFw8rS', '林小雨', '', '热爱摄影 & 旅行', '+86 138 0000 2222', NULL, 'echo_lxy', 'female', 1996, 1),
('13900001111', '$2a$10$9YFxA7HP7iJa/WuEsc101uNNEDvC3vSEOwNGqPQxCFg37yGQFw8rS', '陈建国', '', '程序员 / 咖啡爱好者', '+86 139 0000 1111', NULL, 'echo_chenjg', 'male', 1990, 0);

-- 插入好友关系
INSERT INTO `friend` (`user_id`, `friend_id`, `remark`, `pinned`, `muted`, `alert`) VALUES
(1, 2, '', 0, 0, 0),
(1, 3, '工作搭档', 1, 0, 1);

-- 插入群组
INSERT INTO `chat_group` (`name`, `description`, `creator_id`, `member_count`) VALUES
('项目组 Echo', '5 人群组', 1, 5);

-- 插入群组成员
INSERT INTO `group_member` (`group_id`, `user_id`, `role`) VALUES
(1, 1, 2),
(1, 2, 0),
(1, 3, 1);


-- ============================================
-- 第十部分：表关系总览
-- ============================================

/**
 * 数据库表关系总览：
 * 
 * User (用户表)
 * ├── 1:N ──> Friend (好友关系表)
 * │             └── N:1 ──> User (好友用户)
 * ├── 1:N ──> FriendRequest (好友请求表)
 * │             └── N:1 ──> User (接收者用户)
 * ├── 1:N ──> Message (消息表) - 作为发送者
 * │             └── N:1 ──> User (接收者用户)
 * ├── 1:N ──> Conversation (会话表)
 * ├── 1:N ──> ChatGroup (群组表) - 作为创建者
 * └── N:M ──> ChatGroup (群组表) - 作为成员，通过 GroupMember
 * 
 * ChatGroup (群组表)
 * └── 1:N ──> GroupMember (群组成员表)
 *              └── N:1 ──> User (成员用户)
 * 
 * Message (消息表)
 * └── receiver_type 区分私聊和群聊
 *     - receiver_type=0: 私聊，receiver_id 指向用户ID
 *     - receiver_type=1: 群聊，receiver_id 指向群组ID
 */
