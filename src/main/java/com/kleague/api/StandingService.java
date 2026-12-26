package com.kleague.api;

import java.util.List;

import com.kleague.config.CacheConfig;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kleague.api.dto.StandingDto;
import com.kleague.repository.StandingRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StandingService {

    private final StandingRepository standingRepository;

    @Cacheable(cacheNames = CacheConfig.STANDINGS, key = "#season")
    public List<StandingDto> getStandings(int season) {
        return standingRepository.findAllBySeasonWithTeam(season).stream().map(StandingDto::from).toList();
    }
}
