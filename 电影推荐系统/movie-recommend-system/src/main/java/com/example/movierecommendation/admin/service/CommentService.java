package com.example.movierecommendation.admin.service;

import com.example.movierecommendation.admin.entity.Comment;
import com.example.movierecommendation.admin.mapper.CommentMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class CommentService {

    @Autowired
    private CommentMapper commentMapper;

    public boolean addOrUpdateComment(Long userId, Integer movieId, String content) {
        Comment existingComment = commentMapper.selectByUserIdAndMovieId(userId, movieId);
        if (existingComment != null) {
            existingComment.setContent(content);
            existingComment.setUpdateTime(LocalDateTime.now());
            int result = commentMapper.update(existingComment);
            return result > 0;
        } else {
            Comment comment = new Comment(userId, movieId, content);
            comment.setCreateTime(LocalDateTime.now());
            comment.setUpdateTime(LocalDateTime.now());
            int result = commentMapper.insert(comment);
            return result > 0;
        }
    }

    public boolean deleteComment(Long commentId) {
        int result = commentMapper.deleteById(commentId);
        return result > 0;
    }

    public boolean deleteCommentByUserAndMovie(Long userId, Integer movieId) {
        int result = commentMapper.deleteByUserIdAndMovieId(userId, movieId);
        return result > 0;
    }

    public boolean updateComment(Long commentId, String content) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) return false;
        comment.setContent(content);
        comment.setUpdateTime(LocalDateTime.now());
        int result = commentMapper.update(comment);
        return result > 0;
    }

    public Comment getCommentById(Long commentId) {
        return commentMapper.selectById(commentId);
    }

    public List<Comment> getUserComments(Long userId) {
        return commentMapper.selectByUserId(userId);
    }

    public List<Comment> getMovieComments(Integer movieId) {
        return commentMapper.selectByMovieId(movieId);
    }

    public List<Comment> getMovieCommentsByTitle(String movieTitle) {
        return commentMapper.selectByMovieTitle(movieTitle);
    }

    public Comment getUserCommentForMovie(Long userId, Integer movieId) {
        return commentMapper.selectByUserIdAndMovieId(userId, movieId);
    }

    public boolean hasCommented(Long userId, Integer movieId) {
        return commentMapper.countByUserIdAndMovieId(userId, movieId) > 0;
    }

    public Map<String, Object> getMovieCommentStats(Integer movieId) {
        return commentMapper.getMovieCommentStats(movieId);
    }

    public Map<String, Object> getUserCommentStats(Long userId) {
        return commentMapper.getUserCommentStats(userId);
    }

    public List<Comment> getMovieCommentsWithPagination(Integer movieId, int page, int pageSize) {
        int offset = (page - 1) * pageSize;
        return commentMapper.selectByMovieIdWithPagination(movieId, pageSize, offset);
    }

    public List<Comment> searchComments(String keyword) {
        return commentMapper.searchComments(keyword);
    }

    public Map<String, Object> getTotalCommentStats() {
        return commentMapper.getTotalCommentStats();
    }

    public Map<String, Object> getActiveUserCount() {
        return commentMapper.getActiveUserCount();
    }

    public Map<String, Object> getCommentedMovieCount() {
        return commentMapper.getCommentedMovieCount();
    }

    public List<Comment> getRecentCommentsLast7Days() {
        return commentMapper.selectRecentCommentsLast7Days();
    }
}
