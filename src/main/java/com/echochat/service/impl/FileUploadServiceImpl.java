package com.echochat.service.impl;

import com.echochat.service.FileUploadService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Service
public class FileUploadServiceImpl implements FileUploadService {

    private static final Logger logger = LoggerFactory.getLogger(FileUploadServiceImpl.class);

    private static final String UPLOAD_DIR = "uploads/avatars";
    private static final String[] ALLOWED_EXTENSIONS = {".jpg", ".jpeg", ".png", ".gif", ".webp"};
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;

    @Override
    public String uploadAvatar(MultipartFile file, Long userId) {
        logger.info("开始上传头像，用户ID: {}", userId);
        
        if (file == null) {
            logger.error("文件对象为null");
            throw new RuntimeException("文件对象为null");
        }
        
        if (file.isEmpty()) {
            logger.error("文件内容为空");
            throw new RuntimeException("文件内容为空");
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.isEmpty()) {
            logger.error("文件名为空");
            throw new RuntimeException("文件名为空");
        }

        logger.info("文件名: {}, 大小: {} bytes", originalFilename, file.getSize());

        String extension = getFileExtension(originalFilename).toLowerCase();
        logger.info("文件扩展名: {}", extension);
        
        if (!isAllowedExtension(extension)) {
            logger.error("不支持的图片格式: {}", extension);
            throw new RuntimeException("不支持的图片格式，仅支持 jpg、jpeg、png、gif、webp");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            logger.error("文件大小超过限制: {} bytes", file.getSize());
            throw new RuntimeException("图片大小不能超过 10MB");
        }

        try {
            Path uploadPath = Paths.get(UPLOAD_DIR);
            logger.info("上传目录: {}, 存在: {}", uploadPath.toAbsolutePath(), Files.exists(uploadPath));
            
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
                logger.info("创建目录成功: {}", uploadPath.toAbsolutePath());
            }

            if (!Files.isWritable(uploadPath)) {
                logger.error("上传目录没有写入权限: {}", uploadPath.toAbsolutePath());
                throw new RuntimeException("上传目录没有写入权限");
            }

            String newFilename = UUID.randomUUID().toString() + extension;
            Path destPath = uploadPath.resolve(newFilename);
            logger.info("目标文件: {}", destPath.toAbsolutePath());

            try (InputStream inputStream = file.getInputStream();
                 FileOutputStream fos = new FileOutputStream(destPath.toFile())) {
                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    fos.write(buffer, 0, bytesRead);
                }
            }
            
            if (!Files.exists(destPath)) {
                logger.error("文件保存后不存在: {}", destPath.toAbsolutePath());
                throw new RuntimeException("文件保存后不存在");
            }
            
            logger.info("文件上传成功: {}, 大小: {} bytes", destPath.toAbsolutePath(), Files.size(destPath));

            String avatarUrl = "/uploads/avatars/" + newFilename;
            logger.info("头像URL: {}", avatarUrl);
            
            return avatarUrl;
            
        } catch (IOException e) {
            logger.error("文件上传失败", e);
            throw new RuntimeException("图片上传失败：" + e.getMessage());
        } catch (Exception e) {
            logger.error("文件保存异常", e);
            throw new RuntimeException("图片保存异常：" + e.getMessage());
        }
    }

    private String getFileExtension(String filename) {
        int lastDotIndex = filename.lastIndexOf('.');
        if (lastDotIndex == -1) {
            return "";
        }
        return filename.substring(lastDotIndex);
    }

    private boolean isAllowedExtension(String extension) {
        for (String allowed : ALLOWED_EXTENSIONS) {
            if (allowed.equalsIgnoreCase(extension)) {
                return true;
            }
        }
        return false;
    }
}