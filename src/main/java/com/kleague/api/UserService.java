package com.kleague.api;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kleague.api.dto.UserResponse;
import com.kleague.common.NotFoundException;
import com.kleague.domain.Team;
import com.kleague.domain.User;
import com.kleague.repository.TeamRepository;
import com.kleague.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final TeamRepository teamRepository;

    public UserResponse getMe(Long userId) {
        return UserResponse.from(findUser(userId));
    }

    @Transactional
    public UserResponse changeFavoriteTeam(Long userId, Long teamId) {
        User user = findUser(userId);
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new NotFoundException("팀을 찾을 수 없습니다: " + teamId));
        user.changeFavoriteTeam(team);
        return UserResponse.from(user);
    }

    public User findUser(Long userId) {
        // 토큰은 유효한데 탈퇴 등으로 사용자가 없는 경우
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("사용자를 찾을 수 없습니다."));
    }
}
