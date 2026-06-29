package com.example.movierecommendation.admin.mapper;

import com.example.movierecommendation.admin.entity.Comment;
import org.apache.ibatis.annotations.*;
import java.util.List;
import java.util.Map;

@Mapper
public interface CommentMapper {

    @Insert("INSERT INTO movie_comment (user_id, movie_id, content, created_at, updated_at) " +
            "VALUES (#{userId}, #{movieId}, #{content}, #{createTime}, #{updateTime})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Comment comment);

    @Delete("DELETE FROM movie_comment WHERE id = #{id}")
    int deleteById(@Param("id") Long id);

    @Delete("DELETE FROM movie_comment WHERE user_id = #{userId} AND movie_id = #{movieId}")
    int deleteByUserIdAndMovieId(@Param("userId") Long userId, @Param("movieId") Integer movieId);

    @Update("UPDATE movie_comment SET content = #{content}, updated_at = #{updateTime} WHERE id = #{id}")
    int update(Comment comment);

    @Select("SELECT id, user_id, movie_id, content, created_at as createTime, COALESCE(updated_at, created_at) as updateTime FROM movie_comment WHERE id = #{id}")
    Comment selectById(@Param("id") Long id);

    @Select("SELECT id, user_id, movie_id, content, created_at as createTime, COALESCE(updated_at, created_at) as updateTime FROM movie_comment WHERE user_id = #{userId} ORDER BY created_at DESC")
    List<Comment> selectByUserId(@Param("userId") Long userId);

    @Select("SELECT id, user_id, movie_id, content, created_at as createTime, COALESCE(updated_at, created_at) as updateTime FROM movie_comment WHERE movie_id = #{movieId} ORDER BY created_at DESC")
    List<Comment> selectByMovieId(@Param("movieId") Integer movieId);

    @Select("SELECT c.id, c.user_id, c.movie_id, c.content, c.created_at as createTime, COALESCE(c.updated_at, c.created_at) as updateTime FROM movie_comment c JOIN movie m ON c.movie_id = m.movieId WHERE m.title LIKE CONCAT('%', #{movieTitle}, '%') ORDER BY c.created_at DESC")
    List<Comment> selectByMovieTitle(@Param("movieTitle") String movieTitle);

    @Select("SELECT COUNT(*) FROM movie_comment WHERE user_id = #{userId} AND movie_id = #{movieId}")
    int countByUserIdAndMovieId(@Param("userId") Long userId, @Param("movieId") Integer movieId);

    @Select("SELECT id, user_id, movie_id, content, created_at as createTime, COALESCE(updated_at, created_at) as updateTime FROM movie_comment WHERE user_id = #{userId} AND movie_id = #{movieId}")
    Comment selectByUserIdAndMovieId(@Param("userId") Long userId, @Param("movieId") Integer movieId);

    @Select("SELECT COUNT(*) as comment_count FROM movie_comment WHERE movie_id = #{movieId}")
    Map<String, Object> getMovieCommentStats(@Param("movieId") Integer movieId);

    @Select("SELECT COUNT(*) as comment_count FROM movie_comment WHERE user_id = #{userId}")
    Map<String, Object> getUserCommentStats(@Param("userId") Long userId);

    @Select("SELECT id, user_id, movie_id, content, created_at as createTime, COALESCE(updated_at, created_at) as updateTime FROM movie_comment WHERE movie_id = #{movieId} ORDER BY created_at DESC LIMIT #{limit} OFFSET #{offset}")
    List<Comment> selectByMovieIdWithPagination(@Param("movieId") Integer movieId, @Param("limit") int limit, @Param("offset") int offset);

    @Select("SELECT id, user_id, movie_id, content, created_at as createTime, COALESCE(updated_at, created_at) as updateTime FROM movie_comment WHERE content LIKE CONCAT('%', #{keyword}, '%') ORDER BY created_at DESC")
    List<Comment> searchComments(@Param("keyword") String keyword);

    @Select("SELECT COUNT(*) as total_comments FROM movie_comment")
    Map<String, Object> getTotalCommentStats();

    @Select("SELECT COUNT(DISTINCT user_id) as active_users FROM movie_comment")
    Map<String, Object> getActiveUserCount();

    @Select("SELECT COUNT(DISTINCT movie_id) as commented_movies FROM movie_comment")
    Map<String, Object> getCommentedMovieCount();

    @Select("SELECT id, user_id, movie_id, content, created_at as createTime, COALESCE(updated_at, created_at) as updateTime FROM movie_comment WHERE created_at >= DATE_SUB(NOW(), INTERVAL 7 DAY) ORDER BY created_at DESC")
    List<Comment> selectRecentCommentsLast7Days();
}
