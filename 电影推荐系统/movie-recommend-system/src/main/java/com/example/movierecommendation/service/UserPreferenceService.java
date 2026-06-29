package com.example.movierecommendation.service;

import com.example.movierecommendation.model.UserPreference;
import com.example.movierecommendation.model.UserInterestTag;

import java.util.List;
import java.util.Map;

public interface UserPreferenceService {
    UserPreference getPreferenceByUserId(Long userId);
    UserPreference updatePreference(Long userId, Double cfWeight, Double contentWeight);
    List<UserInterestTag> getInterestTagsByUserId(Long userId);
    UserInterestTag updateInterestTag(Long userId, String tagName, Double weight);
    List<UserInterestTag> batchUpdateInterestTags(Long userId, java.util.List<java.util.Map<String, Object>> tags);
    Map<String, Object> getUserStats(Long userId);
    /** 基于用户行为动态计算并持久化兴趣标签权重 */
    List<UserInterestTag> computeDynamicTagWeights(Long userId);
}