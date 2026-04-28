package com.demo.memberservice.repository;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.Optional;

@Repository
public class RefreshTokenRepository {

    private final StringRedisTemplate redisTemplate;

    public RefreshTokenRepository(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    // 재발급 토근 Redis에 저장 > Redis는 TTL(Time to Live) 데이터 관리 적합
    public void save(Long memberId, String refreshToken, long refreshExpirationMillis) {
        redisTemplate.opsForValue().set(
                key(memberId),
                refreshToken,
                Duration.ofMillis(refreshExpirationMillis)
        );
    }

    public Optional<String> findByMemberId(Long memberId) {
        return Optional.ofNullable(redisTemplate.opsForValue().get(key(memberId)));
    }

    public void delete(Long memberId) {
        redisTemplate.delete(key(memberId));
    }

    private String key(Long memberId) {
        return "refresh:" + memberId;
    }
}
