package com.example.movierecommendation.admin.mapper;

import com.example.movierecommendation.admin.entity.Rating;
import org.apache.ibatis.annotations.*;
import java.util.List;
import java.util.Map;

@Mapper
public interface RatingMapper {

    @Select("SELECT * FROM ratings")
    List<Rating> findAll();

    @Select("SELECT * FROM ratings WHERE user_id = #{userId}")
    List<Rating> findByUserId(Long userId);

    @Select("SELECT * FROM ratings WHERE movie_id = #{movieId}")
    List<Rating> findByMovieId(Long movieId);

    @Insert("INSERT INTO ratings(user_id, movie_id, rating, timestamp) VALUES(#{userId}, #{movieId}, #{rating}, NOW()) ON DUPLICATE KEY UPDATE rating=#{rating}, timestamp=NOW()")
    void insert(Rating rating);

    @Delete("DELETE FROM ratings WHERE user_id=#{userId} AND movie_id=#{movieId}")
    void delete(@Param("userId") Long userId, @Param("movieId") Long movieId);

    @Select("SELECT DISTINCT r2.user_id FROM ratings r1 JOIN ratings r2 ON r1.movie_id = r2.movie_id WHERE r1.user_id = #{userId} AND r2.user_id != #{userId} GROUP BY r2.user_id HAVING COUNT(*) >= 3 ORDER BY COUNT(*) DESC LIMIT 20")
    List<Long> findSimilarUsers(Long userId);

    @Select("SELECT DISTINCT r2.user_id FROM ratings r1 JOIN ratings r2 ON r1.movie_id = r2.movie_id WHERE r1.user_id = #{userId} AND r2.user_id != #{userId} GROUP BY r2.user_id ORDER BY COUNT(*) DESC LIMIT #{limit}")
    List<Long> findCoRatedCandidateUsers(@Param("userId") Long userId, @Param("limit") int limit);

    @Select("SELECT r2.user_id, SUM(1.0 / NULLIF((SELECT COUNT(*) FROM ratings r3 WHERE r3.movie_id = r1.movie_id), 0)) as iuf_score FROM ratings r1 JOIN ratings r2 ON r1.movie_id = r2.movie_id WHERE r1.user_id = #{userId} AND r2.user_id != #{userId} GROUP BY r2.user_id ORDER BY iuf_score DESC LIMIT #{limit}")
    List<Map<String, Object>> findCoRatedCandidateUsersWithIUF(@Param("userId") Long userId, @Param("limit") int limit);

    @Select("<script>SELECT * FROM ratings WHERE user_id = #{userId} AND movie_id IN <foreach item='movieId' collection='movieIds' open='(' separator=',' close=')'>#{movieId}</foreach></script>")
    List<Rating> findByUserIdAndMovieIds(@Param("userId") Long userId, @Param("movieIds") List<Long> movieIds);

    @Select("SELECT COUNT(*) FROM ratings WHERE movie_id = #{movieId}")
    Integer countByMovieId(@Param("movieId") Long movieId);

    @Select("SELECT AVG(rating) as avg_score, COUNT(*) as count FROM ratings WHERE user_id = #{userId}")
    Map<String, Object> getUserRatingStats(Long userId);

    @Select("SELECT m.genres, AVG(r.rating) as avg_rating, COUNT(*) as count FROM ratings r JOIN movies m ON r.movie_id = m.id WHERE r.user_id = #{userId} AND r.rating >= 4.0 GROUP BY m.genres ORDER BY count DESC")
    List<Map<String, Object>> getUserPreferredGenres(Long userId);

    @Update("UPDATE movies SET rating = (SELECT AVG(rating) FROM ratings WHERE movie_id = #{movieId}), rating_count = (SELECT COUNT(*) FROM ratings WHERE movie_id = #{movieId}) WHERE id = #{movieId}")
    void updateMovieStats(Long movieId);

    @Select("SELECT DISTINCT user_id FROM ratings GROUP BY user_id HAVING COUNT(*) >= 5 ORDER BY COUNT(*) DESC LIMIT #{limit}")
    List<Long> findActiveUsers(@Param("limit") int limit);

    @Select("SELECT DISTINCT user_id FROM ratings ORDER BY user_id LIMIT #{limit}")
    List<Long> findAllUsersWithRatings(@Param("limit") int limit);

    @Select("SELECT DISTINCT movie_id FROM ratings WHERE user_id = #{userId} AND rating >= #{minRating}")
    List<Long> findHighRatedMovies(@Param("userId") Long userId, @Param("minRating") Double minRating);

    @Select("SELECT DISTINCT movie_id FROM ratings WHERE rating >= #{minRating} LIMIT 1000")
    List<Long> findAllHighRatedMovies(@Param("minRating") Double minRating);

    @Select("SELECT * FROM ratings WHERE user_id = #{userId} AND timestamp >= #{startTime} ORDER BY timestamp DESC")
    List<Rating> findByUserIdAndTime(@Param("userId") Long userId, @Param("startTime") String startTime);

    @Select("SELECT DISTINCT movie_id FROM ratings WHERE user_id = #{userId} AND rating >= #{minRating} AND timestamp >= #{startTime}")
    List<Long> findHighRatedMoviesByTime(@Param("userId") Long userId, @Param("minRating") Double minRating, @Param("startTime") String startTime);

    @Select("SELECT DISTINCT user_id FROM ratings WHERE timestamp >= #{startTime} GROUP BY user_id HAVING COUNT(*) >= 3 ORDER BY COUNT(*) DESC LIMIT #{limit}")
    List<Long> findActiveUsersByTime(@Param("startTime") String startTime, @Param("limit") int limit);

    @Select("<script>SELECT DISTINCT user_id, movie_id FROM ratings WHERE movie_id IN <foreach item='movieId' collection='movieIds' open='(' separator=',' close=')'>#{movieId}</foreach> ORDER BY user_id LIMIT 500</script>")
    List<Rating> findUsersWhoRatedMovies(@Param("movieIds") List<Long> movieIds);
}
