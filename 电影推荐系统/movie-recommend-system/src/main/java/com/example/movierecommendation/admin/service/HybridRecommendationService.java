package com.example.movierecommendation.admin.service;

import com.example.movierecommendation.admin.entity.Movie;
import com.example.movierecommendation.admin.entity.Rating;
import com.example.movierecommendation.admin.mapper.MovieMapper;
import com.example.movierecommendation.admin.mapper.RatingMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
public class HybridRecommendationService {

    private static final Logger log = LoggerFactory.getLogger(HybridRecommendationService.class);

    private static final int POOL_MULTIPLIER = 3;
    private static final int MIN_POOL_SIZE = 50;
    private static final int COLD_START_THRESHOLD = 5;
    private static final long CACHE_MINUTES = 30L;
    private static final String CACHE_VERSION = "v7";
    private static final double DEFAULT_ALPHA = 0.5;
    private static final double CF_SMOOTHING_FACTOR = 2.0;
    private static final double CB_TARGET_FEATURE_COUNT = 3.0;
    private static final double NOVELTY_PENALTY_WEIGHT = 0.15;

    @Autowired
    private UserBasedCFService userBasedCFService;

    @Autowired
    private ContentBasedService contentBasedService;

    @Autowired
    private AlgorithmConfigService configService;

    @Autowired
    private RatingMapper ratingMapper;

    @Autowired
    private MovieMapper movieMapper;

    // 简单内存缓存，替代Redis
    private final Map<String, CacheEntry<List<Movie>>> localCache = new ConcurrentHashMap<>();

    private static class CacheEntry<T> {
        final T data;
        final long expireTime;
        CacheEntry(T data, long expireTime) {
            this.data = data;
            this.expireTime = expireTime;
        }
        boolean isExpired() { return System.currentTimeMillis() > expireTime; }
    }

    public List<Movie> getHybridRecommendations(Long userId, int topN, String userGroup) {
        if (userId == null || topN <= 0) return Collections.emptyList();
        double alpha = clampAlpha(configService.getAlphaValue(userGroup));
        String cacheKey = buildCacheKey(userId, topN, userGroup, alpha);
        List<Movie> cached = getCache(cacheKey);
        if (cached != null) return cached;

        List<Rating> userRatings = Optional.ofNullable(ratingMapper.findByUserId(userId)).orElse(Collections.emptyList());
        if (userRatings.size() < COLD_START_THRESHOLD) {
            List<Movie> result = handleColdStart(topN, userRatings);
            saveCache(cacheKey, result);
            return result;
        }

        List<Movie> result;
        if (alpha >= 1.0) {
            result = getPureCFRecommendations(userId, topN, userRatings);
        } else if (alpha <= 0.0) {
            result = getPureCBRecommendations(userId, topN, userRatings);
        } else {
            result = getFusedRecommendations(userId, topN, userRatings, alpha);
        }
        saveCache(cacheKey, result);
        return result;
    }

    public List<Movie> getHybridRecommendationsWithRatings(Long userId, int topN, String userGroup, List<Rating> userRatings) {
        if (userId == null || topN <= 0) return Collections.emptyList();
        double alpha = clampAlpha(configService.getAlphaValue(userGroup));
        if (userRatings == null) userRatings = Collections.emptyList();
        if (userRatings.size() < COLD_START_THRESHOLD) return handleColdStart(topN, userRatings);
        if (alpha >= 1.0) {
            Map<Long, Double> cfScores = Optional.ofNullable(userBasedCFService.recommendWithRatings(userId, topN * POOL_MULTIPLIER, userRatings)).orElse(Collections.emptyMap());
            return buildMovieResult(cfScores, userRatings, topN);
        }
        if (alpha <= 0.0) {
            Map<Long, Double> cbScores = Optional.ofNullable(contentBasedService.recommendWithRatings(userId, topN * POOL_MULTIPLIER, userRatings)).orElse(Collections.emptyMap());
            return buildMovieResult(cbScores, userRatings, topN);
        }
        return getFusedRecommendationsWithRatings(userId, topN, userRatings, alpha);
    }

    private List<Movie> getFusedRecommendationsWithRatings(Long userId, int topN, List<Rating> userRatings, double alpha) {
        int poolSize = Math.max(topN * POOL_MULTIPLIER, MIN_POOL_SIZE);
        RecommendationResult cfResult = userBasedCFService.recommendWithRatingsAndSupport(userId, poolSize, userRatings);
        Map<Long, Double> cfScores = cfResult.getScores();
        Map<Long, Integer> cfSupportCount = cfResult.getCfSupportCounts();
        RecommendationResult cbResult = contentBasedService.recommendWithRatingsAndFeatures(userId, poolSize, userRatings);
        Map<Long, Double> cbScores = cbResult.getScores();
        Map<Long, Integer> cbFeatureCount = cbResult.getCbFeatureCounts();
        if (cfScores.isEmpty() && cbScores.isEmpty()) return handleColdStart(topN, userRatings);

        Set<Long> allCandidateIds = new HashSet<>();
        allCandidateIds.addAll(cfScores.keySet());
        allCandidateIds.addAll(cbScores.keySet());
        Map<Long, Movie> movieCacheMap = batchLoadMovies(allCandidateIds, userRatings);
        Map<Long, Double> normalizedCF = normalize(cfScores);
        Map<Long, Double> normalizedCB = normalize(cbScores);
        Map<Long, Double> hybridScores = mergeScoresWithRankFusion(
                normalizedCF, normalizedCB, alpha,
                cfSupportCount != null ? cfSupportCount : new HashMap<>(),
                cbFeatureCount != null ? cbFeatureCount : new HashMap<>());
        if (hybridScores.isEmpty()) return handleColdStart(topN, userRatings);
        return buildMovieResultWithCache(hybridScores, userRatings, topN, movieCacheMap);
    }

    private List<Movie> getFusedRecommendations(Long userId, int topN, List<Rating> userRatings, double alpha) {
        return getFusedRecommendationsWithRatings(userId, topN, userRatings, alpha);
    }

    private List<Movie> getPureCFRecommendations(Long userId, int topN, List<Rating> userRatings) {
        RecommendationResult cfResult = userBasedCFService.recommendWithRatingsAndSupport(userId, topN * POOL_MULTIPLIER, userRatings);
        Map<Long, Double> cfScores = cfResult.getScores();
        if (cfScores.isEmpty()) return handleColdStart(topN, userRatings);
        return buildMovieResult(cfScores, userRatings, topN);
    }

    private List<Movie> getPureCBRecommendations(Long userId, int topN, List<Rating> userRatings) {
        Map<Long, Double> cbScores = Optional.ofNullable(contentBasedService.recommend(userId, topN * POOL_MULTIPLIER)).orElse(Collections.emptyMap());
        if (cbScores.isEmpty()) return handleColdStart(topN, userRatings);
        return buildMovieResult(cbScores, userRatings, topN);
    }

    private List<Movie> handleColdStart(int topN, List<Rating> userRatings) {
        List<Movie> popularMovies = Optional.ofNullable(movieMapper.findPopularMovies(Math.max(topN * 3, 30))).orElse(Collections.emptyList());
        if (popularMovies.isEmpty()) return Collections.emptyList();
        Set<Long> ratedMovieIds = userRatings.stream().map(Rating::getMovieId).collect(Collectors.toSet());
        return popularMovies.stream()
                .filter(movie -> !ratedMovieIds.contains(movie.getMovieId()))
                .sorted((m1, m2) -> Double.compare(calculateColdStartScore(m2), calculateColdStartScore(m1)))
                .limit(topN).collect(Collectors.toList());
    }

    private double calculateColdStartScore(Movie movie) {
        Double avgRating = movie.getAverageRating();
        Integer ratingCount = movie.getRatingCount();
        if (avgRating == null || avgRating <= 0) avgRating = 0.0;
        if (ratingCount == null || ratingCount < 0) ratingCount = 0;
        double weightedScore = avgRating * Math.log(1 + ratingCount);
        return Double.isNaN(weightedScore) || Double.isInfinite(weightedScore) ? 0.0 : weightedScore;
    }

    private Map<Long, Double> normalize(Map<Long, Double> scoreMap) {
        if (scoreMap == null || scoreMap.isEmpty()) return Collections.emptyMap();
        double min = Double.MAX_VALUE, max = -Double.MAX_VALUE;
        for (Double value : scoreMap.values()) {
            if (value == null) continue;
            if (value < min) min = value;
            if (value > max) max = value;
        }
        if (min == Double.MAX_VALUE) return Collections.emptyMap();
        double range = max - min;
        Map<Long, Double> normalizedMap = new HashMap<>(scoreMap.size());
        for (Map.Entry<Long, Double> entry : scoreMap.entrySet()) {
            Double value = entry.getValue();
            if (value == null) continue;
            normalizedMap.put(entry.getKey(), range > 1e-12 ? (value - min) / range : 0.5);
        }
        return normalizedMap;
    }

