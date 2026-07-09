package com.echochat.service;

import org.springframework.web.multipart.MultipartFile;

/**
 * 文件上传服务接口
 * 
 * ===========================================
 * 【老师讲解】这个接口的作用
 * ===========================================
 * 定义文件上传的基本操作，主要用于上传用户头像。
 * 
 * ===========================================
 * 【老师讲解】与其他类的关系
 * ===========================================
 * 1. 实现类：FileUploadServiceImpl
 *    - 负责实际的文件上传逻辑
 *    - 检查文件格式、大小
 *    - 保存文件到服务器
 * 2. 被 UserController.uploadAvatar() 使用
 *    - 用户上传头像时调用此接口
 * 3. 与 MultipartConfig 配合
 *    - MultipartConfig 限制文件大小
 *    - FileUploadService 处理文件保存
 * 
 * ===========================================
 * 【老师讲解】位置说明
 * ===========================================
 * 位于 service 包下，是一个接口
 * 定义了文件上传的基本操作
 */
public interface FileUploadService {

    /**
     * 上传用户头像
     * 
     * ===========================================
     * 【老师讲解】流程说明
     * ===========================================
     * 1. 检查文件是否为空
     * 2. 检查文件格式（支持 jpg、jpeg、png、gif、webp）
     * 3. 检查文件大小（不超过 10MB）
     * 4. 创建上传目录（如果不存在）
     * 5. 生成唯一文件名（UUID）
     * 6. 保存文件到服务器
     * 7. 返回文件访问路径
     * 
     * @param file 上传的文件
     * @param userId 用户ID（用于日志记录）
     * @return 文件访问路径（如 /uploads/avatars/xxx.jpg）
     */
    String uploadAvatar(MultipartFile file, Long userId);
}