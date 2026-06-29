package com.example.movierecommendation.admin.controller;

import com.example.movierecommendation.admin.entity.Movie;
import com.example.movierecommendation.admin.service.MovieService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin/movie")
public class AdminMovieController {
    @Autowired
    private MovieService movieService;

    @GetMapping("/list")
    public Map<String, Object> list() {
        Map<String, Object> result = new HashMap<>();
        try {
            List<Movie> movies = movieService.findAll();
            result.put("code", 200);
            result.put("message", "success");
            result.put("data", movies);
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "获取电影列表失败: " + e.getMessage());
        }
        return result;
    }

    @GetMapping("/{id}")
    public Map<String, Object> detail(@PathVariable Long id) {
        Map<String, Object> result = new HashMap<>();
        try {
            Movie movie = movieService.findById(id);
            if (movie != null) {
                result.put("code", 200);
                result.put("data", movie);
            } else {
                result.put("code", 404);
                result.put("message", "电影不存在");
            }
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "获取电影详情失败: " + e.getMessage());
        }
        return result;
    }

    @PostMapping("/add")
    public Map<String, Object> add(@RequestBody Movie movie) {
        Map<String, Object> result = new HashMap<>();
        try {
            movieService.add(movie);
            result.put("code", 200);
            result.put("message", "添加成功");
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "添加失败: " + e.getMessage());
        }
        return result;
    }

    @PutMapping("/update")
    public Map<String, Object> update(@RequestBody Movie movie) {
        Map<String, Object> result = new HashMap<>();
        try {
            movieService.update(movie);
            result.put("code", 200);
            result.put("message", "更新成功");
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "更新失败: " + e.getMessage());
        }
        return result;
    }

    @DeleteMapping("/delete/{id}")
    public Map<String, Object> delete(@PathVariable Long id) {
        Map<String, Object> result = new HashMap<>();
        try {
            movieService.delete(id);
            result.put("code", 200);
            result.put("message", "删除成功");
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "删除失败: " + e.getMessage());
        }
        return result;
    }

    @GetMapping("/interest")
    public Map<String, Object> interest() {
        Map<String, Object> result = new HashMap<>();
        try {
            List<Map<String, Object>> data = movieService.getGenreStats();
            result.put("code", 200);
            result.put("data", data);
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "获取兴趣统计失败: " + e.getMessage());
        }
        return result;
    }
    
    @GetMapping("/genre-heatmap")
    public Map<String, Object> genreHeatmap() {
        Map<String, Object> result = new HashMap<>();
        try {
            List<Map<String, Object>> genreData = movieService.getGenreHeatmapData();
            Integer totalMovies = movieService.getTotalMovieCount();
            Integer totalRatings = movieService.getTotalRatingCount();
            Double avgRating = movieService.getGlobalAverageRating();
            
            Map<String, Object> data = new HashMap<>();
            data.put("genreData", genreData != null ? genreData : new java.util.ArrayList<>());
            data.put("totalMovies", totalMovies != null ? totalMovies : 0);
            data.put("totalRatings", totalRatings != null ? totalRatings : 0);
            data.put("avgRating", avgRating != null ? avgRating : 0.0);
            
            result.put("code", 200);
            result.put("data", data);
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "获取热力图数据失败: " + e.getMessage());
        }
        return result;
    }
}
