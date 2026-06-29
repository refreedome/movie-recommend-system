package com.example.movierecommendation.repository;

import com.example.movierecommendation.model.AiChatHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AiChatHistoryRepository extends JpaRepository<AiChatHistory, Long> {
    List<AiChatHistory> findByUserIdOrderByCreateTimeDesc(Long userId);
}
