package com.example.movierecommendation.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;

@Data
public class MovieListItemRequest {
    @NotNull
    private Long movieId;
}

