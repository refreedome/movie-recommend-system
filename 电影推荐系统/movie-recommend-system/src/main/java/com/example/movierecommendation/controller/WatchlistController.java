package com.example.movierecommendation.controller;

import com.example.movierecommendation.api.ApiResponse;
import com.example.movierecommendation.model.*;
import com.example.movierecommendation.repository.*;
import com.example.movierecommendation.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/watchlist")
public class WatchlistController {

    @Autowired private JwtUtil jwtUtil;
    @Autowired private WatchlistItemRepository watchlistItemRepository;
    @Autowired private MovieRepository movieRepository;

    private Long uid(String token) {
        return jwtUtil.getUserIdFromToken(token.replace("Bearer ", ""));
    }

    @PostMapping("/{movieId}")
    public ApiResponse<?> add(@RequestHeader("Authorization") String token,
                              @PathVariable Long movieId) {
        Long userId = uid(token);
        if (watchlistItemRepository.existsByUserIdAndMovieId(userId, movieId))
            return ApiResponse.fail(400, "已在想看列表");
        WatchlistItem item = new WatchlistItem();
        item.setUserId(userId);
        item.setMovieId(movieId);
        watchlistItemRepository.save(item);
        return ApiResponse.success("已加入想看");
    }

    @DeleteMapping("/{movieId}")
    public ApiResponse<?> remove(@RequestHeader("Authorization") String token,
                                 @PathVariable Long movieId) {
        Long userId = uid(token);
        watchlistItemRepository.deleteByUserIdAndMovieId(userId, movieId);
        return ApiResponse.success("已移出想看");
    }

    @GetMapping("/check/{movieId}")
    public ApiResponse<?> check(@RequestHeader("Authorization") String token,
                                @PathVariable Long movieId) {
        Long userId = uid(token);
        return ApiResponse.success(watchlistItemRepository.existsByUserIdAndMovieId(userId, movieId));
    }

    @GetMapping
    public ApiResponse<?> list(@RequestHeader("Authorization") String token) {
        Long userId = uid(token);
        List<WatchlistItem> items = watchlistItemRepository.findByUserIdOrderByCreatedAtDesc(userId);
        List<Long> movieIds = items.stream().map(WatchlistItem::getMovieId).collect(Collectors.toList());
        List<Movie> movies = movieIds.isEmpty() ? Collections.emptyList() : movieRepository.findByIdIn(movieIds);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Movie m : movies) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", m.getId());
            map.put("title", m.getTitle());
            map.put("poster", m.getPoster());
            map.put("rating", m.getRating());
            map.put("genres", m.getGenres());
            result.add(map);
        }
        return ApiResponse.success(result);
    }

    @GetMapping("/count")
    public ApiResponse<?> count(@RequestHeader("Authorization") String token) {
        return ApiResponse.success(watchlistItemRepository.countByUserId(uid(token)));
    }
}
