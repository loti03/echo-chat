package com.echochat.config;

import jakarta.servlet.MultipartConfigElement;
import org.springframework.boot.web.servlet.MultipartConfigFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.unit.DataSize;

/**
 * 文件上传配置类
 * 
 * ===========================================
 * 【老师讲解】这个类的作用
 * ===========================================
 * 当用户上传头像等文件时，Spring Boot 需要知道：
 * - 单个文件最大能多大？
 * - 一次请求最多能传多少文件？
 * 
 * 这个类就是用来配置这些参数的。
 * 
 * ===========================================
 * 【老师讲解】与其他类的关系
 * ===========================================
 * 1. 被 UserController.uploadAvatar() 方法使用
 *    - 当用户上传头像时，请求会经过这个配置的限制
 * 2. 与 FileUploadServiceImpl 配合
 *    - FileUploadServiceImpl 负责实际保存文件
 *    - 这个配置负责限制文件大小
 * 
 * ===========================================
 * 【老师讲解】位置说明
 * ===========================================
 * 位于 config 包下，是 Spring Boot 的配置类
 * 通过 @Configuration 注解标识
 */
@Configuration
public class MultipartConfig {

    /**
     * 创建文件上传配置 Bean
     * 
     * ===========================================
     * 【老师讲解】配置说明
     * ===========================================
     * setMaxFileSize：单个文件最大大小，这里设置为 10MB
     * setMaxRequestSize：一次请求最大大小，这里设置为 10MB
     * 
     * 如果用户上传的文件超过这个限制，会抛出异常：
     * "The maximum file size 10MB has been exceeded"
     */
    @Bean
    public MultipartConfigElement multipartConfigElement() {
        MultipartConfigFactory factory = new MultipartConfigFactory();
        factory.setMaxFileSize(DataSize.ofMegabytes(10));
        factory.setMaxRequestSize(DataSize.ofMegabytes(10));
        return factory.createMultipartConfig();
    }
}