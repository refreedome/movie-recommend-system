package com.example.movierecommendation.dto;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

@Data
public class TagUpsertRequest {
    @NotBlank
    private String tagName;

    @NotNull
    @Min(0)
    @Max(1)
    private Double weight;
}

