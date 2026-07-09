package com.echochat;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * EchoChat 聊天系统启动类
 * 
 * ===========================================
 * 【老师讲解】为什么需要启动类？
 * ===========================================
 * Spring Boot 启动类是整个应用的入口点。
 * 
 * 作用：
 * 1. 启动 Spring Boot 应用
 * 2. 扫描并加载所有 Spring 组件
 * 3. 初始化 Spring 容器
 * 4. 启动内嵌的 Tomcat 服务器  
 * 
 * ===========================================
 * 【老师讲解】@SpringBootApplication 注解
 * ===========================================
 * @SpringBootApplication 是一个组合注解，包含：
 * 
 * 1. @SpringBootConfiguration：等同于 @Configuration，表示这是一个配置类
 * 2. @EnableAutoConfiguration：自动配置 Spring Boot 的各种组件
 *    - 自动配置数据源
 *    - 自动配置 MyBatis
 *    - 自动配置 Web 服务器（Tomcat）
 *    - 自动配置 JSON 序列化（Jackson）
 * 3. @ComponentScan：扫描当前包及其子包下的所有组件
 *    - @Controller
 *    - @Service
 *    - @Mapper（需要配合 @MapperScan）
 * 
 * ===========================================
 * 【老师讲解】@MapperScan 注解
 * ===========================================
 * @MapperScan 告诉 MyBatis 在哪里扫描 Mapper 接口。
 * 
 * 参数："com.echochat.mapper" 表示扫描这个包下的所有接口。
 * 
 * 如果没有 @MapperScan：
 * - MyBatis 无法找到 Mapper 接口
 * - 无法创建 Mapper 的代理对象
 * - 依赖注入失败：No qualifying bean of type 'UserMapper' available
 * 
 * ===========================================
 * 【老师讲解】main 方法
 * ===========================================
 * main 方法是 Java 程序的入口点。
 * 
 * SpringApplication.run(EchoChatApplication.class, args)：
 * 1. 创建 Spring 应用上下文
 * 2. 加载所有配置和组件
 * 3. 启动内嵌的 Tomcat 服务器
 * 4. 监听 8080 端口
 * 
 * ===========================================
 * 【老师讲解】为什么放在 com.echochat 包下？
 * ===========================================
 * @ComponentScan 默认扫描当前包及其子包。
 * 
 * 如果启动类放在其他包下：
 * - Controller、Service、Entity 等组件可能无法被扫描到
 * - 需要手动配置 @ComponentScan 的 basePackages
 * 
 * 最佳实践：启动类放在项目的根包下。
 */
@SpringBootApplication
@MapperScan("com.echochat.mapper")
public class EchoChatApplication {

    /**
     * 应用程序入口
     * 
     * @param args 命令行参数
     */
    public static void main(String[] args) {
        SpringApplication.run(EchoChatApplication.class, args);
    }
}