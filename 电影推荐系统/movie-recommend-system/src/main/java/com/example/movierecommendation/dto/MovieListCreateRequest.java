package com.example.movierecommendation.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import java.util.List;

@Data
public class MovieListCreateRequest {
    @NotBlank
    private String name;
    private String description;
    private String type; // private/shared/public
    private List<Long> memberIds;
}

