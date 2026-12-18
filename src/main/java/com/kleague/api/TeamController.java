package com.kleague.api;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.kleague.api.dto.MatchDto;
import com.kleague.api.dto.TeamDto;
import com.kleague.config.ApiFootballProperties;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "팀")
@RestController
@RequestMapping("/teams")
@RequiredArgsConstructor
public class TeamController {

    private final TeamService teamService;
    private final MatchService matchService;
    private final ApiFootballProperties apiFootballProperties;

    @Operation(summary = "팀 목록")
    @GetMapping
    public List<TeamDto> getTeams() {
        return teamService.getTeams();
    }

    @Operation(summary = "팀별 경기 목록", description = "season을 생략하면 설정된 현재 시즌")
    @GetMapping("/{teamId}/matches")
    public List<MatchDto> getTeamMatches(@PathVariable Long teamId,
                                         @RequestParam(required = false) Integer season) {
        int targetSeason = season != null ? season : apiFootballProperties.season();
        return matchService.getTeamMatches(teamId, targetSeason);
    }
}
