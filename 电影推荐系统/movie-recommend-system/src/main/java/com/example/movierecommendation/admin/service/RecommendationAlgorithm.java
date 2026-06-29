package com.example.movierecommendation.admin.service;

import com.example.movierecommendation.admin.entity.Movie;
import java.util.List;
import java.util.Map;

public interface RecommendationAlgorithm {
    Map<Long, Double> recommend(Long userId, int topN);
    String getAlgorithmName();
}
