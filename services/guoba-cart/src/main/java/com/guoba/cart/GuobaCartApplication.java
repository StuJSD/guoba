package com.guoba.cart;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.guoba.cart.mapper")
public class GuobaCartApplication {

    public static void main(String[] args) {
        SpringApplication.run(GuobaCartApplication.class, args);
    }
}
