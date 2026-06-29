package com.example.movierecommendation.repository;

import com.example.movierecommendation.model.SquarePost;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SquarePostRepository extends JpaRepository<SquarePost, Long> {
    Page<SquarePost> findByPostType(String postType, Pageable pageable);
    Page<SquarePost> findAllByOrderByCreatedAtDesc(Pageable pageable);
    List<SquarePost> findByUserIdOrderByCreatedAtDesc(Long userId);
}
