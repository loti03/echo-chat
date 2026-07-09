-- 添加群聊备注字段
ALTER TABLE `group_member` 
ADD COLUMN `remark` VARCHAR(50) DEFAULT NULL COMMENT '用户对群组的备注名';
