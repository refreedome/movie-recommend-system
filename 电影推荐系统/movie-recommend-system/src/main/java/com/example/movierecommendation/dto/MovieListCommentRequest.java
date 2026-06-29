package com.example.movierecommendation.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

@Data
public class MovieListCommentRequest {
    @NotBlank
    private String content;
}

