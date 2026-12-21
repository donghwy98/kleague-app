package com.kleague.api.dto;

import java.util.List;

/**
 * 나의 직관 통계
 * - totalCount: 전체 직관 횟수
 * - team: 기준 팀(응원팀 또는 요청한 팀), 없으면 null
 * - teamMatchCount, win, draw, lose, winRate: 기준 팀이 뛴 "끝난 경기"만으로 계산
 * - topStadiums: 많이 간 경기장 상위 3곳
 */
public record AttendanceStatsResponse(
        int totalCount,
        TeamSummary team,
        int teamMatchCount,
        int win,
        int draw,
        int lose,
        Double winRate,
        List<StadiumVisitDto> topStadiums
) {
    public record StadiumVisitDto(String stadium, long visits) {
    }
}
