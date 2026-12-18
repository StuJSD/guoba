package com.guoba.product.service;

import com.guoba.product.mapper.HelloMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
public class HelloService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss");

    private final HelloMapper helloMapper;

    public String hello() {
        return helloMapper.hello().format(FORMATTER);
    }
}
