package com.example.movierecommendation.admin.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import java.util.List;
import java.util.Map;

@Mapper
public interface DashboardMapper {
    @Select("select count(*) from users")
    Integer getUserCount();

    @Select("select count(*) from movies")
    Integer getMovieCount();

    @Select("select count(*) from ratings")
    Integer getRatingCount();

    @Select("select count(*) from recommend_log")
    Integer getRecommendCount();

    @Select("select count(*) from recommend_log where DATE(create_time) = CURDATE()")
    Integer getTodayRecommendCount();

    @Select("select count(*) from recommend_log where create_time >= DATE_SUB(NOW(), INTERVAL 7 DAY)")
    Integer getWeekRecommendCount();

    @Select("select AVG(rating) from ratings")
    Double getAverageRating();

    @Select("select count(distinct user_id) from recommend_log where create_time >= DATE_SUB(NOW(), INTERVAL 7 DAY)")
    Integer getActiveUserCount();

    @Select("SELECT DATE_FORMAT(create_time, '%Y-%m-%d') as date, COUNT(*) as count FROM recommend_log WHERE create_time >= DATE_SUB(NOW(), INTERVAL 7 DAY) GROUP BY DATE_FORMAT(create_time, '%Y-%m-%d') ORDER BY date ASC")
    List<Map<String, Object>> getRecommendTrendLast7Days();

    @Select("SELECT DATE_FORMAT(r.create_time, '%Y-%m-%d') as date, COUNT(*) as clickCount FROM recommend_log r INNER JOIN user_behavior ub ON r.user_id = ub.user_id AND r.movie_id = ub.movie_id AND DATE(r.create_time) = DATE(ub.created_at) WHERE ub.behavior_type = 'like' AND r.create_time >= DATE_SUB(NOW(), INTERVAL 7 DAY) GROUP BY DATE_FORMAT(r.create_time, '%Y-%m-%d') ORDER BY date ASC")
    List<Map<String, Object>> getClickTrendLast7Days();

    @Select("SELECT HOUR(create_time) as hour, COUNT(*) as count FROM recommend_log WHERE DATE(create_time) = CURDATE() GROUP BY HOUR(create_time) ORDER BY hour ASC")
    List<Map<String, Object>> getTodayHourlyActivity();

    @Select("SELECT DATE_FORMAT(create_time, '%Y-%m-%d %H:%i:%s') as time, 'INFO' as level, algorithm as module, CONCAT('为用户 ', user_id, ' 推荐电影 ', movie_id, ' (评分: ', score, ')') as message FROM recommend_log ORDER BY create_time DESC LIMIT 50")
    List<Map<String, Object>> getRecentRecommendLogs();
}
