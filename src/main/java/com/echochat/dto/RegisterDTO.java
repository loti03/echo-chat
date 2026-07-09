package com.echochat.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 用户注册请求DTO
 * 
 * ===========================================
 * 【老师讲解】为什么需要这个 DTO？
 * ===========================================
 * 用户注册时，前端需要发送：账号、密码、昵称、邮箱、手机号。
 * 
 * 如果直接使用 UserEntity 接收：
 * 1. UserEntity 包含数据库内部字段（id, status, createdAt 等），前端不需要传
 * 2. 用户不能自己设置 id（数据库自增）
 * 3. 用户不能自己设置 status（默认离线）
 * 4. 用户不能自己设置 createdAt（数据库自动生成）
 * 
 * 使用 RegisterDTO 的好处：
 * 1. 字段完全按照注册流程设计
 * 2. 添加验证规则，防止无效数据
 * 3. 解耦前端接口和数据库设计
 * 
 * ===========================================
 * 【老师讲解】什么时候使用？
 * ===========================================
 * 当用户调用 POST /user/register 接口时：
 * 1. 前端发送 JSON：
 *    {
 *      "accountId": "13800001111",
 *      "password": "123456",
 *      "confirmPassword": "123456",
 *      "nickname": "林小夏",
 *      "email": "user@example.com",
 *      "phone": "+86 138 0000 1111"
 *    }
 * 2. Spring Boot 将 JSON 转换为 RegisterDTO 对象
 * 3. Controller 接收 RegisterDTO，调用 Service 创建用户
 * 
 * ===========================================
 * 【老师讲解】为什么不能直接用 Entity？
 * ===========================================
 * ❌ 安全风险：用户可能恶意设置 id=9999，覆盖其他用户
 * ❌ 字段冗余：Entity 有很多注册时不需要的字段
 * ❌ 验证不便：Entity 不适合添加验证注解
 * ❌ 业务逻辑耦合：注册逻辑和数据库结构耦合
 * 
 * ===========================================
 * 【老师讲解】在 MVC 中的位置
 * ===========================================
 * 浏览器 → JSON → RegisterDTO → Controller → Service → Mapper → 数据库
 * 
 * DTO 在 Controller 层接收，然后传给 Service 层处理。
 */
public class RegisterDTO {

    /**
     * 账号（手机号或邮箱）
     * 
     * ===========================================
     * 【老师讲解】为什么是账号？
     * ===========================================
     * 账号是用户的唯一登录凭证，支持两种形式：
     * - 手机号：国内用户常用
     * - 邮箱：国际用户常用
     * 
     * ===========================================
     * 【老师讲解】验证规则说明
     * ===========================================
     * @NotBlank：不能为空
     * @Size(min=6, max=64)：长度在 6-64 字符之间
     * @Pattern：支持手机号或邮箱格式
     *   - 手机号：1开头，11位数字（正则：1[3-9]\d{9}）
     *   - 邮箱：包含 @ 和域名（正则：[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}）
     * 
     * 【老师讲解】数据流向
     * ===========================================
     * 前端输入 → RegisterDTO.accountId → Service 校验唯一性 → UserEntity.account_id
     */
    @NotBlank(message = "账号不能为空")
    @Size(min = 6, max = 64, message = "账号长度必须在6-64位之间")
    @Pattern(regexp = "^(1[3-9]\\d{9}|[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,})$", 
             message = "账号格式错误，必须是手机号或邮箱")
    private String accountId;

