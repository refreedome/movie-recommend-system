package com.example.movierecommendation.service;

import com.example.movierecommendation.dto.AiChatResponse;

import java.util.Map;

public interface AiService {
    AiChatResponse chat(Long userId, String message);
    Map<String, Object> scoreReview(String reviewText);
}