    private Map<Long, Double> mergeScoresWithRankFusion(Map<Long, Double> cf, Map<Long, Double> cb, double alpha, Map<Long, Integer> cfSupportCount, Map<Long, Integer> cbFeatureCount) {
        Set<Long> allMovieIds = new HashSet<>();
        allMovieIds.addAll(cf.keySet());
        allMovieIds.addAll(cb.keySet());
        if (allMovieIds.isEmpty()) return Collections.emptyMap();
        Map<Long, Integer> cfRankMap = computeRankMap(cf);
        Map<Long, Integer> cbRankMap = computeRankMap(cb);
        int maxRank = allMovieIds.size();
        Map<Long, Double> merged = new HashMap<>();
        for (Long movieId : allMovieIds) {
            int cfRank = cfRankMap.getOrDefault(movieId, maxRank + 1);
            int cbRank = cbRankMap.getOrDefault(movieId, maxRank + 1);
            double cfRankScore = cfRank > 0 ? 1.0 / cfRank : 0.0;
            double cbRankScore = cbRank > 0 ? 1.0 / cbRank : 0.0;
            double confidenceCF = calculateCFConfidence(cfSupportCount.getOrDefault(movieId, 0));
            double confidenceCB = calculateCBConfidence(cbFeatureCount.getOrDefault(movieId, 0));
            double weightedCF = cfRankScore * confidenceCF;
            double weightedCB = cbRankScore * confidenceCB;
            double finalScore = alpha * weightedCF + (1 - alpha) * weightedCB;
            if (finalScore > 1e-12) merged.put(movieId, finalScore);
        }
        return merged;
    }

    private Map<Long, Integer> computeRankMap(Map<Long, Double> scoreMap) {
        if (scoreMap == null || scoreMap.isEmpty()) return Collections.emptyMap();
        List<Map.Entry<Long, Double>> sortedEntries = scoreMap.entrySet().stream().sorted(Map.Entry.<Long, Double>comparingByValue().reversed()).collect(Collectors.toList());
        Map<Long, Integer> rankMap = new HashMap<>();
        for (int i = 0; i < sortedEntries.size(); i++) rankMap.put(sortedEntries.get(i).getKey(), i + 1);
        return rankMap;
    }

    private double calculateCFConfidence(int supportCount) { return supportCount <= 0 ? 0.0 : supportCount / (supportCount + CF_SMOOTHING_FACTOR); }
    private double calculateCBConfidence(int featureCount) { return featureCount <= 0 ? 0.0 : Math.min(featureCount / CB_TARGET_FEATURE_COUNT, 1.0); }

    private Map<Long, Movie> batchLoadMovies(Set<Long> movieIds, List<Rating> userRatings) {
        if (movieIds == null || movieIds.isEmpty()) return Collections.emptyMap();
        Set<Long> ratedMovieIds = userRatings.stream().map(Rating::getMovieId).collect(Collectors.toSet());
        List<Long> candidateIds = movieIds.stream().filter(id -> !ratedMovieIds.contains(id)).collect(Collectors.toList());
        if (candidateIds.isEmpty()) return Collections.emptyMap();
        List<Movie> movies = Optional.ofNullable(movieMapper.findByIds(candidateIds)).orElse(Collections.emptyList());
        return movies.stream().collect(Collectors.toMap(Movie::getMovieId, movie -> movie, (a, b) -> a));
    }

    private List<Movie> buildMovieResultWithCache(Map<Long, Double> scoreMap, List<Rating> userRatings, int topN, Map<Long, Movie> movieCacheMap) {
        if (scoreMap == null || scoreMap.isEmpty()) return Collections.emptyList();
        Set<Long> ratedMovieIds = userRatings.stream().map(Rating::getMovieId).collect(Collectors.toSet());
        final int totalMoviesCount = movieMapper.countAll();
        final int effectiveTotalMovies = totalMoviesCount > 0 ? totalMoviesCount : 1000;

        List<Map.Entry<Long, Double>> scoredEntries = scoreMap.entrySet().stream()
                .filter(entry -> !ratedMovieIds.contains(entry.getKey()))
                .map(entry -> {
                    Movie movie = movieCacheMap.get(entry.getKey());
                    int popularity = (movie != null && movie.getRatingCount() != null) ? movie.getRatingCount() : 0;
                    double noveltyPenalty = calculateNoveltyPenalty(popularity, effectiveTotalMovies);
                    double adjustedScore = entry.getValue() * (1 - NOVELTY_PENALTY_WEIGHT * noveltyPenalty);
                    return new AbstractMap.SimpleEntry<>(entry.getKey(), adjustedScore);
                })
                .sorted(Map.Entry.<Long, Double>comparingByValue().reversed()).limit(topN).collect(Collectors.toList());

        if (scoredEntries.isEmpty()) return Collections.emptyList();
        List<Movie> result = new ArrayList<>(scoredEntries.size());
        for (Map.Entry<Long, Double> entry : scoredEntries) {
            Movie movie = movieCacheMap.get(entry.getKey());
            if (movie != null) { movie.setRecommendScore(entry.getValue()); result.add(movie); }
        }
        return result;
    }

