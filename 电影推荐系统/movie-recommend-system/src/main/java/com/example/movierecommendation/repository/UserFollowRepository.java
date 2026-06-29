package com.example.movierecommendation.repository;

import com.example.movierecommendation.model.UserFollow;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface UserFollowRepository extends JpaRepository<UserFollow, Long> {
    boolean existsByFollowerIdAndFolloweeId(Long followerId, Long followeeId);
    void deleteByFollowerIdAndFolloweeId(Long followerId, Long followeeId);
    List<UserFollow> findByFollowerId(Long followerId);
    List<UserFollow> findByFolloweeId(Long followeeId);
    long countByFolloweeId(Long followeeId);
    long countByFollowerId(Long followerId);
}
