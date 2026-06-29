package com.example.movierecommendation.admin.service.evaluation.metrics;

import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class CoverageCalculator {

    public double calculateCoverage(Set<Long> recommendedMovies, int totalMoviesInCatalog) {
        if (totalMoviesInCatalog == 0 || recommendedMovies == null || recommendedMovies.isEmpty()) {
            return 0.0;
        }

        return (double) recommendedMovies.size() / totalMoviesInCatalog * 100;
    }
}
