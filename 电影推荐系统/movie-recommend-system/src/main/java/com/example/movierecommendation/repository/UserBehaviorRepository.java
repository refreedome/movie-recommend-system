package com.example.movierecommendation.repository;

import com.example.movierecommendation.model.UserBehavior;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UserBehaviorRepository extends JpaRepository<UserBehavior, Long> {
    List<UserBehavior> findByUserId(Long userId);
    List<UserBehavior> findByMovieId(Long movieId);
    List<UserBehavior> findByUserIdAndBehaviorType(Long userId, String behaviorType);
    List<UserBehavior> findByUserIdAndMovieId(Long userId, Long movieId);
    long countByUserIdAndBehaviorType(Long userId, String behaviorType);
    
    @Query("SELECT ub.movieId FROM UserBehavior ub WHERE ub.userId = :userId AND ub.behaviorType = 'rate' GROUP BY ub.movieId")
    List<Long> findRatedMovieIdsByUserId(@Param("userId") Long userId);

    @Query("SELECT ub.movieId FROM UserBehavior ub WHERE ub.userId = :userId AND ub.behaviorType = 'dislike' GROUP BY ub.movieId")
    List<Long> findDislikedMovieIdsByUserId(@Param("userId") Long userId);

    @Query("SELECT MONTH(ub.createdAt), COUNT(ub.id) FROM UserBehavior ub WHERE ub.userId = :userId GROUP BY MONTH(ub.createdAt)")
    List<Object[]> countByMonth(@Param("userId") Long userId);

    @Query("SELECT ub.movieId, COUNT(ub.id) FROM UserBehavior ub WHERE ub.behaviorType = 'square_vote' GROUP BY ub.movieId ORDER BY COUNT(ub.id) DESC")
    List<Object[]> countVotesGroupByMovie();
}