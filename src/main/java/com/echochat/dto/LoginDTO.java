package com.echochat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 用户登录请求DTO
 * 
 * ===========================================
 * 【老师讲解】为什么需要这个 DTO？
 * ===========================================
 * 用户登录时，前端只需要发送账号和密码两个字段。
 * 
 * 如果直接使用 UserEntity 接收：
 * 1. UserEntity 有很多字段（id, nickname, avatar 等），前端不需要传
 * 2. 前端可能恶意传入额外字段（如 status, createdAt），造成安全风险
 * 3. 无法添加验证注解
 * 
 * 使用 LoginDTO 的好处：
 * 1. 字段完全按照前端需求设计，只包含需要的字段
 * 2. 可以添加验证注解，在 Controller 层进行参数校验
 * 3. 即使前端传入额外字段，也会被忽略
 * 
 * ===========================================
 * 【老师讲解】什么时候使用？
 * ===========================================
 * 当用户调用 POST /user/login 接口时：
 * 1. 前端发送 JSON：{ "accountId": "13800001111", "password": "123456" }
 * 2. Spring Boot 通过 @RequestBody 将 JSON 转换为 LoginDTO 对象
 * 3. Controller 接收 LoginDTO，调用 Service 进行登录验证
 * 
 * ===========================================
 * 【老师讲解】为什么不能直接用 Entity？
 * ===========================================
 * ❌ 安全风险：前端可以传入 id=9999 等恶意数据
 * ❌ 字段冗余：Entity 包含很多前端不需要的字段
 * ❌ 验证不便：Entity 不适合添加验证注解（职责分离）
 * ❌ 耦合度高：前端接口和数据库表结构耦合在一起
 * 
 * ✅ 使用 DTO：
 * - 只定义需要的字段
 * - 添加验证规则
 * - 解耦前端接口和数据库设计
 * 
 * ===========================================
 * 【老师讲解】在 MVC 中的位置
 * ===========================================
 * 浏览器 → JSON → LoginDTO → Controller → Service
 * 
 * DTO 在 Controller 层接收，然后传给 Service 层处理。
 */
public class LoginDTO {

    /**
     * 账号（手机号或邮箱）
     * 
     * ===========================================
     * 【老师讲解】为什么是 String 类型？
     * ===========================================
     * - 手机号可能包含 "+86" 前缀，不能用数字类型
     * - 邮箱包含字母和特殊字符，必须用 String
     * - 使用 String 统一处理手机号和邮箱两种登录方式
     * 
     * ===========================================
     * 【老师讲解】验证注解说明
     * ===========================================
     * @NotBlank：不能为空，且不能是空白字符串
     * @Size(min=6, max=64)：长度在 6-64 字符之间
     *   - 手机号是 11 位，满足条件
     *   - 邮箱通常在 6-64 字符之间
     *   - 太短可能是无效输入，太长可能是恶意攻击
     */
    @NotBlank(message = "账号不能为空")
    @Size(min = 6, max = 64, message = "账号长度必须在6-64位之间")
    private String accountId;

    /**
     * 密码（明文）
     * 
     * ===========================================
     * 【老师讲解】为什么是明文？
     * ===========================================
     * 用户登录时输入的是明文密码，前端直接发送明文。
     * 后端使用 BCrypt 进行加密验证：
     * BCrypt.checkpw(password, user.getPassword())
     * 
     * ===========================================
     * 【老师讲解】验证注解说明
     * ===========================================
     * @NotBlank：密码不能为空
     * @Size(min=6, max=32)：密码长度在 6-32 字符之间
     *   - 太短容易被暴力破解
     *   - 太长用户难以记忆
     */
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 32, message = "密码长度必须在6-32位之间")
    private String password;

    public String getAccountId() {
        return accountId;
    }

    public void setAccountId(String accountId) {
        this.accountId = accountId;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
