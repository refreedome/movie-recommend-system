package com.example.movierecommendation.controller;

import com.example.movierecommendation.api.ApiResponse;
import com.example.movierecommendation.dto.AiChatRequest;
import com.example.movierecommendation.dto.AiChatResponse;
import com.example.movierecommendation.service.AiService;
import com.example.movierecommendation.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    @Autowired
    private AiService aiService;
    @Autowired
    private JwtUtil jwtUtil;

    @PostMapping("/chat")
    public ApiResponse<?> chat(@RequestHeader("Authorization") String token,
                               @Validated @RequestBody AiChatRequest req) {
        Long userId;
        try {
            userId = jwtUtil.getUserIdFromToken(token.replace("Bearer ", ""));
        } catch (Exception e) {
            return ApiResponse.fail(401, "请先登录");
        }
        try {
            AiChatResponse result = aiService.chat(userId, req.getMessage());
            return ApiResponse.success(result);
        } catch (Exception e) {
            return ApiResponse.fail(500, "AI 服务异常：" + e.getMessage());
        }
    }
}
