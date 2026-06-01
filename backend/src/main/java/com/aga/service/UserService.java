package com.aga.service;

import com.aga.entity.User;
import com.baomidou.mybatisplus.extension.service.IService;

public interface UserService extends IService<User> {

    User register(String username, String password, String nickname, String email, String disabilityType);

    User login(String username, String password);
}
