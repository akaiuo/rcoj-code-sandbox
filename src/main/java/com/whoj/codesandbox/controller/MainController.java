package com.whoj.codesandbox.controller;

import com.whoj.codesandbox.JavaDockerCodeSandbox;
import com.whoj.codesandbox.model.ExecuteCodeRequest;
import com.whoj.codesandbox.model.ExecuteCodeResponse;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController("/")
public class MainController {

    // 定义鉴权请求头和密钥
    private static final String AUTH_REQUEST_HEAD = "auth";

    private static final String AUTH_REQUEST_SECRET = "secretKey";

    @Resource
    private JavaDockerCodeSandbox javaDockerCodeSandbox;

    @GetMapping("/health")
    public String checkHealth() {
        return "ok!";
    }

    @PostMapping("/executeCode")
    public ExecuteCodeResponse executeCode(@RequestBody ExecuteCodeRequest executeCodeRequest, HttpServletRequest request, HttpServletResponse response) {
        String authHeader = request.getHeader(AUTH_REQUEST_HEAD);
        if (authHeader == null || !authHeader.equals(AUTH_REQUEST_SECRET)) {
            response.setStatus(403);
            return ExecuteCodeResponse.builder().message("无权限").build();
        }
        if (executeCodeRequest == null)
            throw new RuntimeException("请求参数为空");
        if (executeCodeRequest.getTime() == null)
            executeCodeRequest.setTime(10000L); // 默认为10s
        return javaDockerCodeSandbox.executeCode(executeCodeRequest);
    }
}
