package com.guoba.ware;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.guoba.ware.mapper")
public class GuobaWareApplication {

    public static void main(String[] args) {
        SpringApplication.run(GuobaWareApplication.class, args);
    }
}
