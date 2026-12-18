package com.kleague.domain;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 테이블 이름이 match가 아니라 matches인 이유: MATCH는 MySQL 예약어예요.
 */
@Entity
@Table(name = "matches",
        uniqueConstraints = @UniqueConstraint(name = "uk_matches_external_id", columnNames = "external_id"),
        indexes = {
                @Index(name = "idx_matches_kickoff_at", columnList = "kickoff_at"),
                @Index(name = "idx_matches_season_round", columnList = "season, round_name")
        })
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Match {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "external_id", nullable = false)
    private Long externalId;

    @Column(nullable = false)
    private Integer season;

    @Column(name = "round_name", length = 50)
    private String round;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "home_team_id", nullable = false)
    private Team homeTeam;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "away_team_id", nullable = false)
    private Team awayTeam;

    /** 한국 시간 기준 킥오프 시각 */
    @Column(name = "kickoff_at", nullable = false)
    private LocalDateTime kickoffAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MatchStatus status;

    private Integer homeScore;

    private Integer awayScore;

    @Column(length = 100)
    private String stadium;

    private Match(Long externalId, Integer season, String round, Team homeTeam, Team awayTeam,
                  LocalDateTime kickoffAt, MatchStatus status, Integer homeScore, Integer awayScore, String stadium) {
        this.externalId = externalId;
        this.season = season;
        this.round = round;
        this.homeTeam = homeTeam;
        this.awayTeam = awayTeam;
        this.kickoffAt = kickoffAt;
        this.status = status;
        this.homeScore = homeScore;
        this.awayScore = awayScore;
        this.stadium = stadium;
    }

    public static Match create(Long externalId, Integer season, String round, Team homeTeam, Team awayTeam,
                               LocalDateTime kickoffAt, MatchStatus status,
                               Integer homeScore, Integer awayScore, String stadium) {
        return new Match(externalId, season, round, homeTeam, awayTeam, kickoffAt, status, homeScore, awayScore, stadium);
    }

    /** 일정 변경, 경기 결과 반영 */
    public void update(String round, LocalDateTime kickoffAt, MatchStatus status,
                       Integer homeScore, Integer awayScore, String stadium) {
        this.round = round;
        this.kickoffAt = kickoffAt;
        this.status = status;
        this.homeScore = homeScore;
        this.awayScore = awayScore;
        this.stadium = stadium;
    }
}
