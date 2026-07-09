package com.echochat.config;

import com.echochat.interceptor.JwtInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.File;

/**
 * Web MVC 配置类
 * 
 * ===========================================
 * 【老师讲解】这个类的作用
 * ===========================================
 * Spring Boot 的 Web MVC 配置类，主要负责：
 * 1. 注册拦截器（JWT 拦截器）
 * 2. 配置静态资源路径（上传的图片等）
 * 
 * ===========================================
 * 【老师讲解】与其他类的关系
 * ===========================================
 * 1. 依赖 JwtInterceptor
 *    - 通过构造函数注入 JwtInterceptor
 *    - JwtInterceptor 负责验证请求中的 Token 是否在黑名单中
 * 2. 拦截器链的执行顺序：
 *    - 请求进入 → JwtInterceptor.preHandle() → Controller → Response
 * 3. 静态资源映射：
 *    - /uploads/xxx → 映射到项目根目录下的 uploads 文件夹
 *    - 用于访问用户上传的头像
 * 
 * ===========================================
 * 【老师讲解】位置说明
 * ===========================================
 * 位于 config 包下，实现 WebMvcConfigurer 接口
 * 通过 @Configuration 注解标识
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    /**
     * JWT 拦截器
     * 用于验证请求中的 Token 是否有效
     */
    private final JwtInterceptor jwtInterceptor;

    /**
     * 构造函数注入 JwtInterceptor
     * 
     * ===========================================
     * 【老师讲解】为什么用构造函数注入？
     * ===========================================
     * Spring 推荐使用构造函数注入，原因：
     * 1. 依赖关系明确，代码可读性好
     * 2. 便于单元测试（可以手动传入 mock 对象）
     * 3. 避免循环依赖问题
     */
    public WebMvcConfig(JwtInterceptor jwtInterceptor) {
        this.jwtInterceptor = jwtInterceptor;
    }

    /**
     * 注册拦截器
     * 
     * ===========================================
     * 【老师讲解】拦截器配置说明
     * ===========================================
     * addPathPatterns("/**")：拦截所有请求
     * excludePathPatterns(...)：排除以下路径（不需要拦截）
     * 
     * 排除的路径分为几类：
     * 1. HTML 页面：/login.html, /chat.html, /index.html
     *    - 用户访问页面不需要登录
     * 2. 用户认证接口：/user/login, /user/register
     *    - 用户还没登录，无法携带 Token
     * 3. 检查接口：/user/echo-id/check, /user/account-id/check
     *    - 注册前检查用户名/账号是否已存在
     * 4. WebSocket：/ws/**, /websocket/**
     *    - WebSocket 使用独立的认证方式
     * 5. 静态资源：/css/**, /js/**, /images/**, /lib/**
     *    - CSS、JS、图片等不需要认证
     * 6. 上传文件：/uploads/**
     *    - 用户上传的头像需要公开访问
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/login.html",
                        "/chat.html",
                        "/index.html",
                        "/user/login",
                        "/user/register",
                        "/user/echo-id/check",
                        "/user/account-id/check",
                        "/user/avatar/upload/register",
                        "/ws/**",
                        "/websocket/**",
                        "/css/**",
                        "/js/**",
                        "/images/**",
                        "/lib/**",
                        "/uploads/**",
                        "/ai/**"
                );
    }

    /**
     * 配置静态资源映射
     * 
     * ===========================================
     * 【老师讲解】为什么需要这个配置？
     * ===========================================
     * 用户上传的头像保存在项目根目录的 uploads 文件夹中
     * 但浏览器无法直接访问服务器本地文件系统
     * 
     * 这个配置将：
     * URL: /uploads/xxx.jpg → 映射到 → 文件系统: uploads/xxx.jpg
     * 
     * 这样前端就能通过 http://localhost:8081/uploads/xxx.jpg 访问头像了
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String uploadPath = new File("uploads").getAbsolutePath();
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + uploadPath + "/");
    }

    /**
     * 创建 RestTemplate Bean
     * 
     * ===========================================
     * 【老师讲解】为什么需要这个 Bean？
     * ===========================================
     * - RestTemplate 是 Spring 提供的 HTTP 客户端
     * - 用于调用第三方 AI API
     * - 通过 @Bean 注解注册到 Spring 容器
     * - 可以在其他类中通过 @Autowired 注入使用
     * 
     * ===========================================
     * 【老师讲解】使用场景
     * ===========================================
     * 在 AiChatServiceImpl 中注入 RestTemplate
     * 用于发送 HTTP POST 请求到 AI API 服务器
     * 
     * @return RestTemplate 实例
     */
    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}