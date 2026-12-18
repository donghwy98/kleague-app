package com.kleague.client.dto;

/** 경기·순위 응답 안에 들어 있는 간단한 팀 정보 */
public record TeamRef(Long id, String name, String logo) {
}
