package com.example.movierecommendation.model;

import lombok.Data;
import javax.persistence.*;

@Data
@Entity
@Table(name = "user_interest_tag")
public class UserInterestTag {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "tag_name")
    private String tagName;

    private Double weight;
}