package com.kleague.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kleague.domain.Team;

public interface TeamRepository extends JpaRepository<Team, Long> {

    Optional<Team> findByExternalId(Long externalId);

    List<Team> findAllByExternalIdIn(Collection<Long> externalIds);

    List<Team> findAllByOrderByNameAsc();
}
