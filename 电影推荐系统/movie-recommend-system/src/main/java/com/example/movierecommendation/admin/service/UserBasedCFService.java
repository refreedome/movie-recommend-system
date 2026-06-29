package com.example.movierecommendation.admin.service;

import com.example.movierecommendation.admin.entity.Rating;
import com.example.movierecommendation.admin.mapper.RatingMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class UserBasedCFService implements RecommendationAlgorithm {

    private static final double MIN_SIMILARITY = 0.001;
    private static final int MAX_NEIGHBORS = 80;
    private static final int CANDIDATE_USER_LIMIT = 500;
    private static final int SIGNIFICANCE_THRESHOLD = 10;
    private static final int MIN_COMMON_MOVIES = 2;

    @Autowired
    private RatingMapper ratingMapper;
    private static final Logger log = LoggerFactory.getLogger(UserBasedCFService.class);

    @Override
    public Map<Long, Double> recommend(Long userId, int topN) {
        List<Rating> userRatings = ratingMapper.findByUserId(userId);
        if (userRatings == null || userRatings.isEmpty()) {
            log.info("用户 {} 无评分记录，无法进行协同过滤推荐", userId);
            return Collections.emptyMap();
        }
        return recommendWithRatings(userId, topN, userRatings);
    }

    public Map<Long, Double> recommendWithRatings(Long userId, int topN, List<Rating> userRatings) {
        if (userRatings == null || userRatings.isEmpty()) {
            log.info("用户 {} 无评分记录，无法进行协同过滤推荐", userId);
            return Collections.emptyMap();
        }
        Map<Long, List<Rating>> neighborRatingsMap = buildNeighborRatingsMapForEvaluation(userId);
        if (neighborRatingsMap.isEmpty()) {
            log.info("用户 {} 无有效邻居用户", userId);
            return Collections.emptyMap();
        }
        Map<Long, Double> similarUsers = findSimilarUsers(userRatings, neighborRatingsMap);
        if (similarUsers.isEmpty()) {
            log.info("用户 {} 无满足条件的相似用户", userId);
            return Collections.emptyMap();
        }
        return predictRatings(userRatings, similarUsers, neighborRatingsMap, topN);
    }

    public RecommendationResult recommendWithRatingsAndSupport(Long userId, int topN, List<Rating> userRatings) {
        if (userRatings == null || userRatings.isEmpty()) {
            log.info("用户 {} 无评分记录，无法进行协同过滤推荐", userId);
            return new RecommendationResult();
        }
        Map<Long, List<Rating>> neighborRatingsMap = buildNeighborRatingsMapForEvaluation(userId);
        if (neighborRatingsMap.isEmpty()) {
            log.info("用户 {} 无有效邻居用户", userId);
            return new RecommendationResult();
        }
        Map<Long, Double> similarUsers = findSimilarUsers(userRatings, neighborRatingsMap);
        if (similarUsers.isEmpty()) {
            log.info("用户 {} 无满足条件的相似用户", userId);
            return new RecommendationResult();
        }
        return predictRatingsWithSupport(userRatings, similarUsers, neighborRatingsMap, topN);
    }

    private Map<Long, List<Rating>> buildNeighborRatingsMapForEvaluation(Long userId) {
        List<Map<String, Object>> candidateUsersWithScore = ratingMapper.findCoRatedCandidateUsersWithIUF(userId, CANDIDATE_USER_LIMIT);
        if (candidateUsersWithScore == null || candidateUsersWithScore.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, List<Rating>> neighborRatingsMap = new HashMap<>();
        for (Map<String, Object> row : candidateUsersWithScore) {
            Long otherUserId = ((Number) row.get("user_id")).longValue();
            List<Rating> allNeighborRatings = ratingMapper.findByUserId(otherUserId);
            if (allNeighborRatings != null && !allNeighborRatings.isEmpty()) {
                neighborRatingsMap.put(otherUserId, allNeighborRatings);
            }
        }
        return neighborRatingsMap;
    }

    private Map<Long, Double> findSimilarUsers(List<Rating> targetUserRatings, Map<Long, List<Rating>> neighborRatingsMap) {
        Map<Long, Double> similarities = new HashMap<>();
        for (Map.Entry<Long, List<Rating>> entry : neighborRatingsMap.entrySet()) {
            Long otherUserId = entry.getKey();
            List<Rating> otherRatings = entry.getValue();
            double similarity = calculatePearsonSimilarity(targetUserRatings, otherRatings);
            if (similarity > MIN_SIMILARITY) {
                similarities.put(otherUserId, similarity);
            }
        }
        return similarities.entrySet().stream()
                .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                .limit(MAX_NEIGHBORS)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new));
    }

    private Map<Long, Double> averageRatingByMovie(List<Rating> ratings) {
        return ratings.stream().collect(Collectors.groupingBy(Rating::getMovieId, Collectors.averagingDouble(Rating::getRating)));
    }

    private double calculatePearsonSimilarity(List<Rating> ratingsA, List<Rating> ratingsB) {
        Map<Long, Double> mapA = averageRatingByMovie(ratingsA);
        Map<Long, Double> mapB = averageRatingByMovie(ratingsB);
        Set<Long> commonMovies;
        if (mapA.size() <= mapB.size()) {
            commonMovies = new HashSet<>();
            for (Long movieId : mapA.keySet()) {
                if (mapB.containsKey(movieId)) commonMovies.add(movieId);
            }
        } else {
            commonMovies = new HashSet<>();
            for (Long movieId : mapB.keySet()) {
                if (mapA.containsKey(movieId)) commonMovies.add(movieId);
            }
        }
        if (commonMovies.size() < 5) return 0.0;
        double meanA = commonMovies.stream().mapToDouble(mapA::get).average().orElse(0.0);
        double meanB = commonMovies.stream().mapToDouble(mapB::get).average().orElse(0.0);
        double numerator = 0.0, denominatorA = 0.0, denominatorB = 0.0;
        for (Long movieId : commonMovies) {
            double da = mapA.get(movieId) - meanA;
            double db = mapB.get(movieId) - meanB;
            numerator += da * db;
            denominatorA += da * da;
            denominatorB += db * db;
        }
        if (denominatorA < 1e-12 || denominatorB < 1e-12) return 0.0;
        double pearson = numerator / Math.sqrt(denominatorA * denominatorB);
        double significanceWeight = Math.min(Math.sqrt((double) commonMovies.size() / SIGNIFICANCE_THRESHOLD), 1.0);
        return pearson * significanceWeight;
    }

    private Map<Long, Double> predictRatings(List<Rating> targetUserRatings, Map<Long, Double> similarUsers, Map<Long, List<Rating>> neighborRatingsMap, int topN) {
        Set<Long> ratedMovies = new HashSet<>();
        double targetUserMean = 0.0;
        if (!targetUserRatings.isEmpty()) {
            double sum = 0.0;
            for (Rating rating : targetUserRatings) { ratedMovies.add(rating.getMovieId()); sum += rating.getRating(); }
            targetUserMean = sum / targetUserRatings.size();
        } else { targetUserMean = 2.5; }

        Map<Long, Double> neighborMeanCache = new HashMap<>();
        for (Long neighborUserId : similarUsers.keySet()) {
            List<Rating> neighborRatings = neighborRatingsMap.get(neighborUserId);
            if (neighborRatings == null || neighborRatings.isEmpty()) { neighborMeanCache.put(neighborUserId, 2.5); continue; }
            double sum = 0.0;
            for (Rating r : neighborRatings) sum += r.getRating();
            neighborMeanCache.put(neighborUserId, sum / neighborRatings.size());
        }

        Map<Long, Double> numeratorMap = new HashMap<>();
        Map<Long, Double> similaritySumMap = new HashMap<>();
        Map<Long, Integer> moviePopularityMap = new HashMap<>();

        for (Map.Entry<Long, Double> entry : similarUsers.entrySet()) {
            Long neighborUserId = entry.getKey();
            Double similarity = entry.getValue();
            List<Rating> neighborRatings = neighborRatingsMap.get(neighborUserId);
            if (neighborRatings == null || neighborRatings.isEmpty()) continue;
            Double neighborMean = neighborMeanCache.getOrDefault(neighborUserId, 2.5);
            for (Rating rating : neighborRatings) {
                Long movieId = rating.getMovieId();
                if (ratedMovies.contains(movieId)) continue;
                double deviation = rating.getRating() - neighborMean;
                numeratorMap.merge(movieId, similarity * deviation, Double::sum);
                similaritySumMap.merge(movieId, Math.abs(similarity), Double::sum);
                moviePopularityMap.merge(movieId, 1, Integer::sum);
            }
        }

        Map<Long, Double> predictions = new HashMap<>();
        for (Map.Entry<Long, Double> entry : numeratorMap.entrySet()) {
            Long movieId = entry.getKey();
            Double simSum = similaritySumMap.get(movieId);
            if (simSum == null || simSum <= 1e-9) continue;
            int supportCount = moviePopularityMap.getOrDefault(movieId, 0);
            if (supportCount < 1) continue;
            double predictedRating = targetUserMean + entry.getValue() / simSum;
            if (predictedRating < 1.0) predictedRating = 1.0;
            else if (predictedRating > 5.0) predictedRating = 5.0;
            predictions.put(movieId, predictedRating);
        }

        return predictions.entrySet().stream()
                .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                .limit(topN)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new));
    }

    @Override
    public String getAlgorithmName() { return "User-Based Collaborative Filtering"; }

    private RecommendationResult predictRatingsWithSupport(List<Rating> targetUserRatings, Map<Long, Double> similarUsers, Map<Long, List<Rating>> neighborRatingsMap, int topN) {
        Set<Long> ratedMovies = new HashSet<>();
        double targetUserMean = 0.0;
        if (!targetUserRatings.isEmpty()) {
            double sum = 0.0;
            for (Rating rating : targetUserRatings) { ratedMovies.add(rating.getMovieId()); sum += rating.getRating(); }
            targetUserMean = sum / targetUserRatings.size();
        } else { targetUserMean = 2.5; }

        Map<Long, Double> neighborMeanCache = new HashMap<>();
        for (Long neighborUserId : similarUsers.keySet()) {
            List<Rating> neighborRatings = neighborRatingsMap.get(neighborUserId);
            if (neighborRatings == null || neighborRatings.isEmpty()) { neighborMeanCache.put(neighborUserId, 2.5); continue; }
            double sum = 0.0;
            for (Rating r : neighborRatings) sum += r.getRating();
            neighborMeanCache.put(neighborUserId, sum / neighborRatings.size());
        }

        Map<Long, Double> numeratorMap = new HashMap<>();
        Map<Long, Double> similaritySumMap = new HashMap<>();
        Map<Long, Integer> moviePopularityMap = new HashMap<>();

        for (Map.Entry<Long, Double> entry : similarUsers.entrySet()) {
            Long neighborUserId = entry.getKey();
            Double similarity = entry.getValue();
            List<Rating> neighborRatings = neighborRatingsMap.get(neighborUserId);
            if (neighborRatings == null || neighborRatings.isEmpty()) continue;
            Double neighborMean = neighborMeanCache.getOrDefault(neighborUserId, 2.5);
            for (Rating rating : neighborRatings) {
                Long movieId = rating.getMovieId();
                if (ratedMovies.contains(movieId)) continue;
                double deviation = rating.getRating() - neighborMean;
                numeratorMap.merge(movieId, similarity * deviation, Double::sum);
                similaritySumMap.merge(movieId, Math.abs(similarity), Double::sum);
                moviePopularityMap.merge(movieId, 1, Integer::sum);
            }
        }

        Map<Long, Double> predictions = new HashMap<>();
        Map<Long, Integer> supportCounts = new HashMap<>();
        for (Map.Entry<Long, Double> entry : numeratorMap.entrySet()) {
            Long movieId = entry.getKey();
            Double simSum = similaritySumMap.get(movieId);
            if (simSum == null || simSum <= 1e-9) continue;
            int supportCount = moviePopularityMap.getOrDefault(movieId, 0);
            if (supportCount < 2) continue;
            double predictedRating = targetUserMean + entry.getValue() / simSum;
            if (predictedRating < 1.0) predictedRating = 1.0;
            else if (predictedRating > 5.0) predictedRating = 5.0;
            predictions.put(movieId, predictedRating);
            supportCounts.put(movieId, supportCount);
        }

        List<Long> topMovieIds = predictions.entrySet().stream()
            .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
            .limit(topN).map(Map.Entry::getKey).collect(Collectors.toList());

        Map<Long, Double> topScores = new LinkedHashMap<>();
        Map<Long, Integer> topSupportCounts = new HashMap<>();
        for (Long movieId : topMovieIds) {
            topScores.put(movieId, predictions.get(movieId));
            topSupportCounts.put(movieId, supportCounts.get(movieId));
        }
        RecommendationResult result = new RecommendationResult(topScores);
        result.setCfSupportCounts(topSupportCounts);
        return result;
    }
}
