package com.example.movierecommendation.controller;

import com.example.movierecommendation.api.ApiResponse;
import com.example.movierecommendation.model.Movie;
import com.example.movierecommendation.service.MovieService;
import com.example.movierecommendation.repository.MovieRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/movies")
public class MovieController {
    
    @Autowired
    private MovieService movieService;
    
    @Autowired
    private MovieRepository movieRepository;
    
    // 获取电影列表（支持分页、搜索、筛选、专题标签、排序）
    @GetMapping
    public ApiResponse<?> getMovies(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) String tag,
            @RequestParam(defaultValue = "rating") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDirection,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        // 构建排序
        org.springframework.data.domain.Sort sort = buildSort(sortBy, sortDirection);
        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(page, size, sort);

        // 专题标签过滤
        if (tag != null && !tag.isEmpty()) {
            Page<Movie> result;
            switch (tag) {
                case "hidden-gems":
                    result = movieRepository.findHiddenGems(pageable);
                    break;
                case "classics":
                    result = movieRepository.findClassics(pageable);
                    break;
                case "top-animation":
                    result = movieService.getMovies(null, "Animation", pageable);
                    break;
                default:
                    result = movieRepository.findAll(pageable);
                    break;
            }
            return buildPageResult(result, page, size);
        }
        
        Page<Movie> result = movieService.getMovies(keyword, genre, pageable);
        return buildPageResult(result, page, size);
    }

    private org.springframework.data.domain.Sort buildSort(String sortBy, String sortDirection) {
        org.springframework.data.domain.Sort.Direction dir = "asc".equalsIgnoreCase(sortDirection) 
                ? org.springframework.data.domain.Sort.Direction.ASC 
                : org.springframework.data.domain.Sort.Direction.DESC;
        switch (sortBy) {
            case "year":
                return org.springframework.data.domain.Sort.by(dir, "releaseDate");
            case "title":
                return org.springframework.data.domain.Sort.by(dir, "title");
            case "rating":
            default:
                return org.springframework.data.domain.Sort.by(dir, "rating").and(
                        org.springframework.data.domain.Sort.by(dir, "ratingCount"));
        }
    }

    private ApiResponse<?> buildPageResult(Page<Movie> result, int page, int size) {
        Map<String, Object> data = new HashMap<>();
        data.put("content", result.getContent());
        data.put("totalElements", result.getTotalElements());
        data.put("totalPages", result.getTotalPages());
        data.put("page", page);
        data.put("size", size);
        return ApiResponse.success(data);
    }
    
    // 获取最新电影
    @GetMapping("/latest")
    public ApiResponse<?> getLatestMovies(
            @RequestParam(defaultValue = "8") int size
    ) {
        Page<Movie> result = movieService.getMovies(null, null,
                org.springframework.data.domain.PageRequest.of(0, size,
                        org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "releaseDate")));
        return ApiResponse.success(result.getContent());
    }

    // 获取电影详情
    @GetMapping("/{id}")
    public ApiResponse<?> getMovieById(@PathVariable Long id) {
        Movie movie = movieService.getMovieById(id);
        if (movie != null) {
            return ApiResponse.success(movie);
        }
        return ApiResponse.fail(404, "电影不存在");
    }
    
    // 添加电影（管理员功能）
    @PostMapping
    public ApiResponse<?> addMovie(@RequestBody Movie movie) {
        Movie savedMovie = movieService.addMovie(movie);
        return ApiResponse.success(savedMovie);
    }
    
    // 更新电影（管理员功能）
    @PutMapping("/{id}")
    public ApiResponse<?> updateMovie(@PathVariable Long id, @RequestBody Movie movie) {
        movie.setId(id);
        Movie updatedMovie = movieService.updateMovie(movie);
        return ApiResponse.success(updatedMovie);
    }
    
    // 搜索建议（自动补全）
    @GetMapping("/suggest")
    public ApiResponse<?> suggestMovies(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "8") int size
    ) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return ApiResponse.success(List.of());
        }
        String trimmed = keyword.trim();
        // 先按前缀匹配，再按包含匹配，合并去重
        List<Movie> prefixResults = movieRepository.findSuggestionsByTitlePrefix(trimmed,
                org.springframework.data.domain.PageRequest.of(0, size));
        List<Movie> containsResults = movieRepository.findSuggestionsByTitleContaining(trimmed,
                org.springframework.data.domain.PageRequest.of(0, size));
        // 合并去重
        java.util.Set<Long> seen = new java.util.HashSet<>();
        List<Map<String, Object>> suggestions = new java.util.ArrayList<>();
        for (Movie m : prefixResults) {
            if (seen.add(m.getId()) && suggestions.size() < size) {
                suggestions.add(buildSuggestion(m));
            }
        }
        for (Movie m : containsResults) {
            if (seen.add(m.getId()) && suggestions.size() < size) {
                suggestions.add(buildSuggestion(m));
            }
        }
        return ApiResponse.success(suggestions);
    }

    private Map<String, Object> buildSuggestion(Movie m) {
        Map<String, Object> item = new HashMap<>();
        item.put("id", m.getId());
        item.put("title", m.getTitle());
        item.put("poster", m.getPoster());
        item.put("rating", m.getRating());
        item.put("year", m.getReleaseDate() != null && m.getReleaseDate().length() >= 4
                ? m.getReleaseDate().substring(0, 4) : null);
        item.put("genres", m.getGenres());
        return item;
    }

    // 获取相似电影
    @GetMapping("/{id}/similar")
    public ApiResponse<?> getSimilarMovies(@PathVariable Long id,
                                           @RequestParam(defaultValue = "8") int topN) {
        List<Movie> similar = movieService.getSimilarMovies(id, topN);
        return ApiResponse.success(similar);
    }

    // 获取首页轮播推荐电影
    @GetMapping("/featured")
    public ApiResponse<?> getFeaturedMovies(@RequestParam(defaultValue = "6") int size) {
        org.springframework.data.domain.Pageable pageable =
                org.springframework.data.domain.PageRequest.of(0, size,
                        org.springframework.data.domain.Sort.by(
                                org.springframework.data.domain.Sort.Order.desc("ratingCount"),
                                org.springframework.data.domain.Sort.Order.desc("rating")));
        return ApiResponse.success(movieRepository.findHotMovies(pageable).getContent());
    }

    // 删除电影（管理员功能）
    @DeleteMapping("/{id}")
    public ApiResponse<?> deleteMovie(@PathVariable Long id) {
        movieService.deleteMovie(id);
        return ApiResponse.success("删除成功");
    }
}