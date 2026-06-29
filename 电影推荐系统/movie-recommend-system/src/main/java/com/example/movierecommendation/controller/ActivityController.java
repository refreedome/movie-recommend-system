package com.example.movierecommendation.controller;

import com.example.movierecommendation.api.ApiResponse;
import com.example.movierecommendation.model.*;
import com.example.movierecommendation.repository.*;
import com.example.movierecommendation.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/activity")
public class ActivityController {

    @Autowired private JwtUtil jwtUtil;
    @Autowired private com.example.movierecommendation.repository.RatingRepository ratingRepository;
    @Autowired private MovieCommentRepository movieCommentRepository;
    @Autowired private UserBehaviorRepository userBehaviorRepository;
    @Autowired private MovieListRepository movieListRepository;
    @Autowired private MovieRepository movieRepository;

    private Long uid(String token) {
        return jwtUtil.getUserIdFromToken(token.replace("Bearer ", ""));
    }

    @GetMapping("/timeline")
    public ApiResponse<?> getTimeline(@RequestHeader("Authorization") String token,
                                      @RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "20") int size) {
        Long userId = uid(token);
        List<Map<String, Object>> items = new ArrayList<>();

        // 评分活动
        var ratings = ratingRepository.findByUserId(userId);
        for (var r : ratings) {
            Map<String, Object> item = new HashMap<>();
            item.put("type", "rating");
            item.put("movieId", r.getMovieId());
            item.put("timestamp", r.getTimestamp() != null ? new Date(r.getTimestamp()) : new Date());
            item.put("detail", "评分 " + (r.getRating() != null ? r.getRating() + " 星" : ""));
            Movie m = movieRepository.findById(r.getMovieId()).orElse(null);
            if (m != null) {
                item.put("movieTitle", m.getTitle());
                item.put("moviePoster", m.getPoster());
            }
            items.add(item);
        }

        // 评论活动
        var comments = movieCommentRepository.findByUserId(userId);
        for (var c : comments) {
            Map<String, Object> item = new HashMap<>();
            item.put("type", "comment");
            item.put("movieId", c.getMovieId());
            item.put("timestamp", c.getCreatedAt());
            String detail = c.getContent();
            if (detail != null && detail.length() > 80) detail = detail.substring(0, 80) + "...";
            item.put("detail", "发表了评论：" + (detail != null ? detail : ""));
            Movie m = movieRepository.findById(c.getMovieId()).orElse(null);
            if (m != null) {
                item.put("movieTitle", m.getTitle());
                item.put("moviePoster", m.getPoster());
            }
            items.add(item);
        }

        // 喜欢/不感兴趣活动
        var behaviors = userBehaviorRepository.findByUserId(userId);
        for (var b : behaviors) {
            Map<String, Object> item = new HashMap<>();
            item.put("type", b.getBehaviorType());
            item.put("movieId", b.getMovieId());
            item.put("timestamp", b.getCreatedAt());
            item.put("detail", "like".equals(b.getBehaviorType()) ? "喜欢了一部电影" :
                    "dislike".equals(b.getBehaviorType()) ? "对一部电影不感兴趣" : "浏览了一部电影");
            Movie m = movieRepository.findById(b.getMovieId() != null ? b.getMovieId() : 0L).orElse(null);
            if (m != null) {
                item.put("movieTitle", m.getTitle());
                item.put("moviePoster", m.getPoster());
            }
            items.add(item);
        }

        // 创建影单活动
        var lists = movieListRepository.findByOwnerUserId(userId);
        for (var l : lists) {
            Map<String, Object> item = new HashMap<>();
            item.put("type", "list_create");
            item.put("listId", l.getId());
            item.put("timestamp", l.getCreatedAt());
            item.put("detail", "创建了影单「" + l.getName() + "」");
            items.add(item);
        }

        // 按时间降序排序
        items.sort((a, b) -> {
            Date da = (Date) a.get("timestamp");
            Date db = (Date) b.get("timestamp");
            if (da == null || db == null) return 0;
            return db.compareTo(da);
        });

        // 分页
        int start = page * size;
        int end = Math.min(start + size, items.size());
        List<Map<String, Object>> paged = start < items.size() ? items.subList(start, end) : Collections.emptyList();

        Map<String, Object> result = new HashMap<>();
        result.put("items", paged);
        result.put("total", items.size());
        result.put("hasMore", end < items.size());
        return ApiResponse.success(result);
    }
}
