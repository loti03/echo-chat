package com.echochat.dto;

import lombok.Data;

import java.util.List;

/**
 * 创建群组请求 DTO
 * 
 * ===========================================
 * 【老师讲解】为什么需要这个 DTO？
 * ===========================================
 * - 创建群组时，前端需要传递群组名称、描述和初始成员列表
 * - 使用 DTO 接收请求参数，避免直接使用 Entity
 * - 可以添加参数校验注解
 * 
 * ===========================================
 * 【老师讲解】请求格式
 * ===========================================
 * {
 *   "name": "技术交流群",
 *   "description": "技术交流讨论群",
 *   "initialMembers": [2, 3, 4]
 * }
 */
@Data//数据传输对象，用于接收前端请求参数，@Data注解会自动生成getter和setter方法
public class CreateGroupDTO {

    /**
     * 群组名称（必填）
     */
    private String name;

    /**
     * 群组描述（可选）
     */
    private String description;

    /**
     * 初始成员列表（用户 ID，可选）
     */
    private List<Long> initialMembers;
}