package com.example.movierecommendation.service;

import com.example.movierecommendation.model.Achievement;
import java.util.List;
import java.util.Map;

public interface AchievementService {
    void initAchievements();
    void checkAndUnlock(Long userId);
    List<Map<String, Object>> getUserAchievements(Long userId);
    List<Map<String, Object>> getAllAchievements(Long userId);
    List<Achievement> findAll();
}
