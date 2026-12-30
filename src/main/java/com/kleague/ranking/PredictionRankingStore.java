package com.kleague.ranking;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class PredictionRankingStore {

    private static final String KEY_PREFIX = "ranking:prediction:";

    private final StringRedisTemplate redisTemplate;

    public void addPoints(int season, Long userId, int points) {
        redisTemplate.opsForZSet().incrementScore(key(season), String.valueOf(userId), points);
    }

    // 점수가 높은 순으로 상위 size명
    public List<Entry> top(int season, int size) {
        Set<ZSetOperations.TypedTuple<String>> tuples =
                redisTemplate.opsForZSet().reverseRangeWithScores(key(season), 0, size - 1);
        if(tuples == null) {
            return List.of();
        }
        return tuples.stream()
                .map(tuple -> new Entry(Long.valueOf(tuple.getValue()),
                        tuple.getScore() == null ? 0 : tuple.getScore().longValue()))
                .toList();
    }

    public Optional<Entry> find(int season, Long userId) {
        Double score = redisTemplate.opsForZSet().score(key(season), String.valueOf(userId));
        return score == null ? Optional.empty() : Optional.of(new Entry(userId, score.longValue()));
    }

    // 나보다 점수가 높은 사람 수 + 1 = 내 등수 (동점이면 같은 등수)
    public long rankOf(int season, long points) {
        Long higher = redisTemplate.opsForZSet().count(key(season), points + 1, Double.POSITIVE_INFINITY);
        return (higher == null ? 0 : higher) + 1;
    }

    public boolean exists(int season) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(key(season)));
    }

    // DB 기준으로 랭킹 재생성
    // 도중에 빈 랭킹이 보이지 않도록, 임시 키에 먼저 다 채운 뒤 이름 변경
    public void rebuild(int season, List<Entry> entries) {
        String key = key(season);
        String tempKey = key + ":rebuilding";
        redisTemplate.delete(tempKey);
        if (entries.isEmpty()) {
            redisTemplate.delete(key);
            return;
        }
        entries.forEach(entry ->
                redisTemplate.opsForZSet().add(tempKey, String.valueOf(entry.userId()), entry.points()));
        redisTemplate.rename(tempKey, key);
    }

    private static String key(int season) {
        return KEY_PREFIX + season;
    }

    public record Entry(Long userId, long points) {
    }
}
