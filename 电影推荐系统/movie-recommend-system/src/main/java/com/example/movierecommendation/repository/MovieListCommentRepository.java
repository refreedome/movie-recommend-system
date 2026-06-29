package com.example.movierecommendation.repository;

import com.example.movierecommendation.model.MovieListComment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MovieListCommentRepository extends JpaRepository<MovieListComment, Long> {
    List<MovieListComment> findByListIdOrderByCreatedAtDesc(Long listId);
}

