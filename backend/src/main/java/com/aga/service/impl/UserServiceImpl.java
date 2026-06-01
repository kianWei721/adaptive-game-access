package com.aga.service.impl;

import com.aga.entity.User;
import com.aga.exception.BusinessException;
import com.aga.mapper.UserMapper;
import com.aga.service.UserService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Override
    public User register(String username, String password, String nickname, String email, String disabilityType) {
        // 检查用户名是否已存在
        long count = count(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if (count > 0) {
            throw new BusinessException(400, "用户名已存在");
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(password); // MVP 阶段明文存储
        user.setNickname(nickname);
        user.setEmail(email);
        user.setDisabilityType(disabilityType);
        user.setStatus(1);
        user.setDeleted(0);
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        save(user);

        user.setPassword(null); // 不返回密码
        return user;
    }

    @Override
    public User login(String username, String password) {
        User user = getOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username)
                .eq(User::getPassword, password));
        if (user == null) {
            throw new BusinessException(401, "用户名或密码错误");
        }
        user.setPassword(null);
        return user;
    }
}
