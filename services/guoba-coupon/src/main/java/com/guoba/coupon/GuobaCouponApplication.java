package com.guoba.coupon;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.guoba.coupon.mapper")
public class GuobaCouponApplication {

    public static void main(String[] args) {
        SpringApplication.run(GuobaCouponApplication.class, args);
    }
}
