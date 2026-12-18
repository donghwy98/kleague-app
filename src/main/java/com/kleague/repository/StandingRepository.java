package com.kleague.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kleague.domain.Standing;

public interface StandingRepository extends JpaRepository<Standing, Long> {

    @Query("""
            select s from Standing s
            join fetch s.team
            where s.season = :season
            order by s.groupName, s.ranking
            """)
    List<Standing> findAllBySeasonWithTeam(@Param("season") Integer season);
}
