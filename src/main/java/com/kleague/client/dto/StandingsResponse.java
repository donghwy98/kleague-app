package com.kleague.client.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

/** GET /standings 응답의 response[] 항목. standings는 그룹별 순위표가 들어 있는 2차원 배열이에요. */
public record StandingsResponse(LeagueStandings league) {

    public record LeagueStandings(Long id, Integer season, List<List<Row>> standings) {
    }

    public record Row(int rank, TeamRef team, int points, String group, String form, Stats all) {
    }

    public record Stats(int played, int win, int draw, int lose, Goals goals) {
    }

    public record Goals(@JsonProperty("for") int goalsFor, int against) {
    }
}
