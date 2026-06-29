package com.example.movierecommendation.repository;

import com.example.movierecommendation.model.MovieComment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface MovieCommentRepository extends JpaRepository<MovieComment, Long> {
    List<MovieComment> findByMovieIdOrderByCreatedAtDesc(Long movieId);
    List<MovieComment> findByUserId(Long userId);
    long countByUserId(Long userId);
    Page<MovieComment> findAllByOrderByCreatedAtDesc(Pageable pageable);
    Page<MovieComment> findAllByOrderByLikesDesc(Pageable pageable);

    // 只查询评论关联电影在 movies 表里存在的评论，按点赞数降序，取前20条
    @Query(value = "SELECT mc.* FROM movie_comment mc INNER JOIN movies m ON mc.movie_id = m.id ORDER BY mc.likes DESC LIMIT 20", nativeQuery = true)
    List<MovieComment> findTop20ByLikesDescWithValidMovie();
}
