package com.example.movierecommendation.repository;

import com.example.movierecommendation.model.Movie;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

public interface MovieRepository extends JpaRepository<Movie, Long>, JpaSpecificationExecutor<Movie> {
    Page<Movie> findByTitleContaining(String keyword, Pageable pageable);

    @Query("SELECT m FROM Movie m " +
            "WHERE (:keyword IS NULL OR :keyword = '' OR m.title LIKE %:keyword%) " +
            "AND (:genre IS NULL OR :genre = '' OR m.genres LIKE %:genre%) " +
            "AND (:year IS NULL OR m.releaseDate LIKE CONCAT(:year, '%'))")
    Page<Movie> search(
            @Param("keyword") String keyword,
            @Param("genre") String genre,
            @Param("year") String year,
            Pageable pageable
    );

    @Query("SELECT m FROM Movie m ORDER BY m.ratingCount DESC, m.rating DESC")
    Page<Movie> findHotMovies(Pageable pageable);

    @Query("SELECT m FROM Movie m WHERE m.ratingCount >= :minCount ORDER BY m.rating DESC, m.ratingCount DESC")
    Page<Movie> findTopRatedMovies(@Param("minCount") int minCount, Pageable pageable);

    List<Movie> findByIdIn(List<Long> ids);

    @Query("SELECT m FROM Movie m WHERE m.releaseDate IS NOT NULL ORDER BY m.releaseDate DESC")
    Page<Movie> findLatestMovies(Pageable pageable);

    // 冷门佳片：评分高但评分人数少
    @Query("SELECT m FROM Movie m WHERE m.rating >= 3.5 AND (m.ratingCount IS NULL OR m.ratingCount < 50) ORDER BY m.rating DESC")
    Page<Movie> findHiddenGems(Pageable pageable);

    // 经典电影：2000年以前的高分电影
    @Query("SELECT m FROM Movie m WHERE m.releaseDate IS NOT NULL AND m.releaseDate < '2000' AND m.rating >= 3.0 ORDER BY m.rating DESC")
    Page<Movie> findClassics(Pageable pageable);

    @Modifying
    @Transactional
    @Query("UPDATE Movie m SET m.rating = :rating, m.ratingCount = :ratingCount WHERE m.id = :id")
    int updateRatingStats(@Param("id") Long id, @Param("rating") Double rating, @Param("ratingCount") Integer ratingCount);

    // 搜索建议：按标题前缀匹配，限制返回数量
    @Query("SELECT m FROM Movie m WHERE LOWER(m.title) LIKE LOWER(CONCAT(:prefix, '%')) ORDER BY m.ratingCount DESC")
    List<Movie> findSuggestionsByTitlePrefix(@Param("prefix") String prefix, Pageable pageable);

    // 搜索建议：按标题包含匹配
    @Query("SELECT m FROM Movie m WHERE LOWER(m.title) LIKE LOWER(CONCAT('%', :keyword, '%')) ORDER BY m.ratingCount DESC")
    List<Movie> findSuggestionsByTitleContaining(@Param("keyword") String keyword, Pageable pageable);
}