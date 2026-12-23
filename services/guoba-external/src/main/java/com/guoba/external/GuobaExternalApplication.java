package com.guoba.external;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class GuobaExternalApplication {

    public static void main(String[] args) {
        SpringApplication.run(GuobaExternalApplication.class, args);
    }
}
