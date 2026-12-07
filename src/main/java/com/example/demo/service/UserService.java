package com.example.demo.service;

import com.example.demo.dto.UserCreateRequest;
import com.example.demo.entity.User;

import java.util.List;

public interface UserService {

    User add(UserCreateRequest request);

    User getById(Long id);

    List<User> list();

    void delete(Long id);
}
