package com.example.movierecommendation.controller;

import com.example.movierecommendation.api.ApiResponse;
import com.example.movierecommendation.model.Movie;
import com.example.movierecommendation.service.RecommendationService;
import com.example.movierecommendation.util.JwtUtil;
import com.example.movierecommendation.dto.RecommendationDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {
    
    @Autowired
    private RecommendationService recommendationService;
    
    @Autowired
    private JwtUtil jwtUtil;
    
    // 获取个性化推荐列表
    @GetMapping("/personal")
    public ApiResponse<?> getPersonalRecommendations(
            @RequestHeader(value = "Authorization", required = false) String token,
            @RequestParam(defaultValue = "20") int topN,
            @RequestParam(defaultValue = "0") long seed
    ) {
        if (token == null || !token.startsWith("Bearer ")) {
            return ApiResponse.fail(401, "请先登录");
        }
        try {
            Long userId = jwtUtil.getUserIdFromToken(token.replace("Bearer ", ""));
            List<Movie> recommendations = recommendationService.getHybridRecommendations(userId, topN, "user", seed);
            return ApiResponse.success(recommendations);
        } catch (Exception e) {
            return ApiResponse.fail(401, "无效token");
        }
    }
    
    // 获取带有推荐理由的个性化推荐列表
    @GetMapping("/personal-with-reason")
    public ApiResponse<?> getPersonalRecommendationsWithReason(
            @RequestHeader(value = "Authorization", required = false) String token,
            @RequestParam(defaultValue = "20") int topN,
            @RequestParam(defaultValue = "0") long seed
    ) {
        if (token == null || !token.startsWith("Bearer ")) {
            return ApiResponse.fail(401, "请先登录");
        }
        try {
            Long userId = jwtUtil.getUserIdFromToken(token.replace("Bearer ", ""));
            List<RecommendationDTO> recommendations = recommendationService.getHybridRecommendationsWithReason(userId, topN, "user", seed);
            return ApiResponse.success(recommendations);
        } catch (Exception e) {
            return ApiResponse.fail(401, "无效token");
        }
    }
    
    // 获取热门推荐列表
    @GetMapping("/hot")
    public ApiResponse<?> getHotRecommendations(
            @RequestParam(defaultValue = "20") int topN
    ) {
        List<Movie> recommendations = recommendationService.getHotMovies(topN);
        return ApiResponse.success(recommendations);
    }
}