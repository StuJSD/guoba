package com.guoba.order;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.guoba.order.mapper")
public class GuobaOrderApplication {

    public static void main(String[] args) {
        SpringApplication.run(GuobaOrderApplication.class, args);
    }
}
