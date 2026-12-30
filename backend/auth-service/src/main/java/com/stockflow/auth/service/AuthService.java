package com.stockflow.auth.service;

import com.stockflow.auth.config.AuthProperties;
import com.stockflow.auth.domain.AuthEventType;
import com.stockflow.auth.domain.Permission;
import com.stockflow.auth.domain.RefreshToken;
import com.stockflow.auth.domain.Role;
import com.stockflow.auth.domain.User;
import com.stockflow.auth.dto.AuthResponse;
import com.stockflow.auth.dto.LoginRequest;
import com.stockflow.auth.dto.UserProfileResponse;
import com.stockflow.auth.exception.AuthException;
import com.stockflow.auth.repository.RefreshTokenRepository;
import com.stockflow.auth.repository.UserRepository;
import com.stockflow.auth.security.JwtTokenProvider;
import com.stockflow.auth.security.LoginRateLimiter;
import com.stockflow.auth.security.TokenHashUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuthProperties authProperties;
    private final AuthAuditService auditService;
    private final LoginRateLimiter loginRateLimiter;

    public AuthService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            AuthProperties authProperties,
            AuthAuditService auditService,
            LoginRateLimiter loginRateLimiter
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.authProperties = authProperties;
        this.auditService = auditService;
        this.loginRateLimiter = loginRateLimiter;
    }

    public record LoginResult(AuthResponse response, String rawRefreshToken) {
    }

    @Transactional
    public LoginResult login(LoginRequest request, String clientIp, String userAgent) {
        String normalizedEmail = request.email().trim().toLowerCase();
        String rateKey = normalizedEmail + "|" + (clientIp == null ? "unknown" : clientIp);

        if (!loginRateLimiter.tryAcquire(rateKey)) {
            auditService.record(null, normalizedEmail, AuthEventType.LOGIN_RATE_LIMITED,
                    false, clientIp, userAgent, "Too many login attempts");
            throw new AuthException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "AUTH_RATE_LIMITED",
                    "Too many login attempts. Please wait before trying again."
            );
        }

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail).orElse(null);
        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            auditService.record(
                    user == null ? null : user.getId(),
                    normalizedEmail,
                    AuthEventType.LOGIN_FAILED,
                    false,
                    clientIp,
                    userAgent,
                    "Invalid credentials"
            );
            throw new AuthException(
                    HttpStatus.UNAUTHORIZED,
                    "AUTH_INVALID_CREDENTIALS",
                    "Invalid email or password."
            );
        }

        if (!user.isActive()) {
            auditService.record(
                    user.getId(),
                    user.getEmail(),
                    AuthEventType.LOGIN_BLOCKED_DISABLED,
                    false,
                    clientIp,
                    userAgent,
                    "Account status: " + user.getStatus()
            );
            throw new AuthException(
                    HttpStatus.FORBIDDEN,
                    "AUTH_ACCOUNT_DISABLED",
                    "Your account is disabled or locked. Please contact an administrator."
            );
        }

        loginRateLimiter.reset(rateKey);

        String familyId = UUID.randomUUID().toString();
        String rawRefreshToken = issueAndPersistRefreshToken(user, familyId, clientIp, userAgent).rawToken();
        AuthResponse response = buildAuthResponse(user);

        auditService.record(user.getId(), user.getEmail(), AuthEventType.LOGIN_SUCCESS,
                true, clientIp, userAgent, null);
        log.info("User authenticated successfully: userId={}", user.getId());
        return new LoginResult(response, rawRefreshToken);
    }

    @Transactional(noRollbackFor = AuthException.class)
    public LoginResult refresh(String rawRefreshToken, String clientIp, String userAgent) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new AuthException(
                    HttpStatus.UNAUTHORIZED,
                    "AUTH_REFRESH_MISSING",
                    "Refresh token is missing."
            );
        }

        String tokenHash = TokenHashUtil.sha256Hex(rawRefreshToken);
        RefreshToken stored = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> {
                    auditService.record(null, null, AuthEventType.TOKEN_REFRESH_FAILED,
                            false, clientIp, userAgent, "Unknown refresh token");
                    return new AuthException(
                            HttpStatus.UNAUTHORIZED,
                            "AUTH_REFRESH_INVALID",
                            "Refresh token is invalid."
                    );
                });

        User user = stored.getUser();
        Instant now = Instant.now();

        if (stored.isRevoked()) {
            // Replay attack detected: revoke the entire token family immediately
            refreshTokenRepository.revokeFamily(stored.getFamilyId(), now);
            auditService.record(user.getId(), user.getEmail(), AuthEventType.TOKEN_REFRESH_REUSE_DETECTED,
                    false, clientIp, userAgent, "Revoked refresh token reused; family invalidated");
            log.warn("Refresh token reuse detected for userId={}, familyId={}", user.getId(), stored.getFamilyId());
            throw new AuthException(
                    HttpStatus.UNAUTHORIZED,
                    "AUTH_REFRESH_REVOKED",
                    "Session is no longer valid. Please sign in again."
            );
        }

        if (stored.isExpired(now)) {
            stored.revoke(null);
            refreshTokenRepository.save(stored);
            auditService.record(user.getId(), user.getEmail(), AuthEventType.TOKEN_REFRESH_FAILED,
                    false, clientIp, userAgent, "Refresh token expired");
            throw new AuthException(
                    HttpStatus.UNAUTHORIZED,
                    "AUTH_REFRESH_EXPIRED",
                    "Your session has expired. Please sign in again."
            );
        }

        if (!user.isActive()) {
            refreshTokenRepository.revokeFamily(stored.getFamilyId(), now);
            auditService.record(user.getId(), user.getEmail(), AuthEventType.LOGIN_BLOCKED_DISABLED,
                    false, clientIp, userAgent, "Account disabled during refresh");
            throw new AuthException(
                    HttpStatus.FORBIDDEN,
                    "AUTH_ACCOUNT_DISABLED",
                    "Your account is disabled or locked."
            );
        }

        IssuedRefreshToken next = issueAndPersistRefreshToken(user, stored.getFamilyId(), clientIp, userAgent);
        stored.revoke(next.entity().getId());
        refreshTokenRepository.save(stored);

        AuthResponse response = buildAuthResponse(user);
        auditService.record(user.getId(), user.getEmail(), AuthEventType.TOKEN_REFRESHED,
                true, clientIp, userAgent, null);
        return new LoginResult(response, next.rawToken());
    }

    @Transactional
    public void logout(String rawRefreshToken, String clientIp, String userAgent) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        String tokenHash = TokenHashUtil.sha256Hex(rawRefreshToken);
        refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
            if (!token.isRevoked()) {
                token.revoke(null);
                refreshTokenRepository.save(token);
            }
            User user = token.getUser();
            auditService.record(user.getId(), user.getEmail(), AuthEventType.LOGOUT,
                    true, clientIp, userAgent, null);
        });
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getCurrentUser(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AuthException(
                        HttpStatus.NOT_FOUND,
                        "AUTH_USER_NOT_FOUND",
                        "Authenticated user could not be found."
                ));
        if (!user.isActive()) {
            throw new AuthException(
                    HttpStatus.FORBIDDEN,
                    "AUTH_ACCOUNT_DISABLED",
                    "Your account is disabled or locked."
            );
        }
        return toProfile(user);
    }

    @Transactional(readOnly = true)
    public List<UserProfileResponse> listAllUsers() {
        return userRepository.findAll().stream()
                .sorted(Comparator.comparing(User::getCreatedAt))
                .map(this::toProfile)
                .toList();
    }

    private IssuedRefreshToken issueAndPersistRefreshToken(
            User user,
            String familyId,
            String clientIp,
            String userAgent
    ) {
        String rawToken = TokenHashUtil.generateOpaqueToken();
        String tokenHash = TokenHashUtil.sha256Hex(rawToken);
        Instant expiresAt = Instant.now().plusSeconds(authProperties.jwt().refreshTokenTtlSeconds());
        RefreshToken entity = refreshTokenRepository.save(
                new RefreshToken(user, tokenHash, familyId, expiresAt, clientIp, userAgent)
        );
        return new IssuedRefreshToken(rawToken, entity);
    }

    private AuthResponse buildAuthResponse(User user) {
        List<String> roles = extractRoles(user);
        List<String> permissions = extractPermissions(user);
        String accessToken = jwtTokenProvider.generateAccessToken(
                user.getId(),
                user.getEmail(),
                roles,
                permissions
        );
        return new AuthResponse(
                accessToken,
                "Bearer",
                jwtTokenProvider.getAccessTokenTtlSeconds(),
                toProfile(user, roles, permissions)
        );
    }

    private UserProfileResponse toProfile(User user) {
        return toProfile(user, extractRoles(user), extractPermissions(user));
    }

    private UserProfileResponse toProfile(User user, List<String> roles, List<String> permissions) {
        return new UserProfileResponse(
                user.getId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getStatus().name(),
                roles,
                permissions,
                user.getCreatedAt()
        );
    }

    private List<String> extractRoles(User user) {
        return user.getRoles().stream()
                .map(Role::getName)
                .sorted()
                .toList();
    }

    private List<String> extractPermissions(User user) {
        return user.getRoles().stream()
                .flatMap(r -> r.getPermissions().stream())
                .map(Permission::getName)
                .distinct()
                .sorted()
                .toList();
    }

    private record IssuedRefreshToken(String rawToken, RefreshToken entity) {
    }
}
