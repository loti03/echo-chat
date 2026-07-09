package com.echochat.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT 工具类
 * 
 * ===========================================
 * 【老师讲解】为什么需要这个工具类？
 * ===========================================
 * JWT（JSON Web Token）是无状态认证的核心。
 * 这个工具类封装了 JWT 的三大核心功能：
 * 1. 生成 Token（登录成功后颁发）
 * 2. 解析 Token（验证请求时解析用户信息）
 * 3. 验证 Token（确保 Token 未被篡改、未过期）
 * 
 * ===========================================
 * 【老师讲解】JWT 的组成结构
 * ===========================================
 * JWT = Header.Payload.Signature
 * 
 * 1. Header（头部）：声明算法和类型
 *    {"alg": "HS256", "typ": "JWT"}
 * 
 * 2. Payload（载荷）：存储用户信息（Claims）
 *    {"userId": 1, "nickname": "loti", "exp": 1700000000}
 * 
 * 3. Signature（签名）：防止篡改
 *    HMACSHA256(Base64(Header).Base64(Payload), 密钥)
 * 
 * ===========================================
 * 【老师讲解】为什么使用 HS256 算法？
 * ===========================================
 * HS256（HMAC-SHA256）是对称加密算法：
 * - 优点：简单、快速、实现方便
 * - 缺点：密钥必须保密，不能泄露
 * - 适用场景：单体应用、内部系统
 * 
 * 如果需要更高安全性（如分布式系统），可以使用 RS256（非对称加密）。
 * 
 * ===========================================
 * 【老师讲解】密钥的重要性
 * ===========================================
 * 密钥是 JWT 安全的核心：
 * - 只有服务端知道密钥
 * - 密钥泄露 = Token 可以被伪造
 * - 生产环境必须使用复杂的随机密钥
 * - 建议使用环境变量或配置中心管理密钥
 */
public class JwtUtil {

    /**
     * JWT 密钥
     * 
     * ===========================================
     * 【老师讲解】为什么用这个密钥？
     * ===========================================
     * - 开发环境使用固定密钥（方便测试）
     * - 生产环境必须更换为随机生成的密钥
     * - 密钥长度建议 >= 256 位（32 个字符以上）
     * - 这里使用 32 字符的密钥，刚好满足 HS256 的要求
     */
    private static final String SECRET_KEY = "echochat_secret_key_2026_jwt_hs256";

    /**
     * Token 过期时间（毫秒）
     * 
     * ===========================================
     * 【老师讲解】为什么设置为 24 小时？
     * ===========================================
     * - 太短：用户需要频繁登录（体验差）
     * - 太长：Token 泄露后风险大（安全差）
     * - 24 小时是常见的平衡点
     * - 可以根据业务需求调整（如 1 小时、7 天）
     */
    private static final long EXPIRATION_TIME = 24 * 60 * 60 * 1000; // 24小时

    /**
     * 获取 JWT 签名密钥
     * 
     * ===========================================
     * 【老师讲解】为什么需要这个方法？
     * ===========================================
     * jjwt 库需要 SecretKey 对象作为签名密钥。
     * 这个方法将字符串密钥转换为 SecretKey 对象。
     * 
     * Keys.hmacShaKeyFor() 做了什么？
     * 1. 将字符串编码为字节数组（UTF-8）
     * 2. 根据密钥长度自动选择合适的 HMAC 算法
     * 3. 返回 SecretKey 对象供 jjwt 使用
     * 
     * @return SecretKey JWT 签名密钥
     */
    private static SecretKey getSigningKey() {
        byte[] keyBytes = SECRET_KEY.getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * 生成 JWT Token
     * 
     * ===========================================
     * 【老师讲解】完整的 Token 生成流程
     * ===========================================
     * 1. 创建 JWT Builder
     * 2. 设置 Payload（用户信息）
     * 3. 设置过期时间
     * 4. 使用密钥签名
     * 5. 转换为字符串格式
     * 
     * 数据流向：
     * userId, nickname → Jwts.builder() → setClaims() → setExpiration() 
     * → signWith() → compact() → Token 字符串
     * 
     * ===========================================
     * 【老师讲解】Payload 中存储什么？
     * ===========================================
     * - userId：用户唯一标识（必须）
     * - nickname：用户昵称（可选，方便显示）
     * - 不要存储敏感信息（如密码）！
     * 
     * ===========================================
     * 【老师讲解】为什么设置过期时间？
     * ===========================================
     * - JWT 是无状态的，一旦签发无法主动撤销
     * - 设置过期时间是唯一的安全保障
     * - 过期后用户必须重新登录获取新 Token
     * 
     * @param userId 用户 ID
     * @param nickname 用户昵称
     * @return String JWT Token
     */
    public static String generateToken(Long userId, String nickname) {
        // 计算过期时间：当前时间 + 24小时
        Date expirationDate = new Date(System.currentTimeMillis() + EXPIRATION_TIME);

        // 生成 Token
        return Jwts.builder()
                // 设置用户 ID（作为 Subject）
                .subject(String.valueOf(userId))
                // 设置用户昵称（作为自定义 Claim）
                .claim("nickname", nickname)
                // 设置过期时间
                .expiration(expirationDate)
                // 设置签发时间
                .issuedAt(new Date())
                // 使用 HS256 算法签名
                .signWith(getSigningKey())
                // 转换为字符串
                .compact();
    }

    /**
     * 解析 JWT Token，获取所有 Claims
     * 
     * ===========================================
     * 【老师讲解】解析流程
     * ===========================================
     * 1. 解析 Token 字符串
     * 2. 验证签名（自动完成）
     * 3. 验证过期时间（自动完成）
     * 4. 返回 Claims 对象
     * 
     * 如果验证失败会抛出异常：
     * - ExpiredJwtException：Token 已过期
     * - JwtException：签名验证失败（Token 被篡改）
     * - IllegalArgumentException：Token 格式错误
     * 
     * 数据流向：
     * Token 字符串 → Jwts.parser() → verifyWith() → build() 
     * → parseSignedClaims() → getPayload() → Claims
     * 
     * @param token JWT Token
     * @return Claims 包含用户信息的 Claims 对象
     */
    public static Claims parseToken(String token) {
        return Jwts.parser()
                // 设置签名密钥（用于验证）
                .verifyWith(getSigningKey())
                // 构建解析器
                .build()
                // 解析 Token（会自动验证签名和过期时间）
                .parseSignedClaims(token)
                // 获取 Payload 部分
                .getPayload();
    }

    /**
     * 从 Token 中获取用户 ID
     * 
     * ===========================================
     * 【老师讲解】为什么封装这个方法？
     * ===========================================
     * - 调用方只关心用户 ID，不需要关心解析细节
     * - 封装后代码更简洁
     * - 统一处理类型转换
     * 
     * @param token JWT Token
     * @return Long 用户 ID
     */
    public static Long getUserIdFromToken(String token) {
        Claims claims = parseToken(token);
        // subject 存储的是用户 ID（字符串格式），需要转换为 Long
        return Long.parseLong(claims.getSubject());
    }

    /**
     * 从 Token 中获取用户昵称
     * 
     * @param token JWT Token
     * @return String 用户昵称
     */
    public static String getNicknameFromToken(String token) {
        Claims claims = parseToken(token);
        // 从自定义 Claim 中获取昵称
        return claims.get("nickname", String.class);
    }

    /**
     * 验证 Token 是否有效
     * 
     * ===========================================
     * 【老师讲解】验证内容
     * ===========================================
     * 1. 签名验证：确保 Token 未被篡改
     * 2. 过期验证：确保 Token 未过期
     * 
     * 如果验证失败返回 false，不抛出异常。
     * 适用于需要静默处理无效 Token 的场景。
     * 
     * @param token JWT Token
     * @return boolean true=有效, false=无效
     */
    public static boolean validateToken(String token) {
        try {
            parseToken(token);
            return true;
        } catch (Exception e) {
            // Token 无效（过期、签名错误、格式错误）
            return false;
        }
    }
}
