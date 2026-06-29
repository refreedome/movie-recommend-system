package com.example.movierecommendation.admin.service;

import com.example.movierecommendation.admin.entity.DashboardStats;
import com.example.movierecommendation.admin.mapper.DashboardMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import com.sun.management.OperatingSystemMXBean;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

@Service
public class DashboardService {
    @Autowired
    private DashboardMapper dashboardMapper;

    public DashboardStats getStats() {
        DashboardStats stats = new DashboardStats();
        stats.setUserCount(dashboardMapper.getUserCount());
        stats.setMovieCount(dashboardMapper.getMovieCount());
        stats.setRatingCount(dashboardMapper.getRatingCount());
        stats.setRecommendCount(dashboardMapper.getRecommendCount());
        stats.setTodayRecommendCount(dashboardMapper.getTodayRecommendCount());
        stats.setWeekRecommendCount(dashboardMapper.getWeekRecommendCount());
        stats.setAverageRating(dashboardMapper.getAverageRating());
        stats.setActiveUserCount(dashboardMapper.getActiveUserCount());

        try {
            OperatingSystemMXBean osBean = (OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
            double cpuLoad = osBean.getSystemCpuLoad();
            if (cpuLoad < 0 || Double.isNaN(cpuLoad)) {
                cpuLoad = 0.0;
            }
            stats.setSystemCpuUsage(cpuLoad * 100);
        } catch (Exception e) {
            stats.setSystemCpuUsage(0.0);
        }

        MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();
        long usedMemory = memoryBean.getHeapMemoryUsage().getUsed();
        long maxMemory = memoryBean.getHeapMemoryUsage().getMax();
        if (usedMemory < 0) usedMemory = 0;
        if (maxMemory <= 0) maxMemory = 1;
        stats.setSystemMemoryUsed(usedMemory);
        stats.setSystemMemoryTotal(maxMemory);

        return stats;
    }

    public List<Map<String, Object>> getRecommendTrendData() {
        List<Map<String, Object>> trendData = dashboardMapper.getRecommendTrendLast7Days();
        List<Map<String, Object>> clickData = dashboardMapper.getClickTrendLast7Days();

        Map<String, Integer> dataMap = new HashMap<>();
        for (Map<String, Object> row : trendData) {
            String date = (String) row.get("date");
            Long count = (Long) row.get("count");
            dataMap.put(date, count.intValue());
        }

        Map<String, Integer> clickMap = new HashMap<>();
        for (Map<String, Object> row : clickData) {
            String date = (String) row.get("date");
            Long count = (Long) row.get("clickCount");
            clickMap.put(date, count.intValue());
        }

        List<Map<String, Object>> result = new ArrayList<>();
        LocalDate today = LocalDate.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        for (int i = 6; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            String dateStr = date.format(formatter);
            int count = dataMap.getOrDefault(dateStr, 0);
            int clickCount = clickMap.getOrDefault(dateStr, 0);
            Map<String, Object> item = new HashMap<>();
            item.put("date", dateStr);
            item.put("count", count);
            item.put("clickCount", clickCount);
            result.add(item);
        }
        return result;
    }

    public List<Map<String, Object>> getUserActivityData() {
        List<Map<String, Object>> hourlyData = dashboardMapper.getTodayHourlyActivity();
        Map<Integer, Integer> hourMap = new HashMap<>();
        for (Map<String, Object> row : hourlyData) {
            Integer hour = ((Number) row.get("hour")).intValue();
            Long count = (Long) row.get("count");
            hourMap.put(hour, count.intValue());
        }

        List<Map<String, Object>> result = new ArrayList<>();
        Map<String, Object> morning = new HashMap<>();
        morning.put("period", "0-6点");
        morning.put("count", getHourRangeCount(hourMap, 0, 6));
        result.add(morning);

        Map<String, Object> forenoon = new HashMap<>();
        forenoon.put("period", "6-12点");
        forenoon.put("count", getHourRangeCount(hourMap, 6, 12));
        result.add(forenoon);

        Map<String, Object> afternoon = new HashMap<>();
        afternoon.put("period", "12-18点");
        afternoon.put("count", getHourRangeCount(hourMap, 12, 18));
        result.add(afternoon);

        Map<String, Object> evening = new HashMap<>();
        evening.put("period", "18-24点");
        evening.put("count", getHourRangeCount(hourMap, 18, 24));
        result.add(evening);

        return result;
    }

    private int getHourRangeCount(Map<Integer, Integer> hourMap, int start, int end) {
        int total = 0;
        for (int i = start; i < end; i++) {
            total += hourMap.getOrDefault(i, 0);
        }
        return total;
    }

    public List<Map<String, Object>> getSystemLogs() {
        return dashboardMapper.getRecentRecommendLogs();
    }
}
