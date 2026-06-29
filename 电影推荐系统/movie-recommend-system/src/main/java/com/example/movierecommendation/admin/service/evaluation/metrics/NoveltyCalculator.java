package com.example.movierecommendation.admin.service.evaluation.metrics;

import com.example.movierecommendation.admin.entity.Movie;
import com.example.movierecommendation.admin.entity.Rating;
import com.example.movierecommendation.admin.mapper.RatingMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class NoveltyCalculator {

    @Autowired
    private RatingMapper ratingMapper;

    public double calculateNoveltyWithExclusion(List<Movie> recommendations, List<Rating> trainRatings) {
        if (recommendations == null || recommendations.isEmpty()) {
            return 0.0;
        }

        Set<Long> trainMovieIds = trainRatings.stream()
            .map(Rating::getMovieId)
            .collect(Collectors.toSet());

        long novelCount = recommendations.stream()
            .map(Movie::getMovieId)
            .filter(movieId -> !trainMovieIds.contains(movieId))
            .count();

        double baseNovelty = (double) novelCount / recommendations.size();

        double popularityFactor = calculatePopularityFactor(recommendations);

        return baseNovelty * (1 - popularityFactor * 0.5);
    }

    public double calculateNovelty(List<Movie> recommendations, List<Rating> userHistory) {
        if (recommendations == null || recommendations.isEmpty()) {
            return 0.0;
        }

        Set<Long> userRatedMovies = userHistory.stream()
            .map(Rating::getMovieId)
            .collect(Collectors.toSet());

        long novelCount = recommendations.stream()
            .map(Movie::getMovieId)
            .filter(movieId -> !userRatedMovies.contains(movieId))
            .count();

        double baseNovelty = (double) novelCount / recommendations.size();

        double popularityFactor = calculatePopularityFactor(recommendations);

        return baseNovelty * (1 - popularityFactor * 0.5);
    }

    private double calculatePopularityFactor(List<Movie> recommendations) {
        if (recommendations.isEmpty()) {
            return 0.0;
        }

        double totalPopularity = 0.0;
        int count = 0;

        for (Movie movie : recommendations) {
            Integer ratingCount = ratingMapper.countByMovieId(movie.getMovieId());
            if (ratingCount != null && ratingCount > 0) {
                totalPopularity += Math.log1p(ratingCount);
                count++;
            }
        }

        if (count == 0) {
            return 0.0;
        }

        double avgLogPopularity = totalPopularity / count;
        double maxLogPopularity = Math.log1p(1000);

        return avgLogPopularity / maxLogPopularity;
    }
}
