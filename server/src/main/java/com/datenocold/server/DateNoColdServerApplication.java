package com.datenocold.server;

import com.datenocold.server.config.ServerProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(ServerProperties.class)
public class DateNoColdServerApplication {
    public static void main(String[] args) {
        SpringApplication.run(DateNoColdServerApplication.class, args);
    }
}