    private List<Movie> buildMovieResult(Map<Long, Double> scoreMap, List<Rating> userRatings, int topN) {
        if (scoreMap == null || scoreMap.isEmpty()) return Collections.emptyList();
        Set<Long> ratedMovieIds = userRatings.stream().map(Rating::getMovieId).collect(Collectors.toSet());
        final int totalMoviesCount = movieMapper.countAll();
        final int effectiveTotalMovies = totalMoviesCount > 0 ? totalMoviesCount : 1000;
        Map<Long, Integer> moviePopularityMap = getMoviePopularityMap(scoreMap.keySet());

        List<Map.Entry<Long, Double>> scoredEntries = scoreMap.entrySet().stream()
                .filter(entry -> !ratedMovieIds.contains(entry.getKey()))
                .map(entry -> {
                    int popularity = moviePopularityMap.getOrDefault(entry.getKey(), 0);
                    double adjustedScore = entry.getValue() * (1 - NOVELTY_PENALTY_WEIGHT * calculateNoveltyPenalty(popularity, effectiveTotalMovies));
                    return new AbstractMap.SimpleEntry<>(entry.getKey(), adjustedScore);
                })
                .sorted(Map.Entry.<Long, Double>comparingByValue().reversed()).limit(topN).collect(Collectors.toList());

        if (scoredEntries.isEmpty()) return Collections.emptyList();
        List<Long> topMovieIds = scoredEntries.stream().map(Map.Entry::getKey).collect(Collectors.toList());
        List<Movie> movies = Optional.ofNullable(movieMapper.findByIds(topMovieIds)).orElse(Collections.emptyList());
        Map<Long, Movie> movieMap = movies.stream().collect(Collectors.toMap(Movie::getMovieId, movie -> movie, (a, b) -> a));
        Map<Long, Double> adjustedScoreMap = scoredEntries.stream().collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a));
        List<Movie> result = new ArrayList<>(topMovieIds.size());
        for (Long movieId : topMovieIds) {
            Movie movie = movieMap.get(movieId);
            if (movie != null) { movie.setRecommendScore(adjustedScoreMap.getOrDefault(movieId, 0.0)); result.add(movie); }
        }
        return result;
    }

    private double calculateNoveltyPenalty(int popularity, int totalMovies) {
        if (popularity <= 0 || totalMovies <= 1) return 0.0;
        double logPopularity = Math.log(popularity);
        double logTotalMovies = Math.log(totalMovies);
        if (logTotalMovies < 1e-12) return 0.0;
        return Math.max(0.0, Math.min(1.0, logPopularity / logTotalMovies));
    }

    private Map<Long, Integer> getMoviePopularityMap(Set<Long> movieIds) {
        Map<Long, Integer> popularityMap = new HashMap<>();
        if (movieIds == null || movieIds.isEmpty()) return popularityMap;
        List<Movie> movies = Optional.ofNullable(movieMapper.findByIds(new ArrayList<>(movieIds))).orElse(Collections.emptyList());
        for (Movie movie : movies) {
            Integer ratingCount = movie.getRatingCount();
            popularityMap.put(movie.getMovieId(), ratingCount != null ? ratingCount : 0);
        }
        return popularityMap;
    }

    private List<Movie> getCache(String cacheKey) {
        CacheEntry<List<Movie>> entry = localCache.get(cacheKey);
        if (entry != null && !entry.isExpired()) {
            return entry.data;
        }
        if (entry != null) {
            localCache.remove(cacheKey);
        }
        return null;
    }

    private void saveCache(String cacheKey, List<Movie> result) {
        if (result == null) return;
        long expireTime = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(CACHE_MINUTES);
        localCache.put(cacheKey, new CacheEntry<>(result, expireTime));
    }

    private double clampAlpha(Double alpha) {
        if (alpha == null || alpha.isNaN()) return DEFAULT_ALPHA;
        return Math.max(0.0, Math.min(1.0, alpha));
    }

    private String buildCacheKey(Long userId, int topN, String userGroup, double alpha) {
        String group = (userGroup == null || userGroup.isBlank()) ? "default" : userGroup;
        return String.format("recommend:hybrid:%s:%d:%d:%s:%.2f", CACHE_VERSION, userId, topN, group, alpha);
    }

    public Double getCurrentAlpha(String userGroup) { return configService.getAlphaValue(userGroup); }
}
