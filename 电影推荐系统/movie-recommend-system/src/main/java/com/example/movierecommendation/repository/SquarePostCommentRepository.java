package com.example.movierecommendation.repository;

import com.example.movierecommendation.model.SquarePostComment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SquarePostCommentRepository extends JpaRepository<SquarePostComment, Long> {
    List<SquarePostComment> findByPostIdOrderByCreatedAtAsc(Long postId);
    long countByPostId(Long postId);
}
