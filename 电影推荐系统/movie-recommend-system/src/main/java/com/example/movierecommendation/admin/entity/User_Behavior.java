package com.example.movierecommendation.admin.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class User_Behavior {
    private Long id;
    private Long userId;
    private Long movieId;
    private String behaviorType;
    private LocalDateTime createTime;
}
