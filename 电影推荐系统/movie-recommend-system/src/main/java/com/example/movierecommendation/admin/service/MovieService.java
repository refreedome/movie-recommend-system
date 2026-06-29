package com.example.movierecommendation.admin.service;

import com.example.movierecommendation.admin.entity.Movie;
import com.example.movierecommendation.admin.mapper.MovieMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class MovieService {
    @Autowired
    private MovieMapper movieMapper;

    public List<Movie> findAll() {
        return movieMapper.findAll();
    }

    public Movie findById(Long id) {
        return movieMapper.findById(id);
    }

    public void add(Movie movie) {
        if (movie.getMovieId() == null) {
            movie.setMovieId(movieMapper.nextMovieId());
        }
        movieMapper.insert(movie);
    }

    public void update(Movie movie) {
        movieMapper.update(movie);
    }

    public List<Map<String, Object>> getGenreStats() {
        return movieMapper.genreStats();
    }

    public List<Map<String, Object>> getGenreHeatmapData() {
        return movieMapper.genreHeatmapData();
    }

    public Integer getTotalMovieCount() {
        return movieMapper.getTotalMovieCount();
    }

    public Integer getTotalRatingCount() {
        return movieMapper.getTotalRatingCount();
    }

    public Double getGlobalAverageRating() {
        return movieMapper.getGlobalAverageRating();
    }

    public void delete(Long id) {
        movieMapper.delete(id);
    }
}
