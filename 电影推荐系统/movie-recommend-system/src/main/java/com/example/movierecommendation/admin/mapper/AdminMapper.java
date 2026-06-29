package com.example.movierecommendation.admin.mapper;

import com.example.movierecommendation.admin.entity.Admin;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface AdminMapper {
    @Select("select id, username, password, avatar, create_time from admin where username = #{username}")
    Admin findByUsername(String username);

    @Update("UPDATE admin SET avatar = #{avatar} WHERE username = #{username}")
    int updateAvatar(Admin admin);

    @Update("UPDATE admin SET username = #{newUsername} WHERE username = #{oldUsername}")
    int updateUsername(@org.apache.ibatis.annotations.Param("oldUsername") String oldUsername, 
                       @org.apache.ibatis.annotations.Param("newUsername") String newUsername);
}
