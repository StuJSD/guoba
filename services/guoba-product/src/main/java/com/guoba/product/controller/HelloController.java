package com.guoba.product.controller;

import com.guoba.product.service.HelloService;
import guoba.common.response.ApiResult;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 网关联调入口：frontend → Gateway /api/hello/world → guoba-product /hello/world。
 */
@RestController
@RequestMapping("/hello")
@RequiredArgsConstructor
public class HelloController {

    private final HelloService helloService;

    @GetMapping("/world")
    public ApiResult<String> world() {
        return ApiResult.ok(helloService.hello());
    }
}
