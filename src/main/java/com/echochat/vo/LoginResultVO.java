package com.echochat.vo;

/**
 * 登录结果视图对象
 * 
 * ===========================================
 * 【老师讲解】为什么需要这个 VO？
 * ===========================================
 * 登录成功后，前端需要：
 * 1. 用户信息（昵称、头像、在线状态等）
 * 2. JWT Token（后续请求需要携带）
 * 
 * 如果只返回 UserVO：
 * - 前端无法获取 Token
 * - 无法进行后续的认证请求
 * 
 * 如果只返回 Token：
 * - 前端无法获取用户信息
 * - 需要额外请求获取用户信息（两次请求，效率低）
 * 
 * 使用 LoginResultVO：
 * - 一次请求返回所有需要的数据
 * - 用户信息和 Token 一起返回
 * - 前端直接使用，无需额外请求
 * 
 * ===========================================
 * 【老师讲解】数据流向
 * ===========================================
 * 登录成功 → LoginResultVO → Result → JSON → 前端
 * 
 * 前端收到：
 * {
 *   "code": 200,
 *   "message": "success",
 *   "data": {
 *     "user": { "id": 1, "nickname": "loti", ... },
 *     "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
 *   }
 * }
 */
public class LoginResultVO {

    /**
     * 用户信息
     * 
     * ===========================================
     * 【老师讲解】为什么包含 UserVO？
     * ===========================================
     * - UserVO 已经包含了前端需要的所有用户信息
     * - 不需要重复定义字段
     * - 保持代码复用性
     * - UserVO 不包含敏感信息（密码已隐藏）
     */
    private UserVO user;

    /**
     * JWT Token
     * 
     * ===========================================
     * 【老师讲解】为什么返回 Token？
     * ===========================================
     * - Token 是后续请求的身份证明
     * - 前端需要将 Token 保存到 localStorage/sessionStorage
     * - 后续请求需要在请求头中携带：Authorization: Bearer xxx
     * - Token 包含用户 ID，服务器可以从中解析出当前用户
     */
    private String token;

    /**
     * 默认构造函数（Jackson 需要）
     */
    public LoginResultVO() {
    }

    /**
     * 带参数的构造函数
     * 
     * @param user 用户信息
     * @param token JWT Token
     */
    public LoginResultVO(UserVO user, String token) {
        this.user = user;
        this.token = token;
    }

    public UserVO getUser() {
        return user;
    }

    public void setUser(UserVO user) {
        this.user = user;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }
}
