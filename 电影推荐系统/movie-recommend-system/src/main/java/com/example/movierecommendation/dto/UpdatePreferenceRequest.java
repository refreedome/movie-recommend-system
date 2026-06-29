package com.example.movierecommendation.dto;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

@Data
public class UpdatePreferenceRequest {
    @NotNull
    @Min(0)
    @Max(1)
    private Double cfWeight;

    @NotNull
    @Min(0)
    @Max(1)
    private Double contentWeight;
}

