package com.echochat.interceptor;

import com.echochat.service.TokenBlacklistService;
import com.echochat.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * JWT 拦截器
 * 
 * ===========================================
 * 【老师讲解】这个类的作用
 * ===========================================
 * 在请求到达 Controller 之前，检查请求中的 Token 是否在黑名单中。
 * 如果 Token 在黑名单中（用户已退出登录），则拒绝请求，返回 401 错误。
 * 
 * ===========================================
 * 【老师讲解】与其他类的关系
 * ===========================================
 * 1. 依赖 TokenBlacklistService
 *    - TokenBlacklistService 管理 Token 黑名单
 *    - 用户退出登录时，Token 会被加入黑名单
 * 2. 被 WebMvcConfig 注册
 *    - WebMvcConfig 将此拦截器注册到 Spring MVC 的拦截器链中
 * 3. 拦截流程：
 *    - 请求进入 → preHandle() → 检查 Token → 继续请求 / 返回错误
 * 
 * ===========================================
 * 【老师讲解】位置说明
 * ===========================================
 * 位于 interceptor 包下，实现 HandlerInterceptor 接口
 * 通过 @Component 注解标识为 Spring Bean
 */
@Component
public class JwtInterceptor implements HandlerInterceptor {

    /**
     * Token 黑名单服务
     * 用于检查 Token 是否在黑名单中
     */
    private final TokenBlacklistService tokenBlacklistService;

    /**
     * 构造函数注入依赖
     */
    public JwtInterceptor(TokenBlacklistService tokenBlacklistService) {
        this.tokenBlacklistService = tokenBlacklistService;
    }

    /**
     * 请求处理前的拦截方法
     * 
     * ===========================================
     * 【老师讲解】执行流程
     * ===========================================
     * 1. 从请求头中获取 Authorization
     * 2. 检查是否以 "Bearer " 开头
     * 3. 提取 Token（去掉 "Bearer " 前缀）
     * 4. 检查 Token 是否在黑名单中
     * 5. 如果在黑名单中，返回 401 错误
     * 6. 如果不在黑名单中，继续处理请求
     * 
     * ===========================================
     * 【老师讲解】Token 黑名单的作用
     * ===========================================
     * 用户退出登录时，Token 会被加入黑名单。
     * 即使 Token 还没过期，也无法再使用。
     * 这样可以实现"立即退出登录"的效果。
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String token = request.getHeader("Authorization");
        
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
            
            if (tokenBlacklistService.isBlacklisted(token)) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"code\":401,\"message\":\"Token已失效，请重新登录\"}");
                return false;
            }
        }
        
        return true;
    }
}