package com.kleague.client.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/** GET /fixtures 응답의 response[] 항목 */
public record FixtureResponse(Fixture fixture, League league, Teams teams, Goals goals) {

    public record Fixture(Long id, String date, Status status, Venue venue) {
    }

    public record Status(@JsonProperty("short") String shortCode,
                         @JsonProperty("long") String longName,
                         Integer elapsed) {
    }

    public record Venue(String name, String city) {
    }

    public record League(Long id, Integer season, String round) {
    }

    public record Teams(TeamRef home, TeamRef away) {
    }

    public record Goals(Integer home, Integer away) {
    }
}
