package com.example.movierecommendation.model;

import lombok.Data;
import javax.persistence.*;

@Data
@Entity
@Table(name = "user_preference")
public class UserPreference {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "cf_weight")
    private Double cfWeight; // 协同过滤权重（默认0.5）

    @Column(name = "content_weight")
    private Double contentWeight; // 内容过滤权重（默认0.5）
}