package com.stockflow.auth.controller;

import com.stockflow.auth.config.AuthProperties;
import com.stockflow.auth.dto.AuthResponse;
import com.stockflow.auth.dto.LoginRequest;
import com.stockflow.auth.dto.UserProfileResponse;
import com.stockflow.auth.security.StockFlowPrincipal;
import com.stockflow.auth.service.AuthService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.Arrays;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final AuthProperties authProperties;

    public AuthController(AuthService authService, AuthProperties authProperties) {
        this.authService = authService;
        this.authProperties = authProperties;
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest servletRequest
    ) {
        AuthService.LoginResult result = authService.login(
                request,
                extractClientIp(servletRequest),
                servletRequest.getHeader(HttpHeaders.USER_AGENT)
        );
        ResponseCookie refreshCookie = buildRefreshCookie(
                result.rawRefreshToken(),
                Duration.ofSeconds(authProperties.jwt().refreshTokenTtlSeconds())
        );
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie.toString())
                .body(result.response());
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(HttpServletRequest servletRequest) {
        String rawRefreshToken = extractRefreshCookie(servletRequest);
        AuthService.LoginResult result = authService.refresh(
                rawRefreshToken,
                extractClientIp(servletRequest),
                servletRequest.getHeader(HttpHeaders.USER_AGENT)
        );
        ResponseCookie rotatedCookie = buildRefreshCookie(
                result.rawRefreshToken(),
                Duration.ofSeconds(authProperties.jwt().refreshTokenTtlSeconds())
        );
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, rotatedCookie.toString())
                .body(result.response());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest servletRequest) {
        String rawRefreshToken = extractRefreshCookie(servletRequest);
        authService.logout(
                rawRefreshToken,
                extractClientIp(servletRequest),
                servletRequest.getHeader(HttpHeaders.USER_AGENT)
        );
        ResponseCookie clearedCookie = buildRefreshCookie("", Duration.ZERO);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, clearedCookie.toString())
                .build();
    }

    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> me(@AuthenticationPrincipal StockFlowPrincipal principal) {
        return ResponseEntity.ok(authService.getCurrentUser(principal.userId()));
    }

    private ResponseCookie buildRefreshCookie(String value, Duration maxAge) {
        AuthProperties.Cookie cookieCfg = authProperties.cookie();
        return ResponseCookie.from(cookieCfg.name(), value)
                .httpOnly(true)
                .secure(cookieCfg.secure())
                .sameSite(cookieCfg.sameSite())
                .path(cookieCfg.path())
                .maxAge(maxAge)
                .build();
    }

    private String extractRefreshCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        String cookieName = authProperties.cookie().name();
        return Arrays.stream(cookies)
                .filter(c -> cookieName.equals(c.getName()))
                .map(Cookie::getValue)
                .findFirst()
                .orElse(null);
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
