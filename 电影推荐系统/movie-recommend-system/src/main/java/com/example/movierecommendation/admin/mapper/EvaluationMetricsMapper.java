package com.example.movierecommendation.admin.mapper;

import com.example.movierecommendation.admin.entity.EvaluationMetrics;
import org.apache.ibatis.annotations.*;
import java.util.List;
import java.util.Map;

@Mapper
public interface EvaluationMetricsMapper {

    @Insert("INSERT INTO evaluation_metrics(algorithm_type, eval_start_time, eval_end_time, test_user_count, `precision`, `recall`, `coverage`, `novelty`, total_recommendations, relevant_recommendations, unique_movies_recommended, total_movies_in_catalog, time_period, create_time) VALUES(#{algorithmType}, #{evalStartTime}, #{evalEndTime}, #{testUserCount}, #{precision}, #{recall}, #{coverage}, #{novelty}, #{totalRecommendations}, #{relevantRecommendations}, #{uniqueMoviesRecommended}, #{totalMoviesInCatalog}, #{timePeriod}, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(EvaluationMetrics metrics);

    @Select("SELECT * FROM evaluation_metrics ORDER BY create_time DESC LIMIT #{limit}")
    List<EvaluationMetrics> findRecent(@Param("limit") int limit);

    @Select("SELECT * FROM evaluation_metrics WHERE algorithm_type = #{algorithmType} ORDER BY create_time DESC")
    List<EvaluationMetrics> findByAlgorithm(@Param("algorithmType") String algorithmType);

    @Select("SELECT * FROM evaluation_metrics WHERE time_period = #{timePeriod} ORDER BY create_time DESC")
    List<EvaluationMetrics> findByTimePeriod(@Param("timePeriod") String timePeriod);

    @Select("SELECT algorithm_type, AVG(`precision`) as avg_precision, AVG(`recall`) as avg_recall, AVG(`coverage`) as avg_coverage, AVG(`novelty`) as avg_novelty, COUNT(*) as eval_count FROM evaluation_metrics GROUP BY algorithm_type")
    List<Map<String, Object>> getAlgorithmComparison();

    @Select("SELECT DATE_FORMAT(create_time, '%Y-%m-%d %H:%i:00') as time_slot, algorithm_type, AVG(`precision`) as avg_precision, AVG(`recall`) as avg_recall, AVG(`coverage`) as avg_coverage, AVG(`novelty`) as avg_novelty FROM evaluation_metrics WHERE create_time >= #{startTime} AND create_time <= #{endTime} GROUP BY time_slot, algorithm_type ORDER BY time_slot ASC")
    List<Map<String, Object>> getTrendAnalysis(@Param("startTime") String startTime, @Param("endTime") String endTime);

    @Delete("DELETE FROM evaluation_metrics WHERE id = #{id}")
    int deleteById(@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM evaluation_metrics")
    int count();
}
