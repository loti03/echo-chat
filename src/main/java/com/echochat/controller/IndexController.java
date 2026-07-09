package com.echochat.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 首页重定向控制器
 * 
 * ===========================================
 * 【老师讲解】为什么需要这个控制器？
 * ===========================================
 * Spring Boot 默认会将 static/index.html 作为欢迎页面，
 * 用户访问 http://localhost:8081 时会直接进入聊天页面。
 * 
 * 但用户希望先看到登录页面，所以需要将根路径重定向到 login.html。
 */
@Controller
public class IndexController {

    /**
     * 处理根路径请求，重定向到登录页面
     * 
     * @return 重定向到 login.html
     */
    @GetMapping("/")
    public String redirectToLogin() {
        return "redirect:/login.html";
    }
}