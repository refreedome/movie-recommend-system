package com.example.movierecommendation.controller;

import com.example.movierecommendation.api.ApiResponse;
import com.example.movierecommendation.model.UserBehavior;
import com.example.movierecommendation.service.FeedbackService;
import com.example.movierecommendation.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/feedback")
public class FeedbackController {
    
    @Autowired
    private FeedbackService feedbackService;
    
    @Autowired
    private JwtUtil jwtUtil;
    
    // 提交用户反馈（喜欢/不喜欢）
    @PostMapping
    public ApiResponse<?> submitFeedback(
            @RequestHeader("Authorization") String token,
            @RequestBody java.util.Map<String, Object> feedback
    ) {
        try {
            Long userId = jwtUtil.getUserIdFromToken(token.replace("Bearer ", ""));
            Long movieId = ((Number) feedback.get("movieId")).longValue();
            String behaviorType = (String) feedback.get("behaviorType");
            UserBehavior behavior = feedbackService.saveFeedback(userId, movieId, behaviorType);
            return ApiResponse.success(behavior);
        } catch (Exception e) {
            return ApiResponse.fail(401, "无效token");
        }
    }
}