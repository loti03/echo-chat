package com.echochat.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateProfileDTO {

    private String nickname;

    @Size(max = 80, message = "个人签名不能超过80个字符")
    private String bio;

    private String avatar;

    private String gender;

    private Integer birthYear;

    private String phone;

    private String email;
}