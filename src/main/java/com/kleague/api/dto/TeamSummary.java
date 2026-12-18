package com.kleague.api.dto;

import com.kleague.domain.Team;

public record TeamSummary(Long id, String name, String logoUrl) {

    public static TeamSummary from(Team team) {
        return new TeamSummary(team.getId(), team.getName(), team.getLogoUrl());
    }
}
