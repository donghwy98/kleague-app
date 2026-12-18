package com.kleague.client.dto;

/** GET /teams 응답의 response[] 항목 */
public record TeamResponse(TeamInfo team, Venue venue) {

    public record TeamInfo(Long id, String name, String code, String logo) {
    }

    public record Venue(String name, String city) {
    }
}
