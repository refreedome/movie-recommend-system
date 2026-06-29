package com.example.movierecommendation.admin.mapper;

import com.example.movierecommendation.admin.entity.Favorite;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface FavoriteMapper {

    @Insert("INSERT INTO favorite (user_id, movie_id, favorite_name, create_time) VALUES (#{userId}, #{movieId}, #{favoriteName}, #{createTime})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Favorite favorite);

    @Delete("DELETE FROM favorite WHERE user_id = #{userId} AND movie_id = #{movieId}")
    int deleteByUserIdAndMovieId(@Param("userId") Long userId, @Param("movieId") Integer movieId);

    @Select("SELECT * FROM favorite WHERE user_id = #{userId} ORDER BY create_time DESC")
    List<Favorite> selectByUserId(@Param("userId") Long userId);

    @Select("SELECT * FROM favorite WHERE user_id = #{userId} AND favorite_name = #{favoriteName} ORDER BY create_time DESC")
    List<Favorite> selectByUserIdAndFavoriteName(@Param("userId") Long userId, @Param("favoriteName") String favoriteName);

    @Select("SELECT COUNT(*) FROM favorite WHERE user_id = #{userId} AND movie_id = #{movieId}")
    int countByUserIdAndMovieId(@Param("userId") Long userId, @Param("movieId") Integer movieId);

    @Select("SELECT * FROM favorite WHERE id = #{id}")
    Favorite selectById(@Param("id") Long id);

    @Update("UPDATE favorite SET favorite_name = #{favoriteName} WHERE id = #{id}")
    int updateFavoriteName(@Param("id") Long id, @Param("favoriteName") String favoriteName);

    @Select("SELECT COUNT(*) FROM favorite WHERE user_id = #{userId}")
    int countByUserId(@Param("userId") Long userId);
}
