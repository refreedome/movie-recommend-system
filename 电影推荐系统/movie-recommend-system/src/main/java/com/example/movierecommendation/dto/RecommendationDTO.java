package com.example.movierecommendation.dto;

import com.example.movierecommendation.model.Movie;

public class RecommendationDTO {
    private Movie movie;
    private String reason;
    private String reasonSource; // cf / cb-genre / cb-director-actor / high-rating / preference
    private double score;

    public RecommendationDTO(Movie movie, String reason, double score) {
        this.movie = movie;
        this.reason = reason;
        this.score = score;
    }

    public RecommendationDTO(Movie movie, String reason, String reasonSource, double score) {
        this.movie = movie;
        this.reason = reason;
        this.reasonSource = reasonSource;
        this.score = score;
    }

    public Movie getMovie() { return movie; }
    public void setMovie(Movie movie) { this.movie = movie; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getReasonSource() { return reasonSource; }
    public void setReasonSource(String reasonSource) { this.reasonSource = reasonSource; }

    public double getScore() { return score; }
    public void setScore(double score) { this.score = score; }
}