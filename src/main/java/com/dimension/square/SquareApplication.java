package com.dimension.square;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 次元广场应用启动类
 *
 * @EnableScheduling 启用 LLM 健康检查等定时任务
 */
@SpringBootApplication
@MapperScan("com.dimension.square.mapper")
@EnableScheduling
public class SquareApplication {

    public static void main(String[] args) {
        SpringApplication.run(SquareApplication.class, args);
    }

}
