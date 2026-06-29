package com.example.movierecommendation.dto;

import lombok.Data;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;

@Data
public class UpdateEmailRequest {
    private String email;

    private String phone;

    private String avatar;

    private String nickname;

    private String bio;
}

