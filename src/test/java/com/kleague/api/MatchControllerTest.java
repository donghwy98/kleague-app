package com.kleague.api;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.kleague.api.dto.MatchDto;
import com.kleague.api.dto.TeamSummary;
import com.kleague.config.AppConfig;
import com.kleague.domain.MatchStatus;

/** 컨트롤러만 띄워서 요청 파라미터 처리와 JSON 응답 형태를 확인하는 테스트 */
@WebMvcTest(MatchController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(AppConfig.class)
class MatchControllerTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean MatchService matchService;

    @Test
    void 날짜로_경기를_조회한다() throws Exception {
        LocalDate date = LocalDate.of(2026, 3, 1);
        given(matchService.getMatchesByDate(date)).willReturn(List.of(
                new MatchDto(1L, 2026, "Regular Season - 1", LocalDateTime.of(2026, 3, 1, 14, 0),
                        MatchStatus.FINISHED,
                        new TeamSummary(1L, "FC Seoul", null), new TeamSummary(2L, "Ulsan HD", null),
                        2, 1, "서울월드컵경기장")));

        mockMvc.perform(get("/matches").param("date", "2026-03-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].homeTeam.name").value("FC Seoul"))
                .andExpect(jsonPath("$[0].homeScore").value(2))
                .andExpect(jsonPath("$[0].status").value("FINISHED"));
    }

    @Test
    void 날짜_형식이_틀리면_400을_반환한다() throws Exception {
        mockMvc.perform(get("/matches").param("date", "2026/03/01"))
                .andExpect(status().isBadRequest());
    }
}
