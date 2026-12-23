package com.guoba.product;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.guoba.product.mapper")
public class GuobaProductApplication {

    public static void main(String[] args) {
        SpringApplication.run(GuobaProductApplication.class, args);
    }
}
