package com.example.movierecommendation.admin.entity;

import java.time.LocalDateTime;

public class Comment {
    private Long id;
    private Long userId;
    private Integer movieId;
    private String content;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    public Comment() {}
    public Comment(Long userId, Integer movieId, String content) {
        this.userId = userId;
        this.movieId = movieId;
        this.content = content;
        this.createTime = LocalDateTime.now();
        this.updateTime = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Integer getMovieId() { return movieId; }
    public void setMovieId(Integer movieId) { this.movieId = movieId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
    public LocalDateTime getUpdateTime() { return updateTime; }
    public void setUpdateTime(LocalDateTime updateTime) { this.updateTime = updateTime; }
}
