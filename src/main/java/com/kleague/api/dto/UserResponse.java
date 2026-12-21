package com.kleague.api.dto;

import com.kleague.domain.User;
import com.kleague.domain.UserRole;

public record UserResponse(
        Long id,
        String email,
        String nickname,
        TeamSummary favoriteTeam,
        UserRole role
) {
    public static UserResponse from(User user) {
        TeamSummary team = user.getFavoriteTeam() == null ? null : TeamSummary.from(user.getFavoriteTeam());
        return new UserResponse(user.getId(), user.getEmail(), user.getNickname(), team, user.getRole());
    }
}
