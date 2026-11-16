package com.yojak.backend.service;

import com.yojak.backend.dto.AuthResponse;
import com.yojak.backend.dto.LoginRequest;
import com.yojak.backend.entity.User;
import com.yojak.backend.exception.AccountLockedException;
import com.yojak.backend.exception.InvalidLoginException;
import com.yojak.backend.repository.UserRepository;
import com.yojak.backend.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final LoginAttemptService loginAttemptService;

    public AuthResponse login(LoginRequest request) {
        String email = request.getEmail();

        long lockedSeconds = loginAttemptService.getRemainingLockSeconds(email);
        if (lockedSeconds > 0) {
            throw new AccountLockedException(lockedSeconds, false);
        }

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            email,
                            request.getPassword()
                    )
            );
        } catch (BadCredentialsException ex) {
            LoginAttemptService.FailureResult result = loginAttemptService.recordFailure(email);

            if (result.locked()) {
                throw new AccountLockedException(result.lockSeconds(), true);
            }
            if (result.userExists()) {
                throw new InvalidLoginException(result.attemptsRemaining());
            }
            throw ex;
        }

        loginAttemptService.recordSuccess(email);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        String token = jwtUtil.generateToken(user.getEmail());

        return new AuthResponse(
                token,
                user.getId(),
                user.getName(),
                user.getEmail()
        );
    }

    public AuthResponse getCurrentUser(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        return new AuthResponse(
                null,
                user.getId(),
                user.getName(),
                user.getEmail()
        );
    }
}