package com.kleague.api;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kleague.api.dto.AttendanceCreateRequest;
import com.kleague.api.dto.AttendanceResponse;
import com.kleague.api.dto.AttendanceStatsResponse;
import com.kleague.api.dto.AttendanceStatsResponse.StadiumVisitDto;
import com.kleague.api.dto.AttendanceUpdateRequest;
import com.kleague.api.dto.PageResponse;
import com.kleague.api.dto.TeamSummary;
import com.kleague.common.BadRequestException;
import com.kleague.common.ConflictException;
import com.kleague.common.NotFoundException;
import com.kleague.domain.Attendance;
import com.kleague.domain.Match;
import com.kleague.domain.MatchStatus;
import com.kleague.domain.Team;
import com.kleague.domain.User;
import com.kleague.repository.AttendanceRepository;
import com.kleague.repository.MatchRepository;
import com.kleague.repository.TeamRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AttendanceService {

    private static final int MAX_PAGE_SIZE = 50;
    private static final int TOP_STADIUM_COUNT = 3;

    private final AttendanceRepository attendanceRepository;
    private final MatchRepository matchRepository;
    private final TeamRepository teamRepository;
    private final UserService userService;
    private final Clock clock;

    @Transactional
    public AttendanceResponse create(Long userId, AttendanceCreateRequest request) {
        User user = userService.findUser(userId);
        Match match = matchRepository.findByIdWithTeams(request.matchId())
                .orElseThrow(() -> new NotFoundException("경기를 찾을 수 없습니다: " + request.matchId()));

        LocalDateTime now = LocalDateTime.now(clock);
        if (match.getKickoffAt().isAfter(now)) {
            throw new BadRequestException("아직 시작하지 않은 경기는 직관 기록을 남길 수 없습니다.");
        }
        if (attendanceRepository.existsByUserIdAndMatchId(userId, match.getId())) {
            throw new ConflictException("이미 직관 기록이 있는 경기입니다.");
        }

        Attendance attendance = Attendance.create(user, match, request.seat(), request.memo(), now);
        return AttendanceResponse.from(attendanceRepository.save(attendance));
    }

    public PageResponse<AttendanceResponse> getMyAttendances(Long userId, int page, int size) {
        PageRequest pageRequest = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE));
        return PageResponse.from(attendanceRepository.findPageByUserId(userId, pageRequest)
                .map(AttendanceResponse::from));
    }

    @Transactional
    public AttendanceResponse update(Long userId, Long attendanceId, AttendanceUpdateRequest request) {
        Attendance attendance = findMine(userId, attendanceId);
        attendance.update(request.seat(), request.memo(), LocalDateTime.now(clock));
        return AttendanceResponse.from(attendance);
    }

    @Transactional
    public void delete(Long userId, Long attendanceId) {
        attendanceRepository.delete(findMine(userId, attendanceId));
    }

    /**
     * teamId를 주면 그 팀 기준, 안 주면 내 응원팀 기준으로 승·무·패를 계산해요.
     * 둘 다 없으면 전체 횟수와 경기장 통계만 돌려줘요.
     */
    public AttendanceStatsResponse getStats(Long userId, Long teamId) {
        User user = userService.findUser(userId);
        Team team = resolveTeam(user, teamId);
        List<Attendance> attendances = attendanceRepository.findAllWithMatchByUserId(userId);

        int win = 0;
        int draw = 0;
        int lose = 0;
        if (team != null) {
            for (Attendance attendance : attendances) {
                Match match = attendance.getMatch();
                Integer result = resultFor(match, team);
                if (result == null) {
                    continue;
                }
                if (result > 0) {
                    win++;
                } else if (result == 0) {
                    draw++;
                } else {
                    lose++;
                }
            }
        }

        int teamMatchCount = win + draw + lose;
        Double winRate = teamMatchCount == 0 ? null : Math.round(win * 1000.0 / teamMatchCount) / 10.0;

        List<StadiumVisitDto> topStadiums = attendanceRepository.countVisitsByStadium(userId).stream()
                .limit(TOP_STADIUM_COUNT)
                .map(visit -> new StadiumVisitDto(visit.getStadium(), visit.getVisits()))
                .toList();

        return new AttendanceStatsResponse(attendances.size(), team == null ? null : TeamSummary.from(team),
                teamMatchCount, win, draw, lose, winRate, topStadiums);
    }

    private Attendance findMine(Long userId, Long attendanceId) {
        // 남의 기록이면 "없다"고 응답해요. 403을 주면 그 id의 기록이 존재한다는 걸 알려 주게 돼요.
        return attendanceRepository.findByIdAndUserId(attendanceId, userId)
                .orElseThrow(() -> new NotFoundException("직관 기록을 찾을 수 없습니다: " + attendanceId));
    }

    private Team resolveTeam(User user, Long teamId) {
        if (teamId != null) {
            return teamRepository.findById(teamId)
                    .orElseThrow(() -> new NotFoundException("팀을 찾을 수 없습니다: " + teamId));
        }
        return user.getFavoriteTeam();
    }

    /** 기준 팀 입장에서의 득실차. 그 팀 경기가 아니거나 끝나지 않았으면 null */
    private static Integer resultFor(Match match, Team team) {
        if (match.getStatus() != MatchStatus.FINISHED
                || match.getHomeScore() == null || match.getAwayScore() == null) {
            return null;
        }
        if (match.getHomeTeam().getId().equals(team.getId())) {
            return match.getHomeScore() - match.getAwayScore();
        }
        if (match.getAwayTeam().getId().equals(team.getId())) {
            return match.getAwayScore() - match.getHomeScore();
        }
        return null;
    }
}
