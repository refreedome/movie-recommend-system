package com.example.movierecommendation.model;

import lombok.Data;

import javax.persistence.*;
import java.util.Date;

@Data
@Entity
@Table(name = "movie_comment")
public class MovieComment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "movie_id")
    private Long movieId;

    @Column(name = "user_id")
    private Long userId;

    private String username;

    @Column(columnDefinition = "TEXT")
    private String content;

    private Integer likes;

    @Column(name = "ai_score")
    private Integer aiScore;

    @Column(name = "ai_score_reason", length = 500)
    private String aiScoreReason;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "created_at")
    private Date createdAt;

    @PrePersist
    protected void onCreate() {
        if (likes == null) likes = 0;
        createdAt = new Date();
    }
}

