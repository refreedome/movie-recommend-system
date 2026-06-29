package com.example.movierecommendation.admin.entity;

import java.time.LocalDateTime;

public class Favorite {
    private Long id;
    private Long userId;
    private Integer movieId;
    private String favoriteName;
    private LocalDateTime createTime;

    public Favorite() {}
    public Favorite(Long userId, Integer movieId, String favoriteName) {
        this.userId = userId;
        this.movieId = movieId;
        this.favoriteName = favoriteName;
        this.createTime = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Integer getMovieId() { return movieId; }
    public void setMovieId(Integer movieId) { this.movieId = movieId; }
    public String getFavoriteName() { return favoriteName; }
    public void setFavoriteName(String favoriteName) { this.favoriteName = favoriteName; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
}
