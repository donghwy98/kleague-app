package com.kleague.api;

import java.util.List;

import com.kleague.api.dto.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.kleague.config.ApiFootballProperties;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "예측 게임")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequiredArgsConstructor
public class PredictionController {

    private final PredictionService predictionService;
    private final ApiFootballProperties apiFootballProperties;

    @Operation(summary = "경기 결과 예측 (등록·수정)", description = "킥오프 전까지만 가능")
    @PutMapping("/matches/{matchId}/prediction")
    public PredictionResponse predict(@AuthenticationPrincipal Jwt jwt,
                                      @PathVariable Long matchId,
                                      @Valid @RequestBody PredictionRequest request) {
        return predictionService.predict(Long.valueOf(jwt.getSubject()), matchId, request);
    }

    @Operation(summary = "내 예측 목록")
    @GetMapping("/predictions/me")
    public PageResponse<PredictionResponse> getMine(@AuthenticationPrincipal Jwt jwt,
                                                    @RequestParam(defaultValue = "0") int page,
                                                    @RequestParam(defaultValue = "20") int size) {
        return predictionService.getMine(Long.valueOf(jwt.getSubject()), page, size);
    }

    @Operation(summary = "시즌 예측 랭킹 (상위 20명)")
    @GetMapping("/predictions/ranking")
    public List<RankingResponse> ranking(@RequestParam(required = false) Integer season) {
        return predictionService.getRanking(season != null ? season : apiFootballProperties.season());
    }

    @Operation(summary = "[관리자] 예측 채점 실행")
    @PostMapping("/admin/predictions/score")
    public int score() {
        return predictionService.scoreFinishedMatches();
    }

    @Operation(summary = "내 예측 랭킹 (등수와 점수)")
    @GetMapping("/predictions/ranking/me")
    public MyRankingResponse myRanking(@AuthenticationPrincipal Jwt jwt,
                                       @RequestParam(required = false) Integer season) {
        int targetSeason = season != null ? season : apiFootballProperties.season();
        return predictionService.getMyRanking(Long.valueOf(jwt.getSubject()), targetSeason);
    }

    @Operation(summary = "[관리자] Redis 랭킹을 DB 기준으로 다시 만들기")
    @PostMapping("/admin/predictions/ranking/rebuild")
    public int rebuildRanking(@RequestParam(required = false) Integer season) {
        return predictionService.rebuildRanking(season != null ? season : apiFootballProperties.season());
    }
}