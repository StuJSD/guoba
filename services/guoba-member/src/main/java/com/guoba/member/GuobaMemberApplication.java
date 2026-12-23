package com.guoba.member;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.guoba.member.mapper")
public class GuobaMemberApplication {

    public static void main(String[] args) {
        SpringApplication.run(GuobaMemberApplication.class, args);
    }
}
