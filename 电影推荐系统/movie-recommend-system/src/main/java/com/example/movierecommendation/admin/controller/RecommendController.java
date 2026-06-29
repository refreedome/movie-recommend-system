package com.example.movierecommendation.admin.controller;

import com.example.movierecommendation.admin.entity.Movie;
import com.example.movierecommendation.admin.entity.RecommendLog;
import com.example.movierecommendation.admin.mapper.MovieMapper;
import com.example.movierecommendation.admin.mapper.RecommendLogMapper;
import com.example.movierecommendation.admin.service.ContentBasedService;
import com.example.movierecommendation.admin.service.HybridRecommendationService;
import com.example.movierecommendation.admin.service.RecommendationAlgorithm;
import com.example.movierecommendation.admin.service.UserBasedCFService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/recommend")
public class RecommendController {

    @Autowired
    private HybridRecommendationService hybridRecommendationService;

    @Autowired
    private UserBasedCFService cfService;

    @Autowired
    private ContentBasedService cbService;

    @Autowired
    private MovieMapper movieMapper;

    @Autowired
    private RecommendLogMapper recommendLogMapper;

    private Map<String, Object> processRecommendation(Long userId, int topN, String algorithmType, RecommendationAlgorithm algorithm) {
        Map<String, Object> result = new HashMap<>();
        try {
            Map<Long, Double> predictions = algorithm.recommend(userId, topN);
            List<Movie> recommendations = convertToMovies(predictions);
            
            saveRecommendLogs(userId, recommendations, algorithmType);
            
            result.put("code", 200);
            result.put("data", recommendations);
            result.put("algorithm", algorithmType);
            result.put("count", recommendations.size());
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "推荐失败: " + e.getMessage());
            e.printStackTrace();
        }
        return result;
    }

    @GetMapping("/hybrid/{userId}")
    public Map<String, Object> getHybridRecommend(
        @PathVariable Long userId,
        @RequestParam(defaultValue = "10") int topN,
        @RequestParam(required = false) String userGroup
    ) {
        Map<String, Object> result = new HashMap<>();
        try {
            Double currentAlpha = hybridRecommendationService.getCurrentAlpha(userGroup);
            
            List<Movie> recommendations = hybridRecommendationService
                .getHybridRecommendations(userId, topN, userGroup);
            
            saveRecommendLogs(userId, recommendations, "hybrid");
            
            result.put("code", 200);
            result.put("data", recommendations);
            result.put("algorithm", "hybrid");
            result.put("count", recommendations.size());
            result.put("current_alpha", currentAlpha);
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "推荐失败: " + e.getMessage());
            e.printStackTrace();
        }
        return result;
    }

    @GetMapping("/cf/{userId}")
    public Map<String, Object> getCFRecommend(
        @PathVariable Long userId,
        @RequestParam(defaultValue = "10") int topN
    ) {
        return processRecommendation(userId, topN, "collaborative_filtering", cfService);
    }

    @GetMapping("/cb/{userId}")
    public Map<String, Object> getCBRecommend(
        @PathVariable Long userId,
        @RequestParam(defaultValue = "10") int topN
    ) {
        return processRecommendation(userId, topN, "content_based", cbService);
    }

    private List<Movie> convertToMovies(Map<Long, Double> predictions) {
        if (predictions == null || predictions.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> movieIds = new ArrayList<>(predictions.keySet());
        List<Movie> movies = movieMapper.findByIds(movieIds);

        Map<Long, Movie> movieMap = movies.stream()
                .collect(Collectors.toMap(
                        Movie::getMovieId,
                        m -> m,
                        (m1, m2) -> m1
                ));

        List<Movie> result = new ArrayList<>();
        for (Map.Entry<Long, Double> entry : predictions.entrySet()) {
            Movie movie = movieMap.get(entry.getKey());
            if (movie != null) {
                movie.setAverageRating(entry.getValue());
                result.add(movie);
            }
        }

        return result;
    }

    private void saveRecommendLogs(Long userId, List<Movie> recommendations, String algorithm) {
        if (recommendations == null || recommendations.isEmpty()) {
            return;
        }
        
        try {
            for (Movie movie : recommendations) {
                RecommendLog log = new RecommendLog();
                log.setUserId(userId);
                log.setMovieId(movie.getMovieId().intValue());
                log.setScore(movie.getAverageRating());
                log.setAlgorithm(algorithm);
                
                recommendLogMapper.insert(log);
            }
        } catch (Exception e) {
            System.err.println("保存推荐日志失败: " + e.getMessage());
        }
    }
}
