package com.echochat.service.impl;

import com.echochat.service.TokenBlacklistService;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Token 黑名单服务实现类
 * 
 * ===========================================
 * 【老师讲解】这个类的作用
 * ===========================================
 * 使用内存存储（ConcurrentHashMap）管理 Token 黑名单。
 * 用户退出登录时，将 Token 加入黑名单；
 * 请求到达时，检查 Token 是否在黑名单中。
 * 
 * ===========================================
 * 【老师讲解】为什么用 ConcurrentHashMap？
 * ===========================================
 * ConcurrentHashMap 是线程安全的 HashMap：
 * - 支持并发读写
 * - 不会产生 ConcurrentModificationException
 * - 适合多线程环境（Web 服务器是多线程的）
 * 
 * ===========================================
 * 【老师讲解】与其他类的关系
 * ===========================================
 * 1. 实现 TokenBlacklistService 接口
 *    - 提供黑名单的基本操作
 * 2. 被 JwtInterceptor 依赖
 *    - JwtInterceptor 通过构造函数注入此服务
 * 3. 被 UserController.logout() 调用
 *    - 用户退出登录时调用 addToBlacklist()
 * 
 * ===========================================
 * 【老师讲解】位置说明
 * ===========================================
 * 位于 service/impl 包下，是 TokenBlacklistService 的实现类
 * 通过 @Service 注解标识为 Spring Bean
 */
@Service
public class TokenBlacklistServiceImpl implements TokenBlacklistService {

    /**
     * Token 黑名单
     * Key: Token 字符串
     * Value: 加入黑名单的时间戳（毫秒）
     * 
     * 使用 ConcurrentHashMap 保证线程安全
     */
    private final Map<String, Long> blacklist = new ConcurrentHashMap<>();

    /**
     * 将 Token 加入黑名单
     * 
     * ===========================================
     * 【老师讲解】使用场景
     * ===========================================
     * 用户退出登录时调用：
     * UserController.logout() → tokenBlacklistService.addToBlacklist(token)
     * 
     * @param token 要加入黑名单的 Token
     */
    @Override
    public void addToBlacklist(String token) {
        blacklist.put(token, System.currentTimeMillis());
    }

    /**
     * 检查 Token 是否在黑名单中
     * 
     * ===========================================
     * 【老师讲解】使用场景
     * ===========================================
     * JwtInterceptor.preHandle() 中调用：
     * 如果返回 true，说明 Token 已失效，拒绝请求
     * 
     * @param token 要检查的 Token
     * @return true 如果在黑名单中，false 否则
     */
    @Override
    public boolean isBlacklisted(String token) {
        return blacklist.containsKey(token);
    }

    /**
     * 从黑名单中移除 Token
     * 
     * ===========================================
     * 【老师讲解】使用场景
     * ===========================================
     * 目前没有直接使用，但预留此方法：
     * - Token 过期后可以移除，节省内存
     * - 可以实现"撤销退出登录"功能
     * 
     * @param token 要移除的 Token
     */
    @Override
    public void removeFromBlacklist(String token) {
        blacklist.remove(token);
    }
}