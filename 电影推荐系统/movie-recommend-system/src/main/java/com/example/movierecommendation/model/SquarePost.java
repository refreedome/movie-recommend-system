package com.example.movierecommendation.model;

import lombok.Data;
import javax.persistence.*;
import java.util.Date;

@Data
@Entity
@Table(name = "square_posts")
public class SquarePost {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    private String username;

    private String title;

    @Column(columnDefinition = "TEXT")
    private String content;

    @Column(name = "movie_id")
    private Long movieId;

    @Column(name = "post_type")
    private String postType; // recommend, ask, discuss, review

    private Integer likes;

    @Column(name = "comment_count")
    private Integer commentCount;

    @Column(name = "is_anonymous")
    private Boolean isAnonymous;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "created_at")
    private Date createdAt;

    @PrePersist
    protected void onCreate() {
        if (likes == null) likes = 0;
        if (commentCount == null) commentCount = 0;
        if (isAnonymous == null) isAnonymous = false;
        createdAt = new Date();
    }
}
