package com.example.movierecommendation.admin.mapper;

import com.example.movierecommendation.admin.entity.AlgorithmConfig;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface AlgorithmConfigMapper {
    @Select("SELECT id, config_name as name, CAST(config_value AS DOUBLE) as value, description, config_type, user_group as target_user_group, created_at, updated_at FROM algorithm_configs WHERE config_name = #{name} AND config_type = 'global' AND user_group IS NULL LIMIT 1")
    AlgorithmConfig findByName(String name);

    @Select("SELECT id, config_name as name, CAST(config_value AS DOUBLE) as value, description, config_type, user_group as target_user_group, created_at, updated_at FROM algorithm_configs WHERE config_name = #{name} AND config_type = 'group' AND user_group = #{userGroup} LIMIT 1")
    AlgorithmConfig findByNameAndUserGroup(@Param("name") String name, @Param("userGroup") String userGroup);

    @Select("SELECT id, config_name as name, CAST(config_value AS DOUBLE) as value, description, config_type, user_group as target_user_group, created_at, updated_at FROM algorithm_configs ORDER BY id")
    List<AlgorithmConfig> findAll();

    @Select("SELECT id, config_name as name, CAST(config_value AS DOUBLE) as value, description, config_type, user_group as target_user_group, created_at, updated_at FROM algorithm_configs WHERE config_type = #{configType}")
    List<AlgorithmConfig> findByType(String configType);

    @Insert("INSERT INTO algorithm_configs(config_name, config_value, description, config_type, user_group, created_at, updated_at) " +
            "VALUES(#{name}, #{value}, #{description}, #{configType}, #{targetUserGroup}, NOW(), NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(AlgorithmConfig config);

    @Update("UPDATE algorithm_configs SET config_value=#{value}, description=#{description}, " +
            "config_type=#{configType}, user_group=#{targetUserGroup}, updated_at=NOW() WHERE id=#{id}")
    int update(AlgorithmConfig config);

    @Delete("DELETE FROM algorithm_configs WHERE id=#{id}")
    int delete(Long id);

    @Select("SELECT id, config_name as name, CAST(config_value AS DOUBLE) as value, description, config_type, user_group as target_user_group, created_at, updated_at FROM algorithm_configs WHERE user_group = #{userGroup}")
    List<AlgorithmConfig> findByUserGroup(String userGroup);
}
