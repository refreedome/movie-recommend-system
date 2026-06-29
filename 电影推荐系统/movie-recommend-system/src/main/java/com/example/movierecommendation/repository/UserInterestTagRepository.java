package com.example.movierecommendation.repository;

import com.example.movierecommendation.model.UserInterestTag;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface UserInterestTagRepository extends JpaRepository<UserInterestTag, Long> {
    List<UserInterestTag> findByUserId(Long userId);
    @Modifying @Transactional void deleteByUserIdAndTagName(Long userId, String tagName);
    @Modifying @Transactional void deleteByUserId(Long userId);
}