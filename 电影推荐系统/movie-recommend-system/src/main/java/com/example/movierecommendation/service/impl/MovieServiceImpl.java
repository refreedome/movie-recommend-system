package com.example.movierecommendation.service.impl;

import com.example.movierecommendation.model.Movie;
import com.example.movierecommendation.repository.MovieRepository;
import com.example.movierecommendation.service.MovieService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import java.util.List;

import javax.persistence.criteria.Predicate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class MovieServiceImpl implements MovieService {

    @Autowired
    private MovieRepository movieRepository;

    @Override
    public Page<Movie> getMovies(String keyword, String genre, Pageable pageable) {
        Specification<Movie> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (keyword != null && !keyword.isEmpty()) {
                // 搜索 title、originalTitle、director、actors 多字段
                String pattern = "%" + keyword + "%";
                Predicate titleMatch = cb.like(root.get("title"), pattern);
                Predicate origTitleMatch = cb.like(root.get("originalTitle"), pattern);
                Predicate directorMatch = cb.like(root.get("director"), pattern);
                Predicate actorsMatch = cb.like(root.get("actors"), pattern);
                predicates.add(cb.or(titleMatch, origTitleMatch, directorMatch, actorsMatch));
            }
            if (genre != null && !genre.isEmpty()) {
                predicates.add(cb.like(root.get("genres"), "%" + genre + "%"));
            }
            return predicates.isEmpty() ? null : cb.and(predicates.toArray(new Predicate[0]));
        };
        return movieRepository.findAll(spec, pageable);
    }

    @Override
    public Movie getMovieById(Long id) {
        return movieRepository.findById(id).orElse(null);
    }

    @Override
    public Movie addMovie(Movie movie) {
        return movieRepository.save(movie);
    }

    @Override
    public Movie updateMovie(Movie movie) {
        return movieRepository.save(movie);
    }

    @Override
    public void deleteMovie(Long id) {
        movieRepository.deleteById(id);
    }

    @Override
    public List<Movie> getMovies(String keyword, String genre, Integer year, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        String yearStr = (year != null) ? String.valueOf(year) : null;
        Page<Movie> result = movieRepository.search(keyword, genre, yearStr, pageable);
        return result.getContent();
    }

    @Override
    public List<Movie> getSimilarMovies(Long movieId, int topN) {
        Movie target = movieRepository.findById(movieId).orElse(null);
        if (target == null) return new ArrayList<>();

        Set<String> targetGenres = new HashSet<>();
        if (target.getGenres() != null) {
            for (String g : target.getGenres().split("\\|")) {
                String genre = g.trim();
                if (!genre.isEmpty()) targetGenres.add(genre);
            }
        }
        String targetDirector = target.getDirector() != null ? target.getDirector().trim() : "";
        String targetYear = target.getReleaseDate() != null ? target.getReleaseDate().substring(0, 4) : "";

        // 从热门电影池中搜索相似电影
        List<Movie> pool = movieRepository.findHotMovies(PageRequest.of(0, 500)).getContent();

        List<Movie> candidates = new ArrayList<>();
        for (Movie m : pool) {
            if (m.getId().equals(movieId)) continue;

            double sim = 0.0;
            if (m.getGenres() != null && !targetGenres.isEmpty()) {
                Set<String> mGenres = new HashSet<>();
                for (String g : m.getGenres().split("\\|")) {
                    String genre = g.trim();
                    if (!genre.isEmpty()) mGenres.add(genre);
                }
                // Jaccard similarity
                Set<String> intersection = new HashSet<>(targetGenres);
                intersection.retainAll(mGenres);
                Set<String> union = new HashSet<>(targetGenres);
                union.addAll(mGenres);
                sim = union.isEmpty() ? 0 : (double) intersection.size() / union.size();
            }

            // 同导演加分
            if (!targetDirector.isEmpty() && targetDirector.equals(m.getDirector())) {
                sim += 0.2;
            }
            // 同年份加分
            if (!targetYear.isEmpty() && m.getReleaseDate() != null
                    && m.getReleaseDate().startsWith(targetYear)) {
                sim += 0.1;
            }

            if (sim > 0) {
                m.setSimilarityScore(sim);
                candidates.add(m);
            }
        }

        candidates.sort((a, b) -> Double.compare(
                b.getSimilarityScore() != null ? b.getSimilarityScore() : 0,
                a.getSimilarityScore() != null ? a.getSimilarityScore() : 0));

        return candidates.stream().limit(topN).collect(Collectors.toList());
    }
}