package com.kleague.api;

import java.time.LocalDate;
import java.util.List;

import com.kleague.config.CacheConfig;
import com.kleague.domain.Match;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kleague.api.dto.MatchDto;
import com.kleague.common.NotFoundException;
import com.kleague.repository.MatchRepository;
import com.kleague.repository.TeamRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MatchService {

    private final MatchRepository matchRepository;
    private final TeamRepository teamRepository;

    @Cacheable(cacheNames = CacheConfig.MATCHES_BY_DATE, key = "#date.toString()")
    public List<MatchDto> getMatchesByDate(LocalDate date) {
        return matchRepository.findAllByKickoffBetween(date.atStartOfDay(), date.plusDays(1).atStartOfDay())
                .stream().map(MatchDto::from).toList();
    }

    public List<MatchDto> getTeamMatches(Long teamId, int season) {
        if (!teamRepository.existsById(teamId)) {
            throw new NotFoundException("팀을 찾을 수 없습니다: " + teamId);
        }
        return matchRepository.findTeamMatches(teamId, season).stream().map(MatchDto::from).toList();
    }

    public MatchDto getMatch(Long matchId) {
        Match match = matchRepository.findByIdWithTeams(matchId)
                .orElseThrow(() -> new NotFoundException("경기를 찾을 수 없습니다: " + matchId));
        return MatchDto.from(match);
    }
}
