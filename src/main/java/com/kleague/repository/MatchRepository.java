package com.kleague.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kleague.domain.Match;

public interface MatchRepository extends JpaRepository<Match, Long> {

    List<Match> findAllByExternalIdIn(Collection<Long> externalIds);

    /** join fetch로 팀을 함께 가져와 N+1 문제를 막아요. */
    @Query("""
            select m from Match m
            join fetch m.homeTeam
            join fetch m.awayTeam
            where m.kickoffAt >= :from and m.kickoffAt < :to
            order by m.kickoffAt
            """)
    List<Match> findAllByKickoffBetween(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("""
            select m from Match m
            join fetch m.homeTeam
            join fetch m.awayTeam
            where m.season = :season
              and (m.homeTeam.id = :teamId or m.awayTeam.id = :teamId)
            order by m.kickoffAt
            """)
    List<Match> findTeamMatches(@Param("teamId") Long teamId, @Param("season") Integer season);

    @Query("""
            select m from Match m
            join fetch m.homeTeam
            join fetch m.awayTeam
            where m.id = :matchId
            """)
    Optional<Match> findByIdWithTeams(@Param("matchId") Long matchId);
}
