package com.example.movierecommendation.controller;

import com.example.movierecommendation.api.ApiResponse;
import com.example.movierecommendation.service.AchievementService;
import com.example.movierecommendation.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/achievements")
public class AchievementController {

    @Autowired private JwtUtil jwtUtil;
    @Autowired private AchievementService achievementService;

    private Long uid(String token) {
        return jwtUtil.getUserIdFromToken(token.replace("Bearer ", ""));
    }

    @GetMapping
    public ApiResponse<?> getUserAchievements(@RequestHeader("Authorization") String token) {
        Long userId = uid(token);
        // 每次查看成就时，先检查并自动解锁
        achievementService.checkAndUnlock(userId);
        return ApiResponse.success(achievementService.getUserAchievements(userId));
    }

    @GetMapping("/all")
    public ApiResponse<?> getAllAchievements(@RequestHeader("Authorization") String token) {
        return ApiResponse.success(achievementService.getAllAchievements(uid(token)));
    }
}
