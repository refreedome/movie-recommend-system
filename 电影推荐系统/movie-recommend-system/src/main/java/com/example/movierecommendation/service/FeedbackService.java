package com.example.movierecommendation.service;

import com.example.movierecommendation.model.UserBehavior;

public interface FeedbackService {
    UserBehavior saveFeedback(Long userId, Long movieId, String behaviorType);
    void updateFeedback(Long userId, Long movieId, String behaviorType);
    void deleteFeedback(Long userId, Long movieId);
}