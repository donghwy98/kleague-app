package com.kleague.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kleague.domain.Attendance;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    boolean existsByUserIdAndMatchId(Long userId, Long matchId);

    /**
     * 내 직관 기록 목록 (페이징).
     * join fetch와 페이징을 함께 쓸 때는 개수를 세는 countQuery를 따로 적어 줘야 해요.
     * (여기서는 ManyToOne만 fetch 하므로 메모리 페이징 문제가 생기지 않아요)
     */
    @Query(value = """
            select a from Attendance a
            join fetch a.match m
            join fetch m.homeTeam
            join fetch m.awayTeam
            where a.user.id = :userId
            order by m.kickoffAt desc
            """,
            countQuery = "select count(a) from Attendance a where a.user.id = :userId")
    Page<Attendance> findPageByUserId(@Param("userId") Long userId, Pageable pageable);

    @Query("""
            select a from Attendance a
            join fetch a.match m
            join fetch m.homeTeam
            join fetch m.awayTeam
            where a.user.id = :userId
            """)
    List<Attendance> findAllWithMatchByUserId(@Param("userId") Long userId);

    @Query("""
            select a from Attendance a
            join fetch a.match m
            join fetch m.homeTeam
            join fetch m.awayTeam
            where a.id = :id and a.user.id = :userId
            """)
    Optional<Attendance> findByIdAndUserId(@Param("id") Long id, @Param("userId") Long userId);

    /** 집계는 DB에서: 경기장별로 묶어서 센 뒤 많이 간 순서로 정렬 */
    @Query("""
            select m.stadium as stadium, count(a) as visits
            from Attendance a
            join a.match m
            where a.user.id = :userId and m.stadium is not null
            group by m.stadium
            order by count(a) desc
            """)
    List<StadiumVisit> countVisitsByStadium(@Param("userId") Long userId);
}
