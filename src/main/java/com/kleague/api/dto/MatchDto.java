package com.kleague.api.dto;

import java.io.Serializable;
import java.time.LocalDateTime;

import com.kleague.domain.Match;
import com.kleague.domain.MatchStatus;

public record MatchDto(
        Long id,
        Integer season,
        String round,
        LocalDateTime kickoffAt,
        MatchStatus status,
        TeamSummary homeTeam,
        TeamSummary awayTeam,
        Integer homeScore,
        Integer awayScore,
        String stadium
) implements Serializable {
    public static MatchDto from(Match match) {
        return new MatchDto(match.getId(), match.getSeason(), match.getRound(), match.getKickoffAt(),
                match.getStatus(), TeamSummary.from(match.getHomeTeam()), TeamSummary.from(match.getAwayTeam()),
                match.getHomeScore(), match.getAwayScore(), match.getStadium());
    }
}
