package com.kleague.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kleague.domain.Match;
import com.kleague.domain.MatchStatus;
import com.kleague.domain.Team;
import com.kleague.repository.AttendanceRepository;
import com.kleague.repository.MatchRepository;
import com.kleague.repository.TeamRepository;
import com.kleague.repository.UserRepository;

/**
 * 회원가입 → 로그인 → 직관 기록 → 통계까지 실제 HTTP 요청처럼 보내 보는 통합 테스트.
 * 보안 필터(JWT 검증)까지 전부 켜진 상태로 돌아가요.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AttendanceFlowTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired TeamRepository teamRepository;
    @Autowired MatchRepository matchRepository;
    @Autowired UserRepository userRepository;
    @Autowired AttendanceRepository attendanceRepository;

    Team seoul;
    Team ulsan;
    Match seoulWin;     // 서울 2:1 울산 (서울월드컵경기장)
    Match draw;         // 울산 1:1 서울 (문수축구경기장)
    Match future;       // 아직 안 한 경기

    @BeforeEach
    void setUp() {
        seoul = teamRepository.save(Team.create(1L, "FC Seoul", "SEO", null, "서울월드컵경기장"));
        ulsan = teamRepository.save(Team.create(2L, "Ulsan HD", "ULS", null, "문수축구경기장"));
        seoulWin = matchRepository.save(Match.create(101L, 2024, "Regular Season - 1", seoul, ulsan,
                LocalDateTime.of(2024, 3, 1, 14, 0), MatchStatus.FINISHED, 2, 1, "서울월드컵경기장"));
        draw = matchRepository.save(Match.create(102L, 2024, "Regular Season - 2", ulsan, seoul,
                LocalDateTime.of(2024, 3, 9, 16, 30), MatchStatus.FINISHED, 1, 1, "문수축구경기장"));
        future = matchRepository.save(Match.create(103L, 2024, "Regular Season - 3", seoul, ulsan,
                LocalDateTime.now().plusDays(7), MatchStatus.SCHEDULED, null, null, "서울월드컵경기장"));
    }

    @AfterEach
    void tearDown() {
        attendanceRepository.deleteAll();
        userRepository.deleteAll();
        matchRepository.deleteAll();
        teamRepository.deleteAll();
    }

    @Test
    void 가입하고_직관을_기록하면_응원팀_기준_통계가_나온다() throws Exception {
        String token = signupAndLogin("fan@test.com", seoul.getId());

        postAttendance(token, seoulWin.getId()).andExpect(status().isCreated());
        postAttendance(token, draw.getId()).andExpect(status().isCreated());

        mockMvc.perform(get("/attendances/stats").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount").value(2))
                .andExpect(jsonPath("$.team.name").value("FC Seoul"))
                .andExpect(jsonPath("$.win").value(1))
                .andExpect(jsonPath("$.draw").value(1))
                .andExpect(jsonPath("$.lose").value(0))
                .andExpect(jsonPath("$.winRate").value(50.0))
                .andExpect(jsonPath("$.topStadiums.length()").value(2));

        mockMvc.perform(get("/attendances").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].match.id").value(draw.getId().intValue()));  // 최근 경기가 먼저
    }

    @Test
    void 로그인하지_않으면_직관_기록을_남길_수_없다() throws Exception {
        mockMvc.perform(post("/attendances")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("matchId", seoulWin.getId()))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 경기_조회는_로그인_없이도_된다() throws Exception {
        mockMvc.perform(get("/matches/{id}", seoulWin.getId()))
                .andExpect(status().isOk());
    }

    @Test
    void 같은_경기를_두_번_기록하면_409() throws Exception {
        String token = signupAndLogin("fan@test.com", null);

        postAttendance(token, seoulWin.getId()).andExpect(status().isCreated());
        postAttendance(token, seoulWin.getId()).andExpect(status().isConflict());
    }

    @Test
    void 시작하지_않은_경기는_기록할_수_없다() throws Exception {
        String token = signupAndLogin("fan@test.com", null);

        postAttendance(token, future.getId()).andExpect(status().isBadRequest());
    }

    @Test
    void 다른_사람의_기록은_삭제할_수_없다() throws Exception {
        String owner = signupAndLogin("owner@test.com", null);
        String other = signupAndLogin("other@test.com", null);
        String body = postAttendance(owner, seoulWin.getId()).andReturn().getResponse().getContentAsString();
        long attendanceId = objectMapper.readTree(body).get("id").asLong();

        mockMvc.perform(delete("/attendances/{id}", attendanceId).header("Authorization", bearer(other)))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/attendances/{id}", attendanceId).header("Authorization", bearer(owner)))
                .andExpect(status().isNoContent());
    }

    @Test
    void 이미_가입한_이메일이면_409() throws Exception {
        signup("fan@test.com", null).andExpect(status().isCreated());
        signup("FAN@test.com", null).andExpect(status().isConflict());   // 대소문자만 달라도 같은 이메일
    }

    @Test
    void 비밀번호가_틀리면_401() throws Exception {
        signup("fan@test.com", null).andExpect(status().isCreated());

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "fan@test.com", "password", "wrong-password"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 입력값이_잘못되면_어떤_필드가_틀렸는지_알려준다() throws Exception {
        mockMvc.perform(post("/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "not-an-email", "password", "short", "nickname", "팬"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void 일반_사용자는_관리자_API를_호출할_수_없다() throws Exception {
        String userToken = signupAndLogin("fan@test.com", null);
        String adminToken = signupAndLogin("admin@test.com", null);   // 테스트 설정의 admin-emails

        mockMvc.perform(get("/admin/sync/logs").header("Authorization", bearer(userToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/sync/logs").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk());
    }

    // ----- 도우미 -----

    private ResultActions signup(String email, Long favoriteTeamId) throws Exception {
        Map<String, Object> body = new java.util.HashMap<>(Map.of(
                "email", email, "password", "password1234", "nickname", "축구팬"));
        if (favoriteTeamId != null) {
            body.put("favoriteTeamId", favoriteTeamId);
        }
        return mockMvc.perform(post("/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(body)));
    }

    private String signupAndLogin(String email, Long favoriteTeamId) throws Exception {
        signup(email, favoriteTeamId).andExpect(status().isCreated());
        String response = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", "password1234"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode node = objectMapper.readTree(response);
        return node.get("accessToken").asText();
    }

    private ResultActions postAttendance(String token, Long matchId) throws Exception {
        return mockMvc.perform(post("/attendances")
                .header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("matchId", matchId, "seat", "N석", "memo", "최고의 경기"))));
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }
}
