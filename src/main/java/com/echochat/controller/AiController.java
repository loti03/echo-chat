package com.echochat.controller;

import com.echochat.common.Result;
import com.echochat.entity.UserEntity;
import com.echochat.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 助手控制器
 * 
 * ===========================================
 * 【老师讲解】为什么需要这个控制器？
 * ===========================================
 * - 提供 AI 用户信息查询接口
 * - 前端通过此接口获取 Miya 的用户信息
 * - 保持与普通用户接口的一致性
 * 
 * ===========================================
 * 【老师讲解】与其他控制器的区别
 * ===========================================
 * - UserController：处理普通用户的登录、注册、信息查询
 * - AiController：只处理 AI 用户相关的接口
 * - 不需要认证，所有用户都可以访问 AI 用户信息
 */
@RestController
@RequestMapping("/ai")
public class AiController {

    /**
     * 用户数据访问层
     * 用于查询 AI 用户信息
     */
    @Autowired
    private UserMapper userMapper;

    /**
     * 获取 AI 用户信息
     * 
     * ===========================================
     * 【老师讲解】业务逻辑
     * ===========================================
     * 1. 查询 is_ai_user = 1 的用户
     * 2. 返回用户信息（不含密码）
     * 3. 如果没有找到，返回空数据
     * 
     * ===========================================
     * 【老师讲解】使用场景
     * ===========================================
     * 前端加载好友列表时调用此接口
     * 获取 Miya 的用户信息后添加到好友列表
     * 
     * @return AI 用户信息
     */
    @GetMapping("/info")
    public Result<UserEntity> getAiUserInfo() {
        try {
            // 查询 AI 用户
            com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<UserEntity> queryWrapper = 
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
            queryWrapper.eq(UserEntity::getIsAiUser, 1);
            
            UserEntity aiUser = userMapper.selectOne(queryWrapper);
            
            if (aiUser != null) {
                // 返回时设置密码为空，避免泄露
                aiUser.setPassword(null);
                
                // 如果数据库中头像为空，使用默认的 agent 头像
                // 头像文件位于 uploads/avatars/agent头像.png
                // 通过 WebMvcConfig 配置的静态资源映射，前端可以通过 /uploads/avatars/agent头像.png 访问
                if (aiUser.getAvatar() == null || aiUser.getAvatar().isEmpty()) {
                    aiUser.setAvatar("/uploads/avatars/agent头像.png");
                }
                
                return Result.success(aiUser);
            } else {
                return Result.error(404, "AI 用户不存在，请执行数据库脚本");
            }
        } catch (Exception e) {
            // 如果数据库字段不存在或其他错误，返回友好提示
            System.err.println("获取 AI 用户信息失败: " + e.getMessage());
            return Result.error(500, "获取 AI 用户信息失败: " + e.getMessage());
        }
    }
}
