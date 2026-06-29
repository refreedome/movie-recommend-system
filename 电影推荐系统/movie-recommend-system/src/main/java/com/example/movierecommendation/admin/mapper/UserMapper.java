package com.example.movierecommendation.admin.mapper;

import com.example.movierecommendation.admin.entity.User;
import org.apache.ibatis.annotations.*;
import java.util.List;
import java.util.Map;

@Mapper
public interface UserMapper {

    @Select("SELECT * FROM user WHERE id = #{id}")
    User findById(Long id);

    @Select("SELECT * FROM user WHERE username = #{username}")
    User findByUsername(String username);

    @Select("SELECT * FROM user WHERE user_group = #{userGroup}")
    List<User> findByUserGroup(String userGroup);

    @Update("UPDATE user SET last_login_time = NOW(), user_group = CASE WHEN DATEDIFF(NOW(), create_time) < 7 THEN 'new_user' WHEN DATEDIFF(NOW(), last_login_time) > 30 THEN 'inactive_user' ELSE 'active_user' END WHERE id = #{id}")
    void updateLoginTime(Long id);

    @Select("SELECT u.*, COUNT(r.id) as rating_count FROM user u LEFT JOIN rating r ON u.id = r.user_id GROUP BY u.id ORDER BY rating_count DESC LIMIT #{limit}")
    List<User> findActiveUsers(@Param("limit") int limit);

    @Select("SELECT u.*, COUNT(r.id) as rating_count, MAX(r.timestamp) as last_rating_time FROM user u LEFT JOIN rating r ON u.id = r.user_id GROUP BY u.id ORDER BY u.id ASC")
    List<Map<String, Object>> findAllUsersWithStats();

    @Select("SELECT u.*, COUNT(r.id) as rating_count, MAX(r.timestamp) as last_rating_time FROM user u LEFT JOIN rating r ON u.id = r.user_id WHERE u.username LIKE CONCAT('%', #{keyword}, '%') OR u.email LIKE CONCAT('%', #{keyword}, '%') GROUP BY u.id ORDER BY u.id ASC")
    List<Map<String, Object>> searchUsers(@Param("keyword") String keyword);

    @Insert("INSERT INTO user (username, password, email, created_at) VALUES (#{username}, #{password}, #{email}, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(User user);

    @Update("UPDATE user SET username = #{username}, email = #{email}, user_group = #{userGroup} WHERE id = #{id}")
    int update(User user);

    @Delete("DELETE FROM user WHERE id = #{id}")
    int deleteById(Long id);
}
