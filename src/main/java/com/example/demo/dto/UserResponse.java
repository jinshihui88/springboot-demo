package com.example.demo.dto;

import com.example.demo.entity.User;

import java.time.LocalDateTime;

/** 响应 DTO：不直接把 JPA 实体暴露给前端。 */
public record UserResponse(Long id, String username, String email, Integer age,
                           LocalDateTime createTime) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getEmail(),
                user.getAge(), user.getCreateTime());
    }
}
