USE echo_chat;

-- 添加 is_ai_user 字段
ALTER TABLE `user` 
ADD COLUMN `is_ai_user` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '是否为AI用户：0=否, 1=是' AFTER `status`;

-- 插入 AI 用户 Miya
INSERT INTO `user` (`account_id`, `password`, `nickname`, `avatar`, `bio`, `echo_id`, `gender`, `status`, `is_ai_user`) VALUES
('ai_miya', '$2a$10$9YFxA7HP7iJa/WuEsc101uNNEDvC3vSEOwNGqPQxCFg37yGQFw8rS', 'Miya', '', '你好呀，我是你的智能助手 Miya，很高兴认识你！', 'echo_miya', 'female', 1, 1);

-- 查询 AI 用户
SELECT id, nickname, echo_id, is_ai_user FROM `user` WHERE is_ai_user = 1;