package com.guoba.pay;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.guoba.pay.mapper")
public class GuobaPayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GuobaPayApplication.class, args);
    }
}
