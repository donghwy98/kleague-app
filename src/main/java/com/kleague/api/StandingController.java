package com.kleague.api;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.kleague.api.dto.StandingDto;
import com.kleague.config.ApiFootballProperties;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "순위")
@RestController
@RequestMapping("/standings")
@RequiredArgsConstructor
public class StandingController {

    private final StandingService standingService;
    private final ApiFootballProperties apiFootballProperties;

    @Operation(summary = "시즌 순위표", description = "season을 생략하면 설정된 현재 시즌")
    @GetMapping
    public List<StandingDto> getStandings(@RequestParam(required = false) Integer season) {
        int targetSeason = season != null ? season : apiFootballProperties.season();
        return standingService.getStandings(targetSeason);
    }
}
