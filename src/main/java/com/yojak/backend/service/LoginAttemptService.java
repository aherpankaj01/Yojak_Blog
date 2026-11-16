package com.yojak.backend.service;

import com.yojak.backend.entity.User;
import com.yojak.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class LoginAttemptService {

    private final UserRepository userRepository;

    @Value("${app.lockout.max-attempts:5}")
    private int maxAttempts;

    @Value("${app.lockout.durations-minutes:15,30,60}")
    private int[] durationsMinutes;

    @Value("${app.lockout.reset-after-hours:24}")
    private long resetAfterHours;

    public record FailureResult(boolean userExists, boolean locked, int attemptsRemaining, long lockSeconds) {
    }

    @Transactional(readOnly = true)
    public long getRemainingLockSeconds(String email) {
        return userRepository.findByEmail(email)
                .map(user -> remainingSeconds(user, LocalDateTime.now()))
                .orElse(0L);
    }

    @Transactional
    public FailureResult recordFailure(String email) {
        Optional<User> found = userRepository.findByEmailForUpdate(email);

        if (found.isEmpty()) {
            return new FailureResult(false, false, 0, 0);
        }

        User user = found.get();
        LocalDateTime now = LocalDateTime.now();

        long stillLocked = remainingSeconds(user, now);
        if (stillLocked > 0) {
            return new FailureResult(true, true, 0, stillLocked);
        }

        int attempts = user.getFailedLoginAttempts() + 1;

        if (attempts >= maxAttempts) {
            if (user.getLockoutUntil() != null
                    && now.isAfter(user.getLockoutUntil().plusHours(resetAfterHours))) {
                user.setLockoutCount(0);
            }

            int level = Math.min(user.getLockoutCount(), durationsMinutes.length - 1);
            long minutes = durationsMinutes[level];

            user.setLockoutUntil(now.plusMinutes(minutes));
            user.setLockoutCount(user.getLockoutCount() + 1);
            user.setFailedLoginAttempts(0);
            userRepository.save(user);

            return new FailureResult(true, true, 0, minutes * 60);
        }

        user.setFailedLoginAttempts(attempts);
        userRepository.save(user);

        return new FailureResult(true, false, maxAttempts - attempts, 0);
    }

    @Transactional
    public void recordSuccess(String email) {
        userRepository.findByEmail(email).ifPresent(user -> {
            if (user.getFailedLoginAttempts() != 0
                    || user.getLockoutCount() != 0
                    || user.getLockoutUntil() != null) {
                user.setFailedLoginAttempts(0);
                user.setLockoutCount(0);
                user.setLockoutUntil(null);
                userRepository.save(user);
            }
        });
    }

    private long remainingSeconds(User user, LocalDateTime now) {
        if (user.getLockoutUntil() == null) return 0;
        return Math.max(0, Duration.between(now, user.getLockoutUntil()).getSeconds());
    }
}