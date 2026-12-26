package com.kleague.repository;

import com.kleague.domain.MatchStatus;
import com.kleague.domain.Prediction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PredictionRepository extends JpaRepository<Prediction, Long> {

    Optional<Prediction> findByUserIdAndMatchId(Long userId, Long matchId);

    @Query(value = """
            select p from Prediction p
            join fetch p.match m
            join fetch m.homeTeam
            join fetch m.awayTeam
            where p.user.id = :userId
            order by m.kickoffAt desc
            """,
            countQuery = "select count(p) from Prediction p where p.user.id = :userId")
    Page<Prediction> findPageByUserId(@Param("userId") Long userId, Pageable pageable);

    //경기는 끝났는데 아직 채점 안 된 예측
    @Query("""
            select p from Prediction p
            join fetch p.match m
            where p.points is null
                and m.status = :status
                and m.homeScore is not null
                and m.awayScore is not null
            """)
    List<Prediction> findUnscored(@Param("status") MatchStatus status);

    @Query("""
            select u.id as userId, u.nickname as nickname,
                sum(p.points) as totalPoints, count(p) as predictionCount
            from Prediction p
            join p.user u
            join p.match m
            where m.season = :season and p.points is not null
            group by u.id, u.nickname
            order by sum(p.points) desc, count(p) asc
            """)
    List<RankingRow> findRanking(@Param("season") Integer season, Pageable pageable);
}
