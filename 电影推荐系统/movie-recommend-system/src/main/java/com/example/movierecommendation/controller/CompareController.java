package com.example.movierecommendation.controller;

import com.example.movierecommendation.api.ApiResponse;
import com.example.movierecommendation.model.Movie;
import com.example.movierecommendation.repository.MovieRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/compare")
public class CompareController {

    @Autowired private MovieRepository movieRepository;

    @GetMapping
    public ApiResponse<?> compareMovies(@RequestParam List<Long> ids) {
        if (ids.size() < 2 || ids.size() > 3) return ApiResponse.fail(400, "请选择2-3部电影进行对比");
        List<Map<String, Object>> result = new ArrayList<>();
        double maxRating = 0, maxCount = 0, maxGenres = 0;

        // First pass: collect data and find max values for normalization
        List<Movie> movies = movieRepository.findByIdIn(ids);
        for (Movie m : movies) {
            if (m.getRating() != null && m.getRating() > maxRating) maxRating = m.getRating();
            if (m.getRatingCount() != null && m.getRatingCount() > maxCount) maxCount = m.getRatingCount();
        }

        for (Movie m : movies) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", m.getId());
            item.put("title", m.getTitle());
            item.put("poster", m.getPoster());
            item.put("rating", m.getRating());
            item.put("ratingCount", m.getRatingCount());
            item.put("genres", m.getGenres());
            item.put("director", m.getDirector());
            item.put("actors", m.getActors());
            item.put("year", m.getReleaseDate() != null && m.getReleaseDate().length() >= 4
                    ? m.getReleaseDate().substring(0, 4) : "未知");
            item.put("description", m.getDescription() != null && m.getDescription().length() > 200
                    ? m.getDescription().substring(0, 200) + "..." : m.getDescription());

            // Radar dimensions (normalized 0-100)
            Map<String, Double> dims = new HashMap<>();
            dims.put("评分", maxRating > 0 ? (m.getRating() != null ? m.getRating() / maxRating * 100 : 0) : 0);
            dims.put("热度", maxCount > 0 ? (m.getRatingCount() != null ? (double) m.getRatingCount() / maxCount * 100 : 0) : 0);
            int genreCount = m.getGenres() != null ? m.getGenres().split("\\|").length : 0;
            dims.put("类型丰富度", genreCount * 20.0);
            item.put("dimensions", dims);

            result.add(item);
        }
        return ApiResponse.success(result);
    }
}
