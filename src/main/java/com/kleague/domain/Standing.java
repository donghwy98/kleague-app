package com.kleague.domain;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * K리그는 시즌 후반에 파이널A/B로 나뉘어서, 같은 팀이 그룹별로 다른 순위를 가질 수 있어요.
 * 그래서 (시즌, 그룹, 팀)을 유니크 키로 잡았어요.
 * RANK, GROUP은 MySQL 예약어라 ranking, group_name으로 이름을 바꿨어요.
 */
@Entity
@Table(name = "standing",
        uniqueConstraints = @UniqueConstraint(name = "uk_standing_season_group_team",
                columnNames = {"season", "group_name", "team_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Standing {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Integer season;

    @Column(name = "group_name", nullable = false, length = 100)
    private String groupName;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @Column(nullable = false)
    private int ranking;

    private int played;
    private int win;
    private int draw;
    private int lose;
    private int goalsFor;
    private int goalsAgainst;
    private int points;

    @Column(length = 10)
    private String form;

    @Column(nullable = false)
    private LocalDateTime syncedAt;

    public static Standing create(Integer season, String groupName, Team team) {
        Standing standing = new Standing();
        standing.season = season;
        standing.groupName = groupName;
        standing.team = team;
        return standing;
    }

    public void update(int ranking, int played, int win, int draw, int lose,
                       int goalsFor, int goalsAgainst, int points, String form, LocalDateTime syncedAt) {
        this.ranking = ranking;
        this.played = played;
        this.win = win;
        this.draw = draw;
        this.lose = lose;
        this.goalsFor = goalsFor;
        this.goalsAgainst = goalsAgainst;
        this.points = points;
        this.form = form;
        this.syncedAt = syncedAt;
    }

    public int getGoalDifference() {
        return goalsFor - goalsAgainst;
    }
}
