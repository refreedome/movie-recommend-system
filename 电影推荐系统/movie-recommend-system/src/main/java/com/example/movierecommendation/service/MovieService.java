package com.example.movierecommendation.service;

import com.example.movierecommendation.model.Movie;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;

public interface MovieService {
    Page<Movie> getMovies(String keyword, String genre, Pageable pageable);
    List<Movie> getMovies(String keyword, String genre, Integer year, int page, int size);
    Movie getMovieById(Long id);
    Movie addMovie(Movie movie);
    Movie updateMovie(Movie movie);
    void deleteMovie(Long id);
    List<Movie> getSimilarMovies(Long movieId, int topN);
}