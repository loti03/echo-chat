package com.echochat.service;

/**
 * Token 黑名单服务接口
 * 
 * ===========================================
 * 【老师讲解】这个接口的作用
 * ===========================================
 * 管理已退出登录的 Token，实现"立即退出登录"的效果。
 * 
 * ===========================================
 * 【老师讲解】为什么需要 Token 黑名单？
 * ===========================================
 * JWT Token 有过期时间，但用户退出登录时：
 * - Token 可能还没过期
 * - 如果不处理，用户仍然可以用这个 Token 访问系统
 * 
 * 解决方案：
 * 将退出登录的 Token 加入黑名单，拦截器检查时拒绝使用。
 * 
 * ===========================================
 * 【老师讲解】与其他类的关系
 * ===========================================
 * 1. 实现类：TokenBlacklistServiceImpl
 *    - 使用 ConcurrentHashMap 存储黑名单
 * 2. 被 JwtInterceptor 使用
 *    - JwtInterceptor 检查 Token 是否在黑名单中
 * 3. 被 UserController.logout() 使用
 *    - 用户退出登录时，将 Token 加入黑名单
 * 
 * ===========================================
 * 【老师讲解】位置说明
 * ===========================================
 * 位于 service 包下，是一个接口
 * 定义了黑名单的基本操作
 */
public interface TokenBlacklistService {

    /**
     * 将 Token 加入黑名单
     * 
     * @param token 要加入黑名单的 Token
     */
    void addToBlacklist(String token);

    /**
     * 检查 Token 是否在黑名单中
     * 
     * @param token 要检查的 Token
     * @return true 如果在黑名单中，false 否则
     */
    boolean isBlacklisted(String token);

    /**
     * 从黑名单中移除 Token
     * 
     * @param token 要移除的 Token
     */
    void removeFromBlacklist(String token);
}