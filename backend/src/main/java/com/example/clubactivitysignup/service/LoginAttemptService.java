package com.example.clubactivitysignup.service;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 登录失败锁定：同一账号连续失败 5 次后锁定 10 分钟。
 * <p>锁定期内即使密码正确也拒绝；登录成功清零。提供 clearFailures 供测试/运维重置。</p>
 */
@Service
public class LoginAttemptService {

    public static final int MAX_FAILURES = 5;
    public static final Duration LOCK_DURATION = Duration.ofMinutes(10);

    private final Map<String, Attempt> attempts = new ConcurrentHashMap<>();

    public boolean isLocked(String username) {
        Attempt attempt = attempts.get(key(username));
        return attempt != null && attempt.lockedUntil() != null && Instant.now().isBefore(attempt.lockedUntil());
    }

    /** 剩余锁定秒数，未锁定返回 0。 */
    public long remainingSeconds(String username) {
        Attempt attempt = attempts.get(key(username));
        if (attempt == null || attempt.lockedUntil() == null) {
            return 0;
        }
        long seconds = Duration.between(Instant.now(), attempt.lockedUntil()).getSeconds();
        return Math.max(seconds, 0);
    }

    public void recordFailure(String username) {
        attempts.compute(key(username), (k, previous) -> {
            int failures = previous == null ? 1 : previous.failures() + 1;
            Instant lockedUntil = failures >= MAX_FAILURES ? Instant.now().plus(LOCK_DURATION) : null;
            return new Attempt(failures, lockedUntil);
        });
    }

    /** 登录成功或测试重置时清零。 */
    public void clearFailures(String username) {
        attempts.remove(key(username));
    }

    private String key(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }

    private record Attempt(int failures, Instant lockedUntil) {
    }
}
