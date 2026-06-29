package com.example.movierecommendation.admin.mapper;

import com.example.movierecommendation.admin.entity.User_Behavior;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface UserBehaviorMapper {
    @Insert("insert into user_behavior(user_id,movie_id,behavior_type) values(#{userId},#{movieId},#{behaviorType})")
    void insert(User_Behavior behavior);

    @Select("select * from user_behavior where user_id = #{userId}")
    List<User_Behavior> findByUserId(Long userId);
}
