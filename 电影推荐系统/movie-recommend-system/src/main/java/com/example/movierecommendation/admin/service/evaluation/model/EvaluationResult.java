package com.example.movierecommendation.admin.service.evaluation.model;

import java.util.HashSet;
import java.util.Set;

public class EvaluationResult {

    private int totalRecommendations;
    private int relevantRecommendations;
    private Set<Long> allRecommendedMovies;
    private double precision;
    private double recall;
    private double coverage;
    private double novelty;
    private int processedUsers;

    public EvaluationResult() {
        this.totalRecommendations = 0;
        this.relevantRecommendations = 0;
        this.allRecommendedMovies = new HashSet<>();
        this.precision = 0.0;
        this.recall = 0.0;
        this.coverage = 0.0;
        this.novelty = 0.0;
        this.processedUsers = 0;
    }

    public int getTotalRecommendations() { return totalRecommendations; }
    public void setTotalRecommendations(int totalRecommendations) { this.totalRecommendations = totalRecommendations; }

    public int getRelevantRecommendations() { return relevantRecommendations; }
    public void setRelevantRecommendations(int relevantRecommendations) { this.relevantRecommendations = relevantRecommendations; }

    public Set<Long> getAllRecommendedMovies() { return allRecommendedMovies; }
    public void setAllRecommendedMovies(Set<Long> allRecommendedMovies) { this.allRecommendedMovies = allRecommendedMovies; }

    public double getPrecision() { return precision; }
    public void setPrecision(double precision) { this.precision = precision; }

    public double getRecall() { return recall; }
    public void setRecall(double recall) { this.recall = recall; }

    public double getCoverage() { return coverage; }
    public void setCoverage(double coverage) { this.coverage = coverage; }

    public double getNovelty() { return novelty; }
    public void setNovelty(double novelty) { this.novelty = novelty; }

    public int getProcessedUsers() { return processedUsers; }
    public void setProcessedUsers(int processedUsers) { this.processedUsers = processedUsers; }
}
