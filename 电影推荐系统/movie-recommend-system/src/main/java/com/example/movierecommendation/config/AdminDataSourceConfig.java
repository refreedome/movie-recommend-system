package com.example.movierecommendation.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis配置 - 共用主数据源
 * 合并后管理端和用户端使用同一个 movie_recommend 数据库
 */
@Configuration
@MapperScan(basePackages = "com.example.movierecommendation.admin.mapper")
public class AdminDataSourceConfig {
    // MyBatis 自动使用 Spring Boot 配置的主数据源
    // 无需额外配置双数据源
}
