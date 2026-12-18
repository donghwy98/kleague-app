package com.kleague.api;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kleague.api.dto.TeamDto;
import com.kleague.repository.TeamRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TeamService {

    private final TeamRepository teamRepository;

    public List<TeamDto> getTeams() {
        return teamRepository.findAllByOrderByNameAsc().stream().map(TeamDto::from).toList();
    }
}
