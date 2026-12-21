package com.kleague.domain;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 직관 기록: 사용자가 경기장에서 직접 본 경기.
 * (user_id, match_id) 유니크 제약으로 같은 경기를 두 번 기록하지 못하게 막아요.
 * 이 유니크 인덱스는 user_id가 앞에 있어서 "내 직관 기록" 조회에도 그대로 쓰여요.
 */
@Entity
@Table(name = "attendance",
        uniqueConstraints = @UniqueConstraint(name = "uk_attendance_user_match", columnNames = {"user_id", "match_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Attendance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @Column(length = 50)
    private String seat;

    @Column(length = 500)
    private String memo;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public static Attendance create(User user, Match match, String seat, String memo, LocalDateTime now) {
        Attendance attendance = new Attendance();
        attendance.user = user;
        attendance.match = match;
        attendance.seat = seat;
        attendance.memo = memo;
        attendance.createdAt = now;
        attendance.updatedAt = now;
        return attendance;
    }

    public void update(String seat, String memo, LocalDateTime now) {
        this.seat = seat;
        this.memo = memo;
        this.updatedAt = now;
    }
}
