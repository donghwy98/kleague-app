package com.kleague.api.dto;

import com.kleague.domain.Standing;

import java.io.Serializable;

public record StandingDto(
        String groupName,
        int rank,
        TeamSummary team,
        int played,
        int win,
        int draw,
        int lose,
        int goalsFor,
        int goalsAgainst,
        int goalDifference,
        int points,
        String form
) implements Serializable {
    public static StandingDto from(Standing s) {
        return new StandingDto(s.getGroupName(), s.getRanking(), TeamSummary.from(s.getTeam()),
                s.getPlayed(), s.getWin(), s.getDraw(), s.getLose(),
                s.getGoalsFor(), s.getGoalsAgainst(), s.getGoalDifference(), s.getPoints(), s.getForm());
    }
}
