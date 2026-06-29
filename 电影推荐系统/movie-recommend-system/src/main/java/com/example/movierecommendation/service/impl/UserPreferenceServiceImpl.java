package com.example.movierecommendation.service.impl;

import com.example.movierecommendation.model.Movie;
import com.example.movierecommendation.model.MovieComment;
import com.example.movierecommendation.model.UserBehavior;
import com.example.movierecommendation.model.UserPreference;
import com.example.movierecommendation.model.UserInterestTag;
import com.example.movierecommendation.repository.MovieCommentRepository;
import com.example.movierecommendation.repository.MovieRepository;
import com.example.movierecommendation.repository.UserPreferenceRepository;
import com.example.movierecommendation.repository.UserInterestTagRepository;
import com.example.movierecommendation.repository.UserBehaviorRepository;
import com.example.movierecommendation.repository.MovieListRepository;
import com.example.movierecommendation.service.UserPreferenceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class UserPreferenceServiceImpl implements UserPreferenceService {
    
    @Autowired
    private UserPreferenceRepository userPreferenceRepository;
    
    @Autowired
    private UserInterestTagRepository userInterestTagRepository;
    
    @Autowired
    private UserBehaviorRepository userBehaviorRepository;

    @Autowired
    private MovieCommentRepository movieCommentRepository;

    @Autowired
    private MovieListRepository movieListRepository;

    @Autowired
    private MovieRepository movieRepository;
    
    @Override
    public UserPreference getPreferenceByUserId(Long userId) {
        return userPreferenceRepository.findByUserId(userId)
                .orElseGet(() -> {
                    UserPreference pref = new UserPreference();
                    pref.setUserId(userId);
                    pref.setCfWeight(0.5);
                    pref.setContentWeight(0.5);
                    return userPreferenceRepository.save(pref);
                });
    }
    
    @Override
    @Transactional
    public UserPreference updatePreference(Long userId, Double cfWeight, Double contentWeight) {
        UserPreference pref = userPreferenceRepository.findByUserId(userId)
                .orElseGet(() -> {
                    UserPreference p = new UserPreference();
                    p.setUserId(userId);
                    return p;
                });
        pref.setCfWeight(cfWeight);
        pref.setContentWeight(contentWeight);
        return userPreferenceRepository.save(pref);
    }
    
    @Override
    public List<UserInterestTag> getInterestTagsByUserId(Long userId) {
        return userInterestTagRepository.findByUserId(userId);
    }
    
    @Override
    @Transactional
    public UserInterestTag updateInterestTag(Long userId, String tagName, Double weight) {
        List<UserInterestTag> existing = userInterestTagRepository.findByUserId(userId);
        for (UserInterestTag tag : existing) {
            if (tag.getTagName().equals(tagName)) {
                tag.setWeight(weight);
                return userInterestTagRepository.save(tag);
            }
        }
        UserInterestTag newTag = new UserInterestTag();
        newTag.setUserId(userId);
        newTag.setTagName(tagName);
        newTag.setWeight(weight);
        return userInterestTagRepository.save(newTag);
    }
    
    @Override
    @Transactional
    public List<UserInterestTag> batchUpdateInterestTags(Long userId, java.util.List<java.util.Map<String, Object>> tags) {
        // 先删除用户的所有现有标签
        userInterestTagRepository.deleteByUserId(userId);
        
        // 批量创建新的标签
        List<UserInterestTag> newTags = new ArrayList<>();
        for (java.util.Map<String, Object> tagMap : tags) {
            String tagName = (String) tagMap.get("tagName");
            Object weightObj = tagMap.get("weight");
            Double weight = weightObj instanceof Double ? (Double) weightObj
                    : weightObj instanceof Integer ? ((Integer) weightObj).doubleValue()
                    : 0.5;
            
            UserInterestTag newTag = new UserInterestTag();
            newTag.setUserId(userId);
            newTag.setTagName(tagName);
            newTag.setWeight(weight);
            newTags.add(userInterestTagRepository.save(newTag));
        }
        
        return newTags;
    }
    
    @Override
    public Map<String, Object> getUserStats(Long userId) {
        Map<String, Object> stats = new HashMap<>();
        long ratedCount = userBehaviorRepository.countByUserIdAndBehaviorType(userId, "rate");
        long commentCount = movieCommentRepository.countByUserId(userId);
        long listCount = movieListRepository.countByOwnerUserId(userId) + movieListRepository.countByMemberUserId(userId);
        stats.put("ratedCount", ratedCount);
        stats.put("commentCount", commentCount);
        stats.put("listCount", listCount);
        return stats;
    }

    @Override
    @Transactional
    public List<UserInterestTag> computeDynamicTagWeights(Long userId) {
        // 获取用户所有行为
        List<UserBehavior> allBehaviors = userBehaviorRepository.findByUserId(userId);
        // 获取用户评论过的电影
        List<MovieComment> comments = movieCommentRepository.findByUserId(userId);

        // 统计每种电影类型的累积分数
        Map<String, Double> genreScores = new HashMap<>();

        // 收集所有涉及的 movieId（去重）
        Set<Long> movieIds = new HashSet<>();
        for (UserBehavior b : allBehaviors) {
            if (b.getMovieId() != null) movieIds.add(b.getMovieId());
        }
        for (MovieComment c : comments) {
            if (c.getMovieId() != null) movieIds.add(c.getMovieId());
        }

        // 批量加载电影，构建 movieId → Movie 映射
        Map<Long, Movie> movieMap = new HashMap<>();
        if (!movieIds.isEmpty()) {
            List<Movie> movies = movieRepository.findByIdIn(new ArrayList<>(movieIds));
            for (Movie m : movies) {
                movieMap.put(m.getId(), m);
            }
        }

        // 已统计过的 key 用于 view 去重
        Set<String> counted = new HashSet<>();

        for (UserBehavior b : allBehaviors) {
            Movie movie = movieMap.get(b.getMovieId());
            if (movie == null || movie.getGenres() == null) continue;

            String[] genres = movie.getGenres().split("\\|");
            double increment = 0;

            switch (b.getBehaviorType()) {
                case "rate":
                    if (b.getRatingValue() != null) {
                        int r = b.getRatingValue();
                        if (r >= 5) increment = 5.0;
                        else if (r >= 4) increment = 3.0;
                        else if (r >= 3) increment = 1.0;
                        else increment = -1.0;
                    }
                    break;
                case "like":
                    increment = 4.0;
                    break;
                case "dislike":
                    increment = -3.0;
                    break;
                case "view":
                    String viewKey = b.getMovieId() + "_view";
                    if (counted.contains(viewKey)) continue;
                    counted.add(viewKey);
                    increment = 0.5;
                    break;
                default:
                    continue;
            }

            for (String g : genres) {
                String genre = g.trim();
                if (genre.isEmpty()) continue;
                genreScores.put(genre, genreScores.getOrDefault(genre, 0.0) + increment);
            }
        }

        // 评论：每条评论 +3
        for (MovieComment c : comments) {
            Movie movie = movieMap.get(c.getMovieId());
            if (movie == null || movie.getGenres() == null) continue;
            String[] genres = movie.getGenres().split("\\|");
            for (String g : genres) {
                String genre = g.trim();
                if (genre.isEmpty()) continue;
                genreScores.put(genre, genreScores.getOrDefault(genre, 0.0) + 3.0);
            }
        }

        // 归一化：将分数映射到 0~1 区间
        double maxScore = genreScores.values().stream().mapToDouble(Double::doubleValue).max().orElse(1.0);
        double minScore = genreScores.values().stream().mapToDouble(Double::doubleValue).min().orElse(0.0);
        double range = maxScore - minScore;
        if (range == 0) range = 1.0;

        // 先保存旧标签（用户手动添加的、行为分析未覆盖到的类型需要保留）
        List<UserInterestTag> oldTags = userInterestTagRepository.findByUserId(userId);
        Map<String, Double> oldManualWeights = new HashMap<>();
        for (UserInterestTag ot : oldTags) {
            oldManualWeights.put(ot.getTagName(), ot.getWeight() != null ? ot.getWeight() : 0.5);
        }

        // 删除旧标签 → 合并写入：行为分析权重 + 手动补充标签
        userInterestTagRepository.deleteByUserId(userId);
        List<UserInterestTag> newTags = new ArrayList<>();

        // 行为分析得出的动态权重
        for (Map.Entry<String, Double> entry : genreScores.entrySet()) {
            double normalized = (entry.getValue() - minScore) / range;
            if (normalized < 0.05) normalized = 0.05;

            UserInterestTag tag = new UserInterestTag();
            tag.setUserId(userId);
            tag.setTagName(entry.getKey());
            tag.setWeight(Math.round(normalized * 100.0) / 100.0);
            newTags.add(userInterestTagRepository.save(tag));
        }

        // 保留用户手动添加但行为分析未覆盖的标签
        for (Map.Entry<String, Double> entry : oldManualWeights.entrySet()) {
            if (!genreScores.containsKey(entry.getKey())) {
                UserInterestTag tag = new UserInterestTag();
                tag.setUserId(userId);
                tag.setTagName(entry.getKey());
                tag.setWeight(entry.getValue());
                newTags.add(userInterestTagRepository.save(tag));
            }
        }

        return newTags;
    }
}
