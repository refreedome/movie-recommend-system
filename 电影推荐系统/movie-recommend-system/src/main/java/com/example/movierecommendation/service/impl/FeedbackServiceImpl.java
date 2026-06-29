package com.example.movierecommendation.service.impl;

import com.example.movierecommendation.model.UserBehavior;
import com.example.movierecommendation.repository.UserBehaviorRepository;
import com.example.movierecommendation.service.FeedbackService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class FeedbackServiceImpl implements FeedbackService {
    
    @Autowired
    private UserBehaviorRepository userBehaviorRepository;
    
    @Override
    public UserBehavior saveFeedback(Long userId, Long movieId, String behaviorType) {
        // 同一用户同一电影同类行为只保留最近一次，避免噪声叠加
        for (UserBehavior old : userBehaviorRepository.findByUserIdAndMovieId(userId, movieId)) {
            if (behaviorType.equals(old.getBehaviorType())) {
                userBehaviorRepository.delete(old);
            }
        }
        UserBehavior behavior = new UserBehavior();
        behavior.setUserId(userId);
        behavior.setMovieId(movieId);
        behavior.setBehaviorType(behaviorType);
        return userBehaviorRepository.save(behavior);
    }
    
    @Override
    public void updateFeedback(Long userId, Long movieId, String behaviorType) {
        // 先删除该用户对该电影的所有旧行为，再保存新行为
        for (UserBehavior old : userBehaviorRepository.findByUserIdAndMovieId(userId, movieId)) {
            if (behaviorType.equals(old.getBehaviorType())) {
                userBehaviorRepository.delete(old);
            }
        }
        UserBehavior behavior = new UserBehavior();
        behavior.setUserId(userId);
        behavior.setMovieId(movieId);
        behavior.setBehaviorType(behaviorType);
        userBehaviorRepository.save(behavior);
    }

    @Override
    public void deleteFeedback(Long userId, Long movieId) {
        for (UserBehavior old : userBehaviorRepository.findByUserIdAndMovieId(userId, movieId)) {
            userBehaviorRepository.delete(old);
        }
    }
}