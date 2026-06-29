package com.example.movierecommendation.repository;

import com.example.movierecommendation.model.Rating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface RatingRepository extends JpaRepository<Rating, Long> {
    List<Rating> findByUserId(Long userId);
    List<Rating> findByMovieId(Long movieId);
    Rating findByUserIdAndMovieId(Long userId, Long movieId);

    @Query("SELECT AVG(r.rating) FROM Rating r WHERE r.movieId = :movieId")
    Double getAverageRating(@Param("movieId") Long movieId);

    @Query("SELECT COUNT(r) FROM Rating r WHERE r.movieId = :movieId")
    Integer getRatingCount(@Param("movieId") Long movieId);

    @Query("SELECT r.movieId, AVG(r.rating), COUNT(r) FROM Rating r GROUP BY r.movieId")
    List<Object[]> getMovieRatingStats();

    @Query(value = "SELECT COUNT(*) FROM ratings", nativeQuery = true)
    long countFast();
}