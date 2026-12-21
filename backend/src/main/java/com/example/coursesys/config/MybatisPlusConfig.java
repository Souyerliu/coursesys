package com.example.coursesys.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis 配置（当前项目沿用原生 mybatis-spring-boot-starter 4.0.1）。
 */
@Configuration
@MapperScan("com.example.coursesys.mapper")
public class MybatisPlusConfig {
}
