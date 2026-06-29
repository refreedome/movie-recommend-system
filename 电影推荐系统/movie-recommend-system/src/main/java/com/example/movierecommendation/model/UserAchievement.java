package com.example.movierecommendation.model;

import lombok.Data;
import javax.persistence.*;
import java.util.Date;

@Data
@Entity
@Table(name = "user_achievements")
public class UserAchievement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "achievement_id")
    private Long achievementId;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "unlocked_at")
    private Date unlockedAt;

    @PrePersist
    protected void onCreate() { unlockedAt = new Date(); }
}
