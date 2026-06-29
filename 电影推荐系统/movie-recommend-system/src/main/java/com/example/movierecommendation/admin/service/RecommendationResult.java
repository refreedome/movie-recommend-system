package com.example.movierecommendation.admin.service;

import java.util.HashMap;
import java.util.Map;

public class RecommendationResult {
    private Map<Long, Double> scores;
    private Map<Long, Integer> cfSupportCounts;
    private Map<Long, Integer> cbFeatureCounts;

    public RecommendationResult() {
        this.scores = new HashMap<>();
        this.cfSupportCounts = new HashMap<>();
        this.cbFeatureCounts = new HashMap<>();
    }

    public RecommendationResult(Map<Long, Double> scores) {
        this.scores = scores != null ? scores : new HashMap<>();
        this.cfSupportCounts = new HashMap<>();
        this.cbFeatureCounts = new HashMap<>();
    }

    public Map<Long, Double> getScores() { return scores; }
    public void setScores(Map<Long, Double> scores) { this.scores = scores; }
    public Map<Long, Integer> getCfSupportCounts() { return cfSupportCounts; }
    public void setCfSupportCounts(Map<Long, Integer> cfSupportCounts) { this.cfSupportCounts = cfSupportCounts; }
    public Map<Long, Integer> getCbFeatureCounts() { return cbFeatureCounts; }
    public void setCbFeatureCounts(Map<Long, Integer> cbFeatureCounts) { this.cbFeatureCounts = cbFeatureCounts; }
    public void addCfSupportCount(Long movieId, int count) { this.cfSupportCounts.put(movieId, count); }
    public void addCbFeatureCount(Long movieId, int count) { this.cbFeatureCounts.put(movieId, count); }
}
