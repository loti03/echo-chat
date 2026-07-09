package com.echochat.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * AI 聊天助手配置类
 * 
 * ===========================================
 * 【老师讲解】为什么需要这个配置类？
 * ===========================================
 * - 将 AI API 相关配置集中管理
 * - 从 application.yml 读取配置，避免硬编码
 * - 便于开发和生产环境使用不同的配置
 * 
 * ===========================================
 * 【老师讲解】和其他类的关系
 * ===========================================
 * - 被 AiChatServiceImpl 注入使用
 * - 使用 @ConfigurationProperties 自动绑定配置文件
 * - 属于 Spring Boot 的配置类，在应用启动时加载
 * 
 * ===========================================
 * 【老师讲解】配置来源
 * ===========================================
 * 配置来自 application.yml 文件中的 ai 节点：
 * 
 * ai:
 *   api-key: your-api-key
 *   api-url: https://api.example.com/chat
 *   system-prompt: 你是Echo Chat中的AI助手Miya...
 */
@Configuration
@ConfigurationProperties(prefix = "ai")
public class AiConfig {

    /**
     * AI API 密钥
     * 
     * ===========================================
     * 【老师讲解】为什么不写死在代码中？
     * ===========================================
     * - 安全性：API密钥属于敏感信息，不能提交到代码仓库
     * - 灵活性：不同环境可以使用不同的密钥
     * - 合规性：避免密钥泄露导致安全问题
     */
    private String apiKey;

    /**
     * AI API 地址
     * 
     * ===========================================
     * 【老师讲解】为什么配置化？
     * ===========================================
     * - 支持切换不同的AI服务商
     * - 开发环境可以使用本地测试API
     * - 便于测试不同AI模型的效果
     */
    private String apiUrl;

    /**
     * AI 系统提示词（人格设定）
     * 
     * ===========================================
     * 【老师讲解】什么是系统提示词？
     * ===========================================
     * - 系统提示词是给AI模型的初始指令
     * - 定义AI的角色、性格和行为规范
     * - 让AI回复符合预期的风格
     * 
     * ===========================================
     * 【老师讲解】Miya 的人格设定
     * ===========================================
     * - 名字：Miya
     * - 性格：温柔、耐心、像朋友一样聊天
     * - 任务：陪伴用户聊天，回答问题
     */
    private String systemPrompt = "你是Echo Chat中的AI助手Miya。\n" +
            "你的任务是陪伴用户聊天，回答问题。\n" +
            "回答自然，不要过于机械。\n" +
            "保持温柔、耐心的语气。\n" +
            "如果用户心情不好，可以适当安慰。";

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getApiUrl() {
        return apiUrl;
    }

    public void setApiUrl(String apiUrl) {
        this.apiUrl = apiUrl;
    }

    public String getSystemPrompt() {
        return systemPrompt;
    }

    public void setSystemPrompt(String systemPrompt) {
        this.systemPrompt = systemPrompt;
    }
}
