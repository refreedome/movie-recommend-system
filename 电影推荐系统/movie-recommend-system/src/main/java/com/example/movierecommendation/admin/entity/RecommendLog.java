package com.example.movierecommendation.admin.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class RecommendLog {
    private Long id;
    private Long userId;
    private Integer movieId;
    private Double score;
    private String algorithm;
    private LocalDateTime createTime;
}
