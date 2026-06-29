package com.example.movierecommendation.admin.mapper;

import com.example.movierecommendation.admin.entity.Movie;
import org.apache.ibatis.annotations.*;
import java.util.List;
import java.util.Map;

@Mapper
public interface MovieMapper {

    @Select("SELECT m.movieId, m.title, m.genres, COALESCE(AVG(r.rating), 0) as averageRating, COUNT(r.rating) as ratingCount FROM movie m LEFT JOIN rating r ON m.movieId = r.movie_id GROUP BY m.movieId ORDER BY m.movieId")
    List<Movie> findAll();

    @Select("SELECT m.movieId, m.title, m.genres, COALESCE(AVG(r.rating), 0) as averageRating, COUNT(r.rating) as ratingCount FROM movie m LEFT JOIN rating r ON m.movieId = r.movie_id WHERE m.movieId = #{id} GROUP BY m.movieId LIMIT 1")
    Movie findById(Long id);

    @Select("SELECT m.movieId, m.title, m.genres FROM movie m JOIN rating r ON m.movieId = r.movie_id GROUP BY m.movieId ORDER BY AVG(r.rating) DESC LIMIT 10")
    List<Movie> findTopMovies();

    @Select("SELECT genres, COUNT(*) AS total FROM movie GROUP BY genres")
    List<Map<String, Object>> genreStats();

    @Select("SELECT SUBSTRING_INDEX(SUBSTRING_INDEX(m.genres, '|', n.n), '|', -1) as genre, COUNT(DISTINCT m.movieId) as movie_count, COUNT(DISTINCT r.user_id) as user_count, AVG(r.rating) as avg_rating, COUNT(r.id) as rating_count FROM movie m LEFT JOIN rating r ON m.movieId = r.movie_id INNER JOIN (SELECT 1 as n UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9 UNION ALL SELECT 10) n ON n.n <= 1 + (LENGTH(m.genres) - LENGTH(REPLACE(m.genres, '|', ''))) WHERE m.genres IS NOT NULL AND m.genres != '' GROUP BY genre ORDER BY movie_count DESC")
    List<Map<String, Object>> genreHeatmapData();

    @Select("SELECT COUNT(*) FROM movie")
    Integer getTotalMovieCount();

    @Select("SELECT COUNT(*) FROM rating")
    Integer getTotalRatingCount();

    @Select("SELECT AVG(rating) FROM rating")
    Double getGlobalAverageRating();

    @Insert("INSERT INTO movie(movieId, title, genres) VALUES(#{movieId}, #{title}, #{genres})")
    void insert(Movie movie);

    @Update("UPDATE movie SET title=#{title}, genres=#{genres} WHERE movieId=#{movieId}")
    void update(Movie movie);

    @Delete("DELETE FROM movie WHERE movieId = #{id}")
    void delete(Long id);

    @Select("SELECT m.movieId, m.title, m.genres, COALESCE(AVG(r.rating), 0) as averageRating, COUNT(r.rating) as ratingCount FROM movie m LEFT JOIN rating r ON m.movieId = r.movie_id GROUP BY m.movieId ORDER BY ratingCount DESC, averageRating DESC LIMIT #{limit}")
    List<Movie> findPopularMovies(@Param("limit") int limit);

    @Select("SELECT COUNT(*) FROM movie")
    int count();

    default int countAll() { return count(); }

    @Select("SELECT COALESCE(MAX(movieId), 0) + 1 FROM movie")
    Long nextMovieId();

    @Select("SELECT AVG(rating) FROM rating WHERE movie_id = #{movieId}")
    Double getMovieAverageRating(@Param("movieId") Long movieId);

    @Select("<script>SELECT m.movieId, m.title, m.genres, COALESCE(AVG(r.rating), 0) as averageRating, COUNT(r.rating) as ratingCount FROM movie m LEFT JOIN rating r ON m.movieId = r.movie_id WHERE m.movieId IN <foreach collection='movieIds' item='id' open='(' separator=',' close=')'>#{id}</foreach> GROUP BY m.movieId</script>")
    List<Movie> findByIds(@Param("movieIds") List<Long> movieIds);
}
