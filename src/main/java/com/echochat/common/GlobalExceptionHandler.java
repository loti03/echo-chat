package com.echochat.common;

import io.jsonwebtoken.JwtException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.stream.Collectors;

/**
 * 全局异常处理器
 * 
 * ===========================================
 * 【老师讲解】为什么需要全局异常处理器？
 * ===========================================
 * 1. 统一异常处理：所有异常都在这里处理，返回统一格式
 * 2. 避免暴露堆栈：前端只看到友好的错误信息，看不到代码细节
 * 3. 便于维护：异常处理逻辑集中在一个地方
 * 4. 提高用户体验：返回清晰的错误提示
 * 
 * ===========================================
 * 【老师讲解】@RestControllerAdvice 的作用
 * ===========================================
 * @RestControllerAdvice = @ControllerAdvice + @ResponseBody
 * 1. @ControllerAdvice：告诉 Spring 这是一个全局异常处理器
 * 2. @ResponseBody：将返回值转换为 JSON--json就是一个能让前端看得懂的格式
 * 
 * ===========================================
 * 【老师讲解】异常处理顺序
 * ===========================================
 * Spring 会按照以下顺序查找异常处理器：
 * 1. 最具体的异常类型（如 RuntimeException）
 * 2. 父类异常类型（如 Exception）
 * 
 * 所以 RuntimeException 会被 handleRuntimeException() 处理，
 * 而不是被 handleException() 处理。
 * 
 * ===========================================
 * 【老师讲解】常见异常类型
 * ===========================================
 * 1. RuntimeException：业务异常（账号不存在、密码错误）
 * 2. MethodArgumentNotValidException：参数校验失败（@Valid 校验失败）
 * 3. ConstraintViolationException：约束违反异常
 * 4. Exception：兜底处理，捕获所有未处理的异常
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * 处理业务异常（RuntimeException）
     * 
     * ===========================================
     * 【老师讲解】什么时候触发？
     * ===========================================
     * 当 Service 层抛出 RuntimeException 时：
     * - 账号不存在
     * - 密码错误
     * - 其他业务逻辑错误
     * 
     * 返回码：400（Bad Request）
     * 返回消息：异常的 message
     * 
     * @param e RuntimeException 异常
     * @return Result<Void> 包含错误信息的统一结果
     */
    @ExceptionHandler(RuntimeException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> handleRuntimeException(RuntimeException e) {
        // 记录日志（不打印堆栈，业务异常通常不需要）
        logger.warn("业务异常: {}", e.getMessage());
        
        // 返回错误信息
        return Result.error(400, e.getMessage());
    }

    /**
     * 处理参数校验失败异常（@Valid 校验失败）
     * 
     * ===========================================
     * 【老师讲解】什么时候触发？
     * ===========================================
     * 当 @Valid 注解校验失败时：
     * - @NotBlank：字段为空
     * - @Size：字段长度不符合要求
     * - @Pattern：字段格式不符合要求
     * 
     * 返回码：400（Bad Request）
     * 返回消息：所有校验失败的字段和错误信息
     * 
     * @param e MethodArgumentNotValidException 异常
     * @return Result<Void> 包含错误信息的统一结果
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> handleValidationException(MethodArgumentNotValidException e) {
        // 获取所有校验失败的字段
        String errorMessage = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));
        
        // 记录日志
        logger.warn("参数校验失败: {}", errorMessage);
        
        // 返回错误信息
        return Result.error(400, errorMessage);
    }

    /**
     * 处理约束违反异常
     * 
     * @param e ConstraintViolationException 异常
     * @return Result<Void> 包含错误信息的统一结果
     */
    @ExceptionHandler(ConstraintViolationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> handleConstraintViolationException(ConstraintViolationException e) {
        String errorMessage = e.getConstraintViolations().stream()
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.joining(", "));
        
        logger.warn("约束违反: {}", errorMessage);
        
        return Result.error(400, errorMessage);
    }

    @ExceptionHandler(DuplicateKeyException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> handleDuplicateKeyException(DuplicateKeyException e) {
        logger.warn("唯一键冲突: {}", e.getMessage());
        return Result.error(400, "记录已存在，请勿重复提交");
    }

    @ExceptionHandler(JwtException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public Result<Void> handleJwtException(JwtException e) {
        logger.warn("JWT 验证失败: {}", e.getMessage());
        return Result.error(401, "Token 无效，请重新登录");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException e) {
        logger.warn("文件大小超过限制: {}", e.getMessage());
        return Result.error(400, "文件大小不能超过 10MB");
    }

    /**
     * 处理所有其他异常（兜底）
     */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Result<Void> handleException(Exception e) {
        logger.error("系统异常", e);
        
        String message = e.getMessage();
        if (message == null || message.isEmpty()) {
            message = "系统繁忙，请稍后重试";
        }
        
        if (message.length() > 200) {
            message = message.substring(0, 200) + "...";
        }
        
        return Result.error(500, message);
    }
}