    /**
     * 密码（明文）
     * 
     * ===========================================
     * 【老师讲解】为什么是明文？
     * ===========================================
     * 用户输入的是明文密码，前端直接发送明文。
     * 后端使用 BCrypt 进行加密存储：
     * user.setPassword(BCrypt.hashpw(password, BCrypt.gensalt()))
     * 
     * ===========================================
     * 【老师讲解】验证规则说明
     * ===========================================
     * @NotBlank：密码不能为空
     * @Size(min=6, max=32)：密码长度在 6-32 字符之间
     *   - 太短容易被暴力破解
     *   - 太长用户难以记忆
     * 
     * 【老师讲解】数据流向
     * ===========================================
     * 前端输入 → RegisterDTO.password → Service BCrypt加密 → UserEntity.password
     */
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 32, message = "密码长度必须在6-32位之间")
    private String password;

    /**
     * 确认密码
     * 
     * ===========================================
     * 【老师讲解】为什么需要确认密码？
     * ===========================================
     * 防止用户输入错误。两次输入一致才能确保密码正确。
     * 在 Service 层验证两次密码是否一致。
     * 
     * 注意：确认密码只需要前端验证，不需要存入数据库！
     * 
     * 【老师讲解】数据流向
     * ===========================================
     * 前端输入 → RegisterDTO.confirmPassword → Service 对比 password 和 confirmPassword
     * （不会存入数据库）
     */
    @NotBlank(message = "请确认密码")
    private String confirmPassword;

    /**
     * 昵称
     * 
     * ===========================================
     * 【老师讲解】为什么需要昵称？
     * ===========================================
     * 昵称是用户的显示名称，用于界面展示。
     * 好友列表、聊天界面都需要显示昵称。
     * 
     * ===========================================
     * 【老师讲解】验证规则说明
     * ===========================================
     * @NotBlank：昵称不能为空
     * @Size(min=2, max=20)：昵称长度在 2-20 字符之间
     *   - 太短：不便于识别
     *   - 太长：影响界面显示
     * 
     * 【老师讲解】数据流向
     * ===========================================
     * 前端输入 → RegisterDTO.nickname → UserEntity.nickname
     */
    @NotBlank(message = "昵称不能为空")
    @Size(min = 2, max = 20, message = "昵称长度必须在2-20位之间")
    private String nickname;

    /**
     * 邮箱（可选）
     * 
     * ===========================================
     * 【老师讲解】为什么需要邮箱？
     * ===========================================
     * 邮箱用于：
     * 1. 找回密码（发送验证码）
     * 2. 接收通知
     * 3. 账号绑定第三方（GitHub、Google）
     * 
     * ===========================================
     * 【老师讲解】验证规则说明
     * ===========================================
     * @Email：必须是有效的邮箱格式
     * 注意：邮箱是可选的，不添加 @NotBlank
     * 
     * 【老师讲解】数据流向
     * ===========================================
     * 前端输入 → RegisterDTO.email → UserEntity.email
     */
    @Email(message = "邮箱格式不正确")
    private String email;

    /**
     * 手机号（可选）
     * 
     * ===========================================
     * 【老师讲解】为什么需要手机号？
     * ===========================================
     * 手机号用于：
     * 1. 快捷登录（短信验证码）
     * 2. 找回密码
     * 3. 接收通知
     * 
     * ===========================================
     * 【老师讲解】验证规则说明
     * ===========================================
     * @Pattern：必须是有效的手机号格式
     * 支持格式：
     * - 13800001111（国内手机号）
     * - +86 138 0000 1111（带国际区号）
     * 
     * 注意：手机号是可选的，不添加 @NotBlank
     * 
     * 【老师讲解】数据流向
     * ===========================================
     * 前端输入 → RegisterDTO.phone → UserEntity.phone
     */
    @Pattern(regexp = "^(\\+86\\s?)?1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    /**
     * 头像URL（可选）
     * 
     * ===========================================
     * 【老师讲解】为什么需要头像？
     * ===========================================
     * 用户注册时可以上传头像，用于个人资料展示。
     * 
     * ===========================================
     * 【老师讲解】数据流向
     * ===========================================
     * 1. 用户选择头像文件
     * 2. 前端调用 /user/avatar/upload/register 上传头像
     * 3. 后端返回头像URL（如 /uploads/avatars/xxx.jpg）
     * 4. 前端将头像URL传递给注册请求
     * 5. RegisterDTO.avatar → UserEntity.avatar → 数据库
     * 
     * 注意：头像URL是后端返回的，不是前端直接传文件路径
     */
    private String avatar;

    // ==================== Getter 和 Setter 方法 ====================

    /**
     * 获取账号
     * 
     * @return 账号（手机号或邮箱）
     */
    public String getAccountId() {
        return accountId;
    }

    /**
     * 设置账号
     * 
     * @param accountId 账号（手机号或邮箱）
     */
    public void setAccountId(String accountId) {
        this.accountId = accountId;
    }

    /**
     * 获取密码
     * 
     * @return 密码（明文）
     */
    public String getPassword() {
        return password;
    }

    /**
     * 设置密码
     * 
     * @param password 密码（明文）
     */
    public void setPassword(String password) {
        this.password = password;
    }

    /**
     * 获取确认密码
     * 
     * @return 确认密码
     */
    public String getConfirmPassword() {
        return confirmPassword;
    }

    /**
     * 设置确认密码
     * 
     * @param confirmPassword 确认密码
     */
    public void setConfirmPassword(String confirmPassword) {
        this.confirmPassword = confirmPassword;
    }

    /**
     * 获取昵称
     * 
     * @return 昵称
     */
    public String getNickname() {
        return nickname;
    }

    /**
     * 设置昵称
     * 
     * @param nickname 昵称
     */
    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    /**
     * 获取邮箱
     * 
     * @return 邮箱
     */
    public String getEmail() {
        return email;
    }

    /**
     * 设置邮箱
     * 
     * @param email 邮箱
     */
    public void setEmail(String email) {
        this.email = email;
    }

    /**
     * 获取手机号
     * 
     * @return 手机号
     */
    public String getPhone() {
        return phone;
    }

    /**
     * 设置手机号
     * 
     * @param phone 手机号
     */
    public void setPhone(String phone) {
        this.phone = phone;
    }

    /**
     * 获取头像URL
     * 
     * @return 头像URL
     */
    public String getAvatar() {
        return avatar;
    }

    /**
     * 设置头像URL
     * 
     * @param avatar 头像URL
     */
    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }
}
