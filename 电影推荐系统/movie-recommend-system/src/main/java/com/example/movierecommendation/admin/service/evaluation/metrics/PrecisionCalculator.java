package com.example.movierecommendation.admin.service.evaluation.metrics;

import com.example.movierecommendation.admin.entity.Movie;
import com.example.movierecommendation.admin.entity.Rating;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Precision（准确率）计算器
 *
 * Precision = 推荐结果中"用户真正感兴趣"的电影数量 / 推荐电影总数
 */
@Component
public class PrecisionCalculator {

    private static final double RELEVANT_THRESHOLD = 4.0;

    public double calculatePrecision(
            List<Movie> recommendations,
            List<Rating> userRatings,
            Map<Long, Double> movieAvgRatings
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

        long hitCount = recommendations.stream()
                .map(Movie::getMovieId)
                .filter(Objects::nonNull)
                .filter(relevantMovieIds::contains)
                .count();

        return (double) hitCount / recommendations.size();
    }
}
