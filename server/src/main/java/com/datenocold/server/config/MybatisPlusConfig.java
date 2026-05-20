package com.datenocold.server.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@MapperScan("com.datenocold.server.data.mapper")
public class MybatisPlusConfig {
}
