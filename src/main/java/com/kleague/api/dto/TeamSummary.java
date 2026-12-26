package com.kleague.api.dto;

import com.kleague.domain.Team;

import java.io.Serializable;

public record TeamSummary(Long id, String name, String logoUrl) implements Serializable {

    public static TeamSummary from(Team team) {
        return new TeamSummary(team.getId(), team.getName(), team.getLogoUrl());
    }
}
