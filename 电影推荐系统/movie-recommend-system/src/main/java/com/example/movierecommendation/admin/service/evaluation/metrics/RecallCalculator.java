package com.example.movierecommendation.admin.service.evaluation.metrics;

import com.example.movierecommendation.admin.entity.Movie;
import com.example.movierecommendation.admin.entity.Rating;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Recall（召回率）计算器
 *
 * Recall = 推荐结果中命中的相关项数量 / 用户真正感兴趣的总相关项数量
 */
@Component
public class RecallCalculator {

    private static final double RELEVANT_THRESHOLD = 4.0;

    public double calculateRecall(
            List<Movie> recommendations,
            List<Rating> userRatings,
            Map<Long, Double> movieAvgRatings,
            long totalRelevantItems
    ) {
        if (recommendations == null || recommendations.isEmpty()) {
            return 0.0;
        }

        if (userRatings == null) {
            userRatings = Collections.emptyList();
        }

        Set<Long> relevantMovieIds = userRatings.stream()
                .filter(rating ->
                        rating.getRating() != null
                                && rating.getRating() >= RELEVANT_THRESHOLD
                )
                .map(Rating::getMovieId)
                .collect(Collectors.toSet());

        if (relevantMovieIds.isEmpty()) {
            return 0.0;
        }

        if (totalRelevantItems <= 0) {
            totalRelevantItems = relevantMovieIds.size();
        }

        long hitCount = recommendations.stream()
                .map(Movie::getMovieId)
                .filter(Objects::nonNull)
                .filter(relevantMovieIds::contains)
                .count();

        return (double) hitCount / totalRelevantItems;
    }

    public long countTotalRelevantItems(
            List<Movie> allMovies,
            Set<Long> userRatedMovieIds,
            Map<Long, Double> movieAvgRatings
    ) {
        return 0L;
    }

    public long countTotalRelevantItems(
            List<Rating> userRatings
    ) {
        if (userRatings == null || userRatings.isEmpty()) {
            return 0L;
        }

        return userRatings.stream()
                .filter(rating ->
                        rating.getRating() != null
                                && rating.getRating() >= RELEVANT_THRESHOLD
                )
                .count();
    }
}
