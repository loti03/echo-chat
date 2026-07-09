/**
 * AI 用户功能 - 数据库迁移脚本
 * 
 * 为什么添加这个字段？
 * - 需要区分普通用户和 AI 用户
 * - 当消息接收者是 AI 用户时，需要调用 AI API 获取回复
 * - 保持现有消息流程不变，只在特定条件下触发 AI 逻辑
 * 
 * 设计思路：
 * - 在 user 表中添加 is_ai_user 字段
 * - 值为 1 表示 AI 用户，0 表示普通用户
 * - AI 用户也需要有完整的用户信息（昵称、头像等）
 * - 这样可以复用现有的用户查询和消息存储逻辑
 */

USE echo_chat;

-- 在 user 表中添加 is_ai_user 字段
ALTER TABLE `user` 
ADD COLUMN `is_ai_user` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '是否为AI用户：0=否, 1=是' AFTER `status`;

-- 插入 AI 用户 Miya
-- avatar 字段设置为 agent头像.png 的路径
INSERT INTO `user` (`account_id`, `password`, `nickname`, `avatar`, `bio`, `echo_id`, `gender`, `status`, `is_ai_user`) VALUES
('ai_miya', '$2a$10$9YFxA7HP7iJa/WuEsc101uNNEDvC3vSEOwNGqPQxCFg37yGQFw8rS', 'Miya', '/uploads/avatars/agent头像.png', '你好呀，我是你的智能助手 Miya，很高兴认识你！', 'echo_miya', 'female', 1, 1);

-- 查询 AI 用户 ID（用于后续配置）
SELECT id, nickname, echo_id FROM `user` WHERE is_ai_user = 1;
