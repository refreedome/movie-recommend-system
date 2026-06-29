package com.example.movierecommendation.admin.entity;

import lombok.Data;

@Data
public class DashboardStats {
    private Integer userCount;
    private Integer movieCount;
    private Integer ratingCount;
    private Integer recommendCount;
    private Double systemCpuUsage;
    private Long systemMemoryUsed;
    private Long systemMemoryTotal;
    private Integer todayRecommendCount;
    private Integer weekRecommendCount;
    private Double averageRating;
    private Integer activeUserCount;
}
