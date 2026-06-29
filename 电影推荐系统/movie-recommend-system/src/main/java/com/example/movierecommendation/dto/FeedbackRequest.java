package com.example.movierecommendation.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

@Data
public class FeedbackRequest {
    @NotNull
    private Long movieId;

    @NotBlank
    private String behaviorType; // like/dislike/view/rate

    private Integer rating; // optional
}

