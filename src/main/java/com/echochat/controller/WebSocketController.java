package com.echochat.controller;

import com.echochat.common.Result;
import com.echochat.service.WebSocketService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * WebSocket 控制器
 * 
 * ===========================================
 * 【老师讲解】接口设计说明
 * ===========================================
 * 提供在线状态相关的 HTTP 接口：
 * 1. GET /ws/online - 检查单个用户是否在线
 * 2. GET /ws/online-count - 获取在线用户数量
 */
@RestController
@RequestMapping("/online")
public class WebSocketController {

    private final WebSocketService webSocketService;

    public WebSocketController(WebSocketService webSocketService) {
        this.webSocketService = webSocketService;
    }

    /**
     * 检查用户是否在线
     * 
     * ===========================================
     * 【老师讲解】接口说明
     * ===========================================
     * 路径：GET /ws/online?userId=1
     * 
     * 返回值：
     * {
     *   "code": 200,
     *   "message": "success",
     *   "data": {
     *     "userId": 1,
     *     "online": true
     *   }
     * }
     * 
     * @param userId 用户 ID
     * @return Result<Map<String, Object>> 包含在线状态的结果
     */
    @GetMapping("/online")
    public Result<Map<String, Object>> checkOnline(@RequestParam Long userId) {
        boolean online = webSocketService.isOnline(userId);
        
        Map<String, Object> data = new HashMap<>();
        data.put("userId", userId);
        data.put("online", online);
        
        return Result.success(data);
    }

    /**
     * 获取在线用户数量
     * 
     * ===========================================
     * 【老师讲解】接口说明
     * ===========================================
     * 路径：GET /ws/online-count
     * 
     * 返回值：
     * {
     *   "code": 200,
     *   "message": "success",
     *   "data": 5
     * }
     * 
     * @return Result<Integer> 在线用户数量
     */
    @GetMapping("/online-count")
    public Result<Integer> getOnlineCount() {
        return Result.success(webSocketService.getOnlineCount());
    }
}