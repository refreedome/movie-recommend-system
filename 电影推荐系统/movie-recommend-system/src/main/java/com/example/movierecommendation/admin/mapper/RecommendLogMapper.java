package com.example.movierecommendation.admin.mapper;

import com.example.movierecommendation.admin.entity.RecommendLog;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface RecommendLogMapper {
    @Insert("insert into recommend_log(user_id,movie_id,score,algorithm) values(#{userId},#{movieId},#{score},#{algorithm})")
    void insert(RecommendLog log);

    @Select("select * from recommend_log where user_id = #{userId}")
    List<RecommendLog> findByUserId(Long userId);
}
