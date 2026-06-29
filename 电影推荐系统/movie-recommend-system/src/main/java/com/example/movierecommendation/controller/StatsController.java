package com.example.movierecommendation.controller;

import com.example.movierecommendation.api.ApiResponse;
import com.example.movierecommendation.model.UserBehavior;
import com.example.movierecommendation.model.UserInterestTag;
import com.example.movierecommendation.repository.UserBehaviorRepository;
import com.example.movierecommendation.service.UserPreferenceService;
import com.example.movierecommendation.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;

@RestController
@RequestMapping("/api/stats")
public class StatsController {

    @Autowired
    private JwtUtil jwtUtil;
    @Autowired
    private UserBehaviorRepository userBehaviorRepository;
    @Autowired
    private UserPreferenceService userPreferenceService;

    private Long uid(String token) {
        return jwtUtil.getUserIdFromToken(token.replace("Bearer ", ""));
    }

    @GetMapping("/rating-distribution")
    public ApiResponse<?> ratingDistribution(@RequestHeader("Authorization") String token) {
        Long userId = uid(token);
        List<UserBehavior> behaviors = userBehaviorRepository.findByUserIdAndBehaviorType(userId, "rate");
        Map<Integer, Integer> dist = new HashMap<>();
        for (int i = 1; i <= 5; i++) dist.put(i, 0);
        for (UserBehavior b : behaviors) {
            if (b.getRatingValue() != null && b.getRatingValue() >= 1 && b.getRatingValue() <= 5) {
                dist.put(b.getRatingValue(), dist.get(b.getRatingValue()) + 1);
            }
        }
        List<Map<String, Object>> data = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            Map<String, Object> row = new HashMap<>();
            row.put("star", i);
            row.put("count", dist.get(i));
            data.add(row);
        }
        return ApiResponse.success(data);
    }

    @GetMapping("/tag-radar")
    public ApiResponse<?> tagRadar(@RequestHeader("Authorization") String token) {
        Long userId = uid(token);
        // 基于用户行为动态计算并持久化标签权重
        List<UserInterestTag> tags = userPreferenceService.computeDynamicTagWeights(userId);
        return ApiResponse.success(tags);
    }

    @GetMapping("/viewing-trend")
    public ApiResponse<?> viewingTrend(@RequestHeader("Authorization") String token) {
        Long userId = uid(token);
        List<Object[]> rows = userBehaviorRepository.countByMonth(userId);
        List<Map<String, Object>> data = new ArrayList<>();
        for (Object[] row : rows) {
            Map<String, Object> m = new HashMap<>();
            m.put("month", row[0]);
            m.put("count", row[1]);
            data.add(m);
        }
        return ApiResponse.success(data);
    }
}

