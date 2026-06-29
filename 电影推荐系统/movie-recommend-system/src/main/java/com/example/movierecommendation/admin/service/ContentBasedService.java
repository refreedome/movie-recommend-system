package com.example.movierecommendation.admin.service;

import com.example.movierecommendation.admin.entity.Movie;
import com.example.movierecommendation.admin.entity.Rating;
import com.example.movierecommendation.admin.mapper.MovieMapper;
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
public class ContentBasedService implements RecommendationAlgorithm {

    private static final Logger log = LoggerFactory.getLogger(ContentBasedService.class);
    private static final double RATING_WEIGHT_EXP = 1.0;
    private static final double MIN_EFFECTIVE_RATING = 2.5;
    private static final double TIME_DECAY_LAMBDA = 0.015;
    private static final double SMOOTHING_FACTOR = 3.0;
    private static final int MAX_CANDIDATE_POOL = 600;

    @Autowired
    private RatingMapper ratingMapper;
    @Autowired
    private MovieMapper movieMapper;

    @Override
    public Map<Long, Double> recommend(Long userId, int topN) {
        List<Rating> userRatings = ratingMapper.findByUserId(userId);
        if (userRatings == null || userRatings.isEmpty()) {
            return Collections.emptyMap();
        }
        return recommendWithRatings(userId, topN, userRatings);
    }

    public Map<Long, Double> recommendWithRatings(Long userId, int topN, List<Rating> userRatings) {
        RecommendationResult result = recommendWithRatingsAndFeatures(userId, topN, userRatings);
        return result.getScores();
    }

    public RecommendationResult recommendWithRatingsAndFeatures(Long userId, int topN, List<Rating> userRatings) {
        if (userRatings == null || userRatings.isEmpty()) {
            return new RecommendationResult();
        }
        Map<String, Double> userProfile = buildUserProfile(userRatings);
        if (userProfile.isEmpty()) {
            return new RecommendationResult();
        }
        double profileVectorNorm = Math.sqrt(userProfile.values().stream().mapToDouble(w -> w * w).sum());
        Set<Long> ratedMovieIds = userRatings.stream().map(Rating::getMovieId).filter(Objects::nonNull).collect(Collectors.toSet());
        List<Movie> candidates = getCandidateMoviesByProfile(ratedMovieIds, userProfile);
        if (candidates.isEmpty()) {
            return new RecommendationResult();
        }
        List<CandidateScore> scoredCandidates = scoreCandidates(candidates, ratedMovieIds, userProfile, profileVectorNorm);
        if (scoredCandidates.isEmpty()) {
            return new RecommendationResult();
        }
        Map<Long, Double> topScores = new LinkedHashMap<>(topN);
        Map<Long, Integer> topFeatureCounts = new HashMap<>(topN);
        for (CandidateScore cs : scoredCandidates) {
            topScores.put(cs.movieId, cs.similarity);
            topFeatureCounts.put(cs.movieId, cs.matchCount);
        }
        RecommendationResult result = new RecommendationResult(topScores);
        result.setCbFeatureCounts(topFeatureCounts);
        return result;
    }

    private Map<String, Double> buildUserProfile(List<Rating> userRatings) {
        Map<String, Double> genreScoreSum = new HashMap<>();
        Map<String, Integer> genreCount = new HashMap<>();
        LocalDateTime now = LocalDateTime.now();
        Set<Long> movieIds = userRatings.stream().map(Rating::getMovieId).filter(Objects::nonNull).collect(Collectors.toSet());
        if (movieIds.isEmpty()) return Collections.emptyMap();
        List<Movie> movies = movieMapper.findByIds(new ArrayList<>(movieIds));
        Map<Long, Movie> movieMap = movies.stream().filter(m -> m != null && m.getMovieId() != null).collect(Collectors.toMap(Movie::getMovieId, m -> m, (m1, m2) -> m1));
        for (Rating rating : userRatings) {
            Movie movie = movieMap.get(rating.getMovieId());
            if (movie == null || movie.getGenres() == null || movie.getGenres().isBlank()) continue;
            double rawRating = rating.getRating();
            double scoreDiff = rawRating - MIN_EFFECTIVE_RATING;
            if (scoreDiff <= 0) continue;
            double adjustedScore = Math.pow(scoreDiff, RATING_WEIGHT_EXP);
            double timeWeight = calculateTimeWeight(rating.getTimestamp(), now);
            double finalScore = adjustedScore * timeWeight;
            Set<String> genres = parseGenres(movie.getGenres());
            for (String g : genres) {
                genreScoreSum.merge(g, finalScore, Double::sum);
                genreCount.merge(g, 1, Integer::sum);
            }
        }
        if (genreScoreSum.isEmpty()) return Collections.emptyMap();
        Map<String, Double> weightedPrefs = new HashMap<>();
        for (Map.Entry<String, Double> entry : genreScoreSum.entrySet()) {
            String genre = entry.getKey();
            double avgPref = entry.getValue() / genreCount.getOrDefault(genre, 1);
            double confidence = genreCount.get(genre) / (genreCount.get(genre) + SMOOTHING_FACTOR);
            weightedPrefs.put(genre, avgPref * confidence);
        }
        double maxWeight = weightedPrefs.values().stream().mapToDouble(Double::doubleValue).max().orElse(1.0);
        if (maxWeight < 1e-12) maxWeight = 1.0;
        Map<String, Double> profile = new HashMap<>(weightedPrefs.size());
        for (Map.Entry<String, Double> e : weightedPrefs.entrySet()) {
            profile.put(e.getKey(), e.getValue() / maxWeight);
        }
        return profile;
    }

    private List<Movie> getCandidateMoviesByProfile(Set<Long> ratedMovieIds, Map<String, Double> userProfile) {
        List<Movie> pool = movieMapper.findPopularMovies(MAX_CANDIDATE_POOL);
        if (pool == null) return Collections.emptyList();
        return pool.stream().filter(m -> m != null && m.getMovieId() != null && !ratedMovieIds.contains(m.getMovieId())).filter(m -> m.getGenres() != null && !m.getGenres().isBlank()).collect(Collectors.toList());
    }

    private List<CandidateScore> scoreCandidates(List<Movie> candidates, Set<Long> ratedIds, Map<String, Double> userProfile, double profileVectorNorm) {
        if (profileVectorNorm < 1e-12) return Collections.emptyList();
        List<CandidateScore> scored = new ArrayList<>();
        for (Movie movie : candidates) {
            Set<String> movieGenres = parseGenres(movie.getGenres());
            if (Collections.disjoint(movieGenres, userProfile.keySet())) continue;
            double dotProduct = 0.0;
            int matchCount = 0;
            for (String genre : movieGenres) {
                Double w = userProfile.get(genre);
                if (w != null) {
                    dotProduct += w;
                    matchCount++;
                }
            }
            if (dotProduct <= 0) continue;
            double movieVectorNorm = Math.sqrt(movieGenres.size());
            double similarity = dotProduct / (profileVectorNorm * movieVectorNorm);
            if (similarity > 1e-9) {
                scored.add(new CandidateScore(movie.getMovieId(), similarity, matchCount));
            }
        }
        return scored.stream().sorted(Comparator.comparingDouble(CandidateScore::getSimilarity).reversed()).limit(500).collect(Collectors.toList());
    }

    private Set<String> parseGenres(String genresStr) {
        if (genresStr == null || genresStr.isBlank()) return Collections.emptySet();
        return Arrays.stream(genresStr.split("\\|")).map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toCollection(HashSet::new));
    }

    private double calculateTimeWeight(LocalDateTime ratingTime, LocalDateTime now) {
        if (ratingTime == null) return 1.0;
        long days = Duration.between(ratingTime, now).toDays();
        if (days < 0) days = 0;
        return Math.exp(-TIME_DECAY_LAMBDA * days);
    }

    @Override
    public String getAlgorithmName() {
        return "Content-Based Filtering (Optimized)";
    }

    private static class CandidateScore {
        final Long movieId;
        final double similarity;
        final int matchCount;

        CandidateScore(Long movieId, double similarity, int matchCount) {
            this.movieId = movieId;
            this.similarity = similarity;
            this.matchCount = matchCount;
        }

        double getSimilarity() { return similarity; }
    }
}
