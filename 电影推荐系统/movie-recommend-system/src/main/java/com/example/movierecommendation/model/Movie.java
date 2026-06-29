package com.example.movierecommendation.model;

import lombok.Data;
import javax.persistence.*;
import java.util.Date;

@Data
@Entity
@Table(name = "movies")
public class Movie {
    @Id
    private Long id;

    private String title;
    private String originalTitle;
    private Double rating;
    private Integer ratingCount;
    private String releaseDate;
    private Integer runtime;
    private String genres;
    private String director;
    private String writers;
    private String actors;
    private String description;
    private String poster;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "created_at")
    private Date createdAt;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "updated_at")
    private Date updatedAt;

    @Transient
    private Double similarityScore;

    @PrePersist
    protected void onCreate() {
        createdAt = new Date();
        updatedAt = new Date();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = new Date();
    }
}