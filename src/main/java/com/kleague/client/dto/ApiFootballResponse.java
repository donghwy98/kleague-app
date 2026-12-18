package com.kleague.client.dto;

import java.util.List;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * API-Football 공통 응답 형식.
 * errors는 에러가 없으면 빈 배열 [], 있으면 객체 {"token": "..."} 로 와서 JsonNode로 받아요.
 */
public record ApiFootballResponse<T>(
        JsonNode errors,
        Integer results,
        List<T> response
) {
    public boolean hasErrors() {
        return errors != null && !errors.isEmpty();
    }

    public List<T> responseOrEmpty() {
        return response == null ? List.of() : response;
    }
}
