package com.echochat.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Spring Security 安全配置类
 * 
 * ===========================================
 * 【老师讲解】这个类的作用
 * ===========================================
 * 配置 Spring Security 的安全策略，主要负责：
 * 1. 配置跨域资源共享（CORS）
 * 2. 关闭 CSRF 防护（前后端分离项目不需要）
 * 3. 配置所有请求都允许访问（因为我们使用 JWT 认证）
 * 4. 提供密码加密器（BCrypt）
 * 
 * ===========================================
 * 【老师讲解】与其他类的关系
 * ===========================================
 * 1. 与 CorsConfig 配合
 *    - CorsConfig 定义了跨域规则
 *    - SecurityConfig 通过 .cors() 启用跨域
 * 2. 被 UserService.register() 使用
 *    - 用户注册时，使用 PasswordEncoder 加密密码
 * 3. 被 UserService.login() 使用
 *    - 用户登录时，使用 PasswordEncoder 验证密码
 * 4. 与 JwtInterceptor 配合
 *    - SecurityConfig 不做权限控制（所有请求都允许）
 *    - JwtInterceptor 负责验证 Token 是否有效
 * 
 * ===========================================
 * 【老师讲解】位置说明
 * ===========================================
 * 位于 config 包下，通过 @Configuration 和 @EnableWebSecurity 注解标识
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * 配置安全过滤链
     * 
     * ===========================================
     * 【老师讲解】配置说明
     * ===========================================
     * .cors(Customizer.withDefaults())：启用跨域配置
     * .csrf(AbstractHttpConfigurer::disable)：关闭 CSRF 防护
     *   - CSRF 是针对浏览器表单提交的攻击
     *   - 前后端分离项目使用 Token 认证，不需要 CSRF
     * .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())：允许所有请求
     *   - 因为我们使用 JWT 拦截器做认证，这里不需要做权限控制
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .cors(Customizer.withDefaults())
            .csrf(AbstractHttpConfigurer::disable)
            .authorizeHttpRequests(auth -> auth
                .anyRequest().permitAll()
            );
        return http.build();
    }

    /**
     * 提供密码加密器
     * 
     * ===========================================
     * 【老师讲解】为什么需要加密？
     * ===========================================
     * 如果密码明文存储在数据库中：
     * - 数据库泄露后，用户密码会被直接暴露
     * - 这是非常不安全的做法
     * 
     * BCrypt 加密的特点：
     * 1. 单向加密：无法从密文还原出明文
     * 2. 每次加密结果不同：相同密码每次加密后都不一样
     *    - 因为加了随机盐值
     * 3. 安全性高：破解难度大
     * 
     * 使用示例：
     * // 加密密码（注册时）
     * String encodedPassword = passwordEncoder.encode("123456");
     * 
     * // 验证密码（登录时）
     * boolean matches = passwordEncoder.matches("123456", encodedPassword);
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}