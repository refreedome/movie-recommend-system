package com.example.movierecommendation.repository;

import com.example.movierecommendation.model.Achievement;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AchievementRepository extends JpaRepository<Achievement, Long> {
}
