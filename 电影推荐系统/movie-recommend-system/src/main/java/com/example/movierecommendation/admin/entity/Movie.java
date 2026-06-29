package com.example.movierecommendation.admin.entity;

import java.io.Serializable;
import java.util.Arrays;
import java.util.List;

public class Movie implements Serializable {
    private static final long serialVersionUID = 1L;
    private Long movieId;
    private String title;
    private String genres;
    private Double averageRating;
    private Integer ratingCount;
    private Integer releaseYear;
    private Double recommendScore;

    public Long getMovieId() { return movieId; }
    public void setMovieId(Long movieId) { this.movieId = movieId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getGenres() { return genres; }
    public void setGenres(String genres) { this.genres = genres; }
    public Double getAverageRating() { return averageRating; }
    public void setAverageRating(Double averageRating) { this.averageRating = averageRating; }
    public Integer getRatingCount() { return ratingCount; }
    public void setRatingCount(Integer ratingCount) { this.ratingCount = ratingCount; }
    public Integer getReleaseYear() { return releaseYear; }
    public void setReleaseYear(Integer releaseYear) { this.releaseYear = releaseYear; }
    public Double getRecommendScore() { return recommendScore; }
    public void setRecommendScore(Double recommendScore) { this.recommendScore = recommendScore; }
    public List<String> getGenreList() {
        if (genres == null || genres.isEmpty()) return Arrays.asList();
        return Arrays.asList(genres.split("\\|"));
    }
}
