package com.echochat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.echochat.config.AiConfig;
import com.echochat.entity.UserEntity;
import com.echochat.mapper.UserMapper;
import com.echochat.service.AiChatService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

/**
 * AI 聊天服务实现类
 * 
 * ===========================================
 * 【老师讲解】核心功能
 * ===========================================
 * - 调用第三方 AI API 获取回复
 * - 处理 API 调用的各种异常情况
 * - 管理 AI 用户信息
 * - 保持聊天记录完整
 * 
 * ===========================================
 * 【老师讲解】与其他类的关系
 * ===========================================
 * - 依赖 AiConfig：获取 API 配置
 * - 依赖 UserMapper：查询 AI 用户信息
 * - 被 MessageServiceImpl 调用：处理 AI 消息
 */
@Service
public class AiChatServiceImpl implements AiChatService {

    /**
     * AI 配置类
     * 从 application.yml 读取 API 密钥、URL 和系统提示词
     */
    @Autowired
    private AiConfig aiConfig;

    /**
     * 用户数据访问层
     * 用于查询 AI 用户信息
     */
    @Autowired
    private UserMapper userMapper;

    /**
     * JSON 序列化工具
     * 用于构建请求参数和解析响应
     */
    @Autowired
    private ObjectMapper objectMapper;

    /**
     * REST 客户端
     * Spring Boot 推荐的 HTTP 客户端，用于调用第三方 API
     * 
     * ===========================================
     * 【老师讲解】为什么用 RestTemplate？
     * ===========================================
     * - Spring Boot 内置支持，无需额外依赖
     * - 支持同步 HTTP 请求
     * - 自动处理 JSON 序列化/反序列化
     * - 支持请求头、请求体、响应处理
     * - 适用于简单的 API 调用场景
     */
    @Autowired
    private RestTemplate restTemplate;

    /**
     * AI 用户 ID（缓存）
     * 避免每次查询数据库
     */
    private Long aiUserIdCache = null;

    /**
     * 默认错误回复
     * 当 AI API 调用失败时返回
     */
    private static final String DEFAULT_ERROR_REPLY = "Miya 暂时无法回复，请稍后再试";

    /**
     * 无配置时的默认回复
     * 当未配置 AI API 时返回
     */
    private static final String NO_CONFIG_REPLY = "Miya 正在初始化中，请稍后再试";

    @Override
    public String getReply(String message) {
        // ===========================================
        // 【老师讲解】步骤1：检查配置
        // ===========================================
        // 如果 API 密钥或 URL 为空，返回默认提示
        // 避免空指针异常和无效请求
        if (aiConfig.getApiKey() == null || aiConfig.getApiKey().isEmpty() ||
                aiConfig.getApiUrl() == null || aiConfig.getApiUrl().isEmpty()) {
            System.err.println("AI API 配置未完成");
            return NO_CONFIG_REPLY;
        }

        try {
            // ===========================================
            // 【老师讲解】步骤2：构建请求头
            // ===========================================
            // 设置 Content-Type 为 JSON
            // 设置 Authorization 为 API 密钥（百度千帆 API 使用 Bearer Token）
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + aiConfig.getApiKey());

            // ===========================================
            // 【老师讲解】步骤3：构建请求体
            // ===========================================
            // 智谱 AI API 使用 OpenAI 兼容格式
            // 请求格式：
            // {
            //   "model": "模型名称",
            //   "messages": [
            //     {"role": "system", "content": "系统提示词"},
            //     {"role": "user", "content": "用户消息"}
            //   ],
            //   "max_tokens": 最大响应长度
            // }
            // 智谱模型：glm-4（最新模型）、glm-3-turbo（高性能模型）
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", "glm-4");
            requestBody.put("max_tokens", 2048);
            
            // 构建消息数组
            java.util.List<Map<String, String>> messages = new java.util.ArrayList<>();
            
            // 系统消息（设定 AI 人格）
            Map<String, String> systemMessage = new HashMap<>();
            systemMessage.put("role", "system");
            systemMessage.put("content", aiConfig.getSystemPrompt());
            messages.add(systemMessage);
            
            // 用户消息
            Map<String, String> userMessage = new HashMap<>();
            userMessage.put("role", "user");
            userMessage.put("content", message);
            messages.add(userMessage);
            
            requestBody.put("messages", messages);

            // ===========================================
            // 【老师讲解】步骤4：发送 HTTP POST 请求
            // ===========================================
            // 使用 RestTemplate.postForEntity() 发送请求
            // 返回 ResponseEntity<String>，包含响应状态码和响应体
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(
                    aiConfig.getApiUrl(),
                    request,
                    String.class
            );

            // ===========================================
            // 【老师讲解】步骤5：处理响应
            // ===========================================
            // 检查响应状态码是否为 200
            // 如果不是，返回默认错误提示
            if (response.getStatusCode() != HttpStatus.OK) {
                System.err.println("AI API 返回错误状态码: " + response.getStatusCode());
                return DEFAULT_ERROR_REPLY;
            }

            // ===========================================
            // 【老师讲解】步骤6：解析响应体
            // ===========================================
            // 百度千帆 API 响应格式（OpenAI 兼容）：
            // {
            //   "choices": [
            //     {"message": {"content": "回复内容"}}
            //   ]
            // }
            // 使用 ObjectMapper 解析 JSON
            // 提取 choices[0].message.content 字段
            String responseBody = response.getBody();
            if (responseBody == null || responseBody.isEmpty()) {
                System.err.println("AI API 返回空响应");
                return DEFAULT_ERROR_REPLY;
            }

            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode choices = root.get("choices");
            if (choices != null && choices.isArray() && choices.size() > 0) {
                JsonNode firstChoice = choices.get(0);
                JsonNode responseMessage = firstChoice.get("message");
                if (responseMessage != null && responseMessage.has("content")) {
                    String reply = responseMessage.get("content").asText();
                    System.out.println("AI 回复成功: " + reply);
                    return reply;
                }
            }
            
            System.err.println("AI API 返回格式错误，缺少 choices[0].message.content 字段");
            System.err.println("响应内容: " + responseBody);
            return DEFAULT_ERROR_REPLY;

        } catch (RestClientException e) {
            // ===========================================
            // 【老师讲解】异常处理1：网络异常
            // ===========================================
            // 包括：网络超时、连接拒绝、DNS 解析失败等
            System.err.println("AI API 网络请求失败: " + e.getMessage());
            return DEFAULT_ERROR_REPLY;

        } catch (Exception e) {
            // ===========================================
            // 【老师讲解】异常处理2：其他异常
            // ===========================================
            // 包括：JSON 解析失败、API 额度不足等
            System.err.println("AI API 处理异常: " + e.getMessage());
            e.printStackTrace();
            return DEFAULT_ERROR_REPLY;
        }
    }

    @Override
    public Long getAiUserId() {
        // ===========================================
        // 【老师讲解】缓存机制
        // ===========================================
        // 第一次查询后缓存结果，避免每次都查询数据库
        // 提高性能，减少数据库压力
        if (aiUserIdCache == null) {
            LambdaQueryWrapper<UserEntity> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(UserEntity::getIsAiUser, 1);
            UserEntity aiUser = userMapper.selectOne(queryWrapper);
            
            if (aiUser != null) {
                aiUserIdCache = aiUser.getId();
                System.out.println("AI 用户 ID: " + aiUserIdCache);
            }
        }
        return aiUserIdCache;
    }

    @Override
    public boolean isAiUser(Long userId) {
        // ===========================================
        // 【老师讲解】判断逻辑
        // ===========================================
        // 比较传入的用户 ID 和 AI 用户 ID
        // 如果相等，说明是 AI 用户
        Long aiUserId = getAiUserId();
        return aiUserId != null && aiUserId.equals(userId);
    }
}
