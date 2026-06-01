package com.aga;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * AGA - 无障碍游戏输入适配训练平台启动类
 */
@SpringBootApplication
@MapperScan("com.aga.mapper")
public class AdaptiveGameAccessApplication {

    public static void main(String[] args) {
        SpringApplication.run(AdaptiveGameAccessApplication.class, args);
    }
}
