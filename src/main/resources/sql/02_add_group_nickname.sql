USE echo_chat;

ALTER TABLE `group_member`
ADD COLUMN `group_nickname` VARCHAR(50) DEFAULT NULL COMMENT '群昵称（成员在群中的自定义昵称）' AFTER `role`;