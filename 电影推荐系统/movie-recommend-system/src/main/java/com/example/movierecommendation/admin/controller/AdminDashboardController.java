package com.example.movierecommendation.admin.controller;

import com.example.movierecommendation.admin.entity.DashboardStats;
import com.example.movierecommendation.admin.service.DashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.util.Map;

@RestController
public class AdminDashboardController {
    @Autowired
    private DashboardService dashboardService;

    @GetMapping("/admin/dashboard/stats")
    public Map<String, Object> stats() {
        Map<String, Object> result = new java.util.HashMap<>();
        try {
            DashboardStats stats = dashboardService.getStats();
            result.put("code", 200);
            result.put("data", stats);
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "获取统计数据失败: " + e.getMessage());
        }
        return result;
    }
    
    @GetMapping("/admin/dashboard/recommend-trend")
    public Map<String, Object> getRecommendTrend() {
        Map<String, Object> result = new java.util.HashMap<>();
        try {
            List<Map<String, Object>> trendData = dashboardService.getRecommendTrendData();
            result.put("code", 200);
            result.put("data", trendData);
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "获取推荐趋势数据失败: " + e.getMessage());
            result.put("data", java.util.Collections.emptyList());
        }
        return result;
    }
    
    @GetMapping("/admin/dashboard/user-activity")
    public Map<String, Object> getUserActivity() {
        List<Map<String, Object>> activityData = dashboardService.getUserActivityData();
        Map<String, Object> result = new java.util.HashMap<>();
        result.put("code", 200);
        result.put("data", activityData);
        return result;
    }
    
    @GetMapping("/admin/dashboard/system-logs")
    public Map<String, Object> getSystemLogs() {
        List<Map<String, Object>> logs = dashboardService.getSystemLogs();
        Map<String, Object> result = new java.util.HashMap<>();
        result.put("code", 200);
        result.put("data", logs);
        return result;
    }
}
