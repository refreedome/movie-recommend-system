package com.example.movierecommendation.service;

import com.example.movierecommendation.model.Movie;
import com.example.movierecommendation.dto.RecommendationDTO;
import java.util.List;

public interface RecommendationService {
    List<Movie> getHybridRecommendations(Long userId, int topN, String userGroup, long seed);
    List<RecommendationDTO> getHybridRecommendationsWithReason(Long userId, int topN, String userGroup, long seed);
    List<Movie> getCollaborativeFilteringRecommendations(Long userId, int topN);
    List<Movie> getContentBasedRecommendations(Long userId, int topN);
    List<Movie> getHotMovies(int topN);
    String generateRecommendationReason(Long userId, Movie movie);
}