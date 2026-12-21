package com.kleague.api;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kleague.api.dto.LoginRequest;
import com.kleague.api.dto.SignupRequest;
import com.kleague.api.dto.TokenResponse;
import com.kleague.api.dto.UserResponse;
import com.kleague.common.ConflictException;
import com.kleague.common.NotFoundException;
import com.kleague.common.UnauthorizedException;
import com.kleague.config.AppProperties;
import com.kleague.config.JwtTokenProvider;
import com.kleague.domain.Team;
import com.kleague.domain.User;
import com.kleague.domain.UserRole;
import com.kleague.repository.TeamRepository;
import com.kleague.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String LOGIN_FAILED = "이메일 또는 비밀번호가 올바르지 않습니다.";

    private final UserRepository userRepository;
    private final TeamRepository teamRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final AppProperties appProperties;
    private final Clock clock;

    @Transactional
    public UserResponse signup(SignupRequest request) {
        String email = normalize(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("이미 가입된 이메일입니다.");
        }

        Team favoriteTeam = null;
        if (request.favoriteTeamId() != null) {
            favoriteTeam = teamRepository.findById(request.favoriteTeamId())
                    .orElseThrow(() -> new NotFoundException("팀을 찾을 수 없습니다: " + request.favoriteTeamId()));
        }

        UserRole role = appProperties.isAdminEmail(email) ? UserRole.ADMIN : UserRole.USER;
        User user = User.create(email, passwordEncoder.encode(request.password()), request.nickname(),
                favoriteTeam, role, LocalDateTime.now(clock));
        return UserResponse.from(userRepository.save(user));
    }

    /**
     * 이메일이 없을 때와 비밀번호가 틀릴 때 같은 메시지를 줘요.
     * 메시지가 다르면 "이 이메일은 가입되어 있다"는 정보가 새어 나가요.
     */
    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(normalize(request.email()))
                .orElseThrow(() -> new UnauthorizedException(LOGIN_FAILED));
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new UnauthorizedException(LOGIN_FAILED);
        }
        String token = jwtTokenProvider.createToken(user);
        return TokenResponse.bearer(token, jwtTokenProvider.expiration().toSeconds());
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
