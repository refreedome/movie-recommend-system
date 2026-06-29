package com.example.movierecommendation.controller;

import com.example.movierecommendation.api.ApiResponse;
import com.example.movierecommendation.model.UserPreference;
import com.example.movierecommendation.service.UserPreferenceService;
import com.example.movierecommendation.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user")
public class UserPreferenceController {
    
    @Autowired
    private UserPreferenceService userPreferenceService;
    
    @Autowired
    private JwtUtil jwtUtil;
    
    // 获取推荐偏好权重
    @GetMapping("/preference")
    public ApiResponse<?> getPreference(@RequestHeader("Authorization") String token) {
        try {
            Long userId = jwtUtil.getUserIdFromToken(token.replace("Bearer ", ""));
            UserPreference preference = userPreferenceService.getPreferenceByUserId(userId);
            return ApiResponse.success(preference);
        } catch (Exception e) {
            return ApiResponse.fail(401, "无效token");
        }
    }
    
    // 更新推荐偏好权重
    @PutMapping("/preference")
    public ApiResponse<?> updatePreference(
            @RequestHeader("Authorization") String token,
            @RequestBody java.util.Map<String, Double> weights
    ) {
        try {
            Long userId = jwtUtil.getUserIdFromToken(token.replace("Bearer ", ""));
            Double cfWeight = weights.get("cfWeight");
            Double contentWeight = weights.get("contentWeight");
            UserPreference preference = userPreferenceService.updatePreference(userId, cfWeight, contentWeight);
            return ApiResponse.success(preference);
        } catch (Exception e) {
            return ApiResponse.fail(401, "无效token");
        }
    }
    
    // 获取用户兴趣标签（基于行为动态计算）
    @GetMapping("/tags")
    public ApiResponse<?> getInterestTags(@RequestHeader("Authorization") String token) {
        try {
            Long userId = jwtUtil.getUserIdFromToken(token.replace("Bearer ", ""));
            // 每次调用都基于用户行为重新计算并持久化
            return ApiResponse.success(userPreferenceService.computeDynamicTagWeights(userId));
        } catch (Exception e) {
            return ApiResponse.fail(401, "无效token");
        }
    }
    
    // 批量更新用户兴趣标签
    @PutMapping("/tags")
    public ApiResponse<?> updateInterestTags(
            @RequestHeader("Authorization") String token,
            @RequestBody java.util.List<java.util.Map<String, Object>> tags
    ) {
        try {
            Long userId = jwtUtil.getUserIdFromToken(token.replace("Bearer ", ""));
            return ApiResponse.success(userPreferenceService.batchUpdateInterestTags(userId, tags));
        } catch (Exception e) {
            return ApiResponse.fail(401, "无效token");
        }
    }
    
    // 获取用户统计数据（用于可视化）
    @GetMapping("/stats")
    public ApiResponse<?> getUserStats(@RequestHeader("Authorization") String token) {
        try {
            Long userId = jwtUtil.getUserIdFromToken(token.replace("Bearer ", ""));
            return ApiResponse.success(userPreferenceService.getUserStats(userId));
        } catch (Exception e) {
            return ApiResponse.fail(401, "无效token");
        }
    }
}