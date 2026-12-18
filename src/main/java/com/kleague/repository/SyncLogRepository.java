package com.kleague.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kleague.domain.SyncLog;

public interface SyncLogRepository extends JpaRepository<SyncLog, Long> {

    @Query("select coalesce(sum(s.requestCount), 0) from SyncLog s where s.startedAt >= :from")
    long sumRequestCountSince(@Param("from") LocalDateTime from);

    List<SyncLog> findTop20ByOrderByStartedAtDesc();
}
