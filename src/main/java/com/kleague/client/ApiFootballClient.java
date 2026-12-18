package com.kleague.client;

import java.util.List;
import java.util.function.Function;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriBuilder;

import com.kleague.client.dto.ApiFootballResponse;
import com.kleague.client.dto.FixtureResponse;
import com.kleague.client.dto.StandingsResponse;
import com.kleague.client.dto.TeamResponse;
import com.kleague.config.ApiFootballProperties;

import lombok.extern.slf4j.Slf4j;

/**
 * API-Football 호출만 담당하는 클래스.
 * 메서드 하나 호출 = 실제 API 요청 1회예요. (무료 플랜 하루 100회)
 */
@Slf4j
@Component
public class ApiFootballClient {

    private final RestClient restClient;
    private final ApiFootballProperties properties;

    public ApiFootballClient(RestClient.Builder builder, ApiFootballProperties properties) {
        this.properties = properties;
        this.restClient = builder
                .baseUrl(properties.baseUrl())
                .defaultHeader("x-apisports-key", properties.apiKey() == null ? "" : properties.apiKey())
                .build();
    }

    public List<TeamResponse> fetchTeams(int season) {
        return get("/teams", uri -> uri.queryParam("season", season),
                new ParameterizedTypeReference<ApiFootballResponse<TeamResponse>>() {});
    }

    public List<FixtureResponse> fetchFixtures(int season) {
        return get("/fixtures", uri -> uri.queryParam("season", season)
                        .queryParam("timezone", properties.timezone()),
                new ParameterizedTypeReference<ApiFootballResponse<FixtureResponse>>() {});
    }

    public List<StandingsResponse> fetchStandings(int season) {
        return get("/standings", uri -> uri.queryParam("season", season),
                new ParameterizedTypeReference<ApiFootballResponse<StandingsResponse>>() {});
    }

    private <T> List<T> get(String path,
                            Function<UriBuilder, UriBuilder> params,
                            ParameterizedTypeReference<ApiFootballResponse<T>> type) {
        if (!StringUtils.hasText(properties.apiKey())) {
            throw new ApiFootballException("API 키가 없습니다. 환경 변수 API_FOOTBALL_KEY를 설정하세요.");
        }

        ApiFootballResponse<T> body;
        try {
            body = restClient.get()
                    .uri(builder -> params.apply(builder.path(path)
                                    .queryParam("league", properties.leagueId()))
                            .build())
                    .retrieve()
                    .body(type);
        } catch (RestClientException e) {
            throw new ApiFootballException("API-Football 호출 실패: " + path, e);
        }

        if (body == null) {
            throw new ApiFootballException("API-Football 응답이 비어 있습니다: " + path);
        }
        // API-Football은 키가 틀리거나 한도를 넘어도 HTTP 200에 errors를 담아 보내요.
        if (body.hasErrors()) {
            throw new ApiFootballException("API-Football 에러 응답(" + path + "): " + body.errors());
        }
        log.info("API-Football {} 호출 완료, 결과 {}건", path, body.results());
        return body.responseOrEmpty();
    }
}
