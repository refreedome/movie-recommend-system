package com.example.movierecommendation.admin.entity;

import java.time.LocalDateTime;

public class EvaluationMetrics {
    private Long id;
    private String algorithmType;
    private LocalDateTime evalStartTime;
    private LocalDateTime evalEndTime;
    private Integer testUserCount;
    private Double precision;
    private Double recall;
    private Double coverage;
    private Double novelty;
    private Integer totalRecommendations;
    private Integer relevantRecommendations;
    private Integer uniqueMoviesRecommended;
    private Integer totalMoviesInCatalog;
    private String timePeriod;
    private LocalDateTime createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getAlgorithmType() { return algorithmType; }
    public void setAlgorithmType(String algorithmType) { this.algorithmType = algorithmType; }
    public LocalDateTime getEvalStartTime() { return evalStartTime; }
    public void setEvalStartTime(LocalDateTime evalStartTime) { this.evalStartTime = evalStartTime; }
    public LocalDateTime getEvalEndTime() { return evalEndTime; }
    public void setEvalEndTime(LocalDateTime evalEndTime) { this.evalEndTime = evalEndTime; }
    public Integer getTestUserCount() { return testUserCount; }
    public void setTestUserCount(Integer testUserCount) { this.testUserCount = testUserCount; }
    public Double getPrecision() { return precision; }
    public void setPrecision(Double precision) { this.precision = precision; }
    public Double getRecall() { return recall; }
    public void setRecall(Double recall) { this.recall = recall; }
    public Double getCoverage() { return coverage; }
    public void setCoverage(Double coverage) { this.coverage = coverage; }
    public Double getNovelty() { return novelty; }
    public void setNovelty(Double novelty) { this.novelty = novelty; }
    public Integer getTotalRecommendations() { return totalRecommendations; }
    public void setTotalRecommendations(Integer totalRecommendations) { this.totalRecommendations = totalRecommendations; }
    public Integer getRelevantRecommendations() { return relevantRecommendations; }
    public void setRelevantRecommendations(Integer relevantRecommendations) { this.relevantRecommendations = relevantRecommendations; }
    public Integer getUniqueMoviesRecommended() { return uniqueMoviesRecommended; }
    public void setUniqueMoviesRecommended(Integer uniqueMoviesRecommended) { this.uniqueMoviesRecommended = uniqueMoviesRecommended; }
    public Integer getTotalMoviesInCatalog() { return totalMoviesInCatalog; }
    public void setTotalMoviesInCatalog(Integer totalMoviesInCatalog) { this.totalMoviesInCatalog = totalMoviesInCatalog; }
    public String getTimePeriod() { return timePeriod; }
    public void setTimePeriod(String timePeriod) { this.timePeriod = timePeriod; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
}
