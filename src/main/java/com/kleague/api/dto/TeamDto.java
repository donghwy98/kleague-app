package com.kleague.api.dto;

import com.kleague.domain.Team;

public record TeamDto(Long id, String name, String shortName, String logoUrl, String stadium) {

    public static TeamDto from(Team team) {
        return new TeamDto(team.getId(), team.getName(), team.getShortName(), team.getLogoUrl(), team.getStadium());
    }
}
