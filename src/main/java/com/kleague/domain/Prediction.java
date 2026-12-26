package com.kleague.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "prediction",
        uniqueConstraints = @UniqueConstraint(name = "uk_prediction_user_match", columnNames = {"user_id", "match_id"}),
        indexes = @Index(name = "idx_prediction_match", columnList = "match_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Prediction {
    public static final int EXACT_SCORE_POINTS = 3;
    public static final int RESULT_POINTS = 1;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @Column(nullable = false)
    private int homeScore;

    @Column(nullable = false)
    private int awayScore;

    //채점 전에는 null
    private Integer points;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public static Prediction create(User user, Match match, int homeScore, int awayScore, LocalDateTime now) {
        Prediction prediction = new Prediction();
        prediction.user = user;
        prediction.match = match;
        prediction.homeScore = homeScore;
        prediction.awayScore = awayScore;
        prediction.createdAt = now;
        prediction.updatedAt = now;
        return prediction;
    }

    public void change(int homeScore, int awayScore, LocalDateTime now) {
        this.homeScore = homeScore;
        this.awayScore = awayScore;
        this.updatedAt = now;
    }

    public void score(int actualHome, int actualAway) {
        this.points = calculatePoints(homeScore, awayScore, actualHome, actualAway);
    }

    public static int calculatePoints(int predictedHome, int predictedAway, int actualHome, int actualAway) {
        if (predictedHome == actualHome && predictedAway == actualAway) {
            return EXACT_SCORE_POINTS;
        }
        if (Integer.signum(predictedAway-actualAway) == Integer.signum(predictedHome-actualHome)) {
            return RESULT_POINTS;
        }
        return 0;
    }
}
