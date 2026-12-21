package com.kleague.api;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kleague.api.dto.FavoriteTeamRequest;
import com.kleague.api.dto.UserResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "내 정보")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/me")
@RequiredArgsConstructor
public class MeController {

    private final UserService userService;

    @Operation(summary = "내 정보")
    @GetMapping
    public UserResponse me(@AuthenticationPrincipal Jwt jwt) {
        return userService.getMe(Long.valueOf(jwt.getSubject()));
    }

    @Operation(summary = "응원팀 변경")
    @PatchMapping("/favorite-team")
    public UserResponse changeFavoriteTeam(@AuthenticationPrincipal Jwt jwt,
                                           @Valid @RequestBody FavoriteTeamRequest request) {
        return userService.changeFavoriteTeam(Long.valueOf(jwt.getSubject()), request.teamId());
    }
}
