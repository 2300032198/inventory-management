package com.stockflow.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockflow.auth.domain.AuthEventType;
import com.stockflow.auth.domain.Role;
import com.stockflow.auth.domain.User;
import com.stockflow.auth.domain.UserStatus;
import com.stockflow.auth.repository.AuthAuditLogRepository;
import com.stockflow.auth.repository.RefreshTokenRepository;
import com.stockflow.auth.repository.RoleRepository;
import com.stockflow.auth.repository.UserRepository;
import com.stockflow.auth.security.LoginRateLimiter;
import com.stockflow.auth.security.TokenHashUtil;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.util.Date;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthServiceIntegrationTest {

    private static final String TEST_SECRET =
            "dGVzdC1vbmx5LWp3dC1zaWduaW5nLWtleS1mb3Itc3RvY2tmbG93LW0xLXVuaXQtaW50ZWdyYXRpb24tdGVzdHM=";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private RefreshTokenRepository refreshTokenRepository;
    @Autowired private AuthAuditLogRepository auditLogRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private LoginRateLimiter loginRateLimiter;

    private User adminUser;
    private User viewerUser;
    private User disabledUser;

    @BeforeEach
    void setUp() {
        auditLogRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
        loginRateLimiter.reset("admin@test.local|127.0.0.1");
        loginRateLimiter.reset("viewer@test.local|127.0.0.1");
        loginRateLimiter.reset("disabled@test.local|127.0.0.1");
        loginRateLimiter.reset("ratelimit@test.local|127.0.0.1");

        Role adminRole = roleRepository.findByName("ROLE_ADMIN").orElseThrow();
        Role viewerRole = roleRepository.findByName("ROLE_VIEWER").orElseThrow();

        adminUser = new User("admin@test.local", passwordEncoder.encode("StrongAdmin#123"), "Admin", "User", UserStatus.ACTIVE);
        adminUser.addRole(adminRole);
        userRepository.save(adminUser);

        viewerUser = new User("viewer@test.local", passwordEncoder.encode("ViewerPass#123"), "View", "Only", UserStatus.ACTIVE);
        viewerUser.addRole(viewerRole);
        userRepository.save(viewerUser);

        disabledUser = new User("disabled@test.local", passwordEncoder.encode("Disabled#123"), "Off", "User", UserStatus.DISABLED);
        disabledUser.addRole(viewerRole);
        userRepository.save(disabledUser);
    }

    @Test
    void successfulLoginReturnsJwtAndHttpOnlyRefreshCookieAndAudits() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "admin@test.local",
                                "password", "StrongAdmin#123"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.email").value("admin@test.local"))
                .andExpect(jsonPath("$.user.roles[0]").value("ROLE_ADMIN"))
                .andExpect(cookie().exists("refresh_token"))
                .andExpect(cookie().httpOnly("refresh_token", true))
                .andReturn();

        // Password is stored hashed, never raw
        User persisted = userRepository.findByEmailIgnoreCase("admin@test.local").orElseThrow();
        assertThat(persisted.getPasswordHash()).isNotEqualTo("StrongAdmin#123");
        assertThat(passwordEncoder.matches("StrongAdmin#123", persisted.getPasswordHash())).isTrue();

        // Refresh token is stored hashed, never raw
        Cookie cookie = result.getResponse().getCookie("refresh_token");
        assertThat(cookie).isNotNull();
        assertThat(refreshTokenRepository.findByTokenHash(cookie.getValue())).isEmpty();
        assertThat(refreshTokenRepository.findByTokenHash(TokenHashUtil.sha256Hex(cookie.getValue()))).isPresent();

        // Audit log recorded
        assertThat(auditLogRepository.findByEmailOrderByCreatedAtDesc("admin@test.local"))
                .anyMatch(l -> l.getEventType() == AuthEventType.LOGIN_SUCCESS && l.isSuccess());
    }

    @Test
    void invalidPasswordAndUnknownUserReturn401() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "admin@test.local",
                                "password", "WrongPassword!"
                        ))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_INVALID_CREDENTIALS"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "nobody@test.local",
                                "password", "SomePass#123"
                        ))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_INVALID_CREDENTIALS"));
    }

    @Test
    void disabledAccountReturns403() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "disabled@test.local",
                                "password", "Disabled#123"
                        ))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("AUTH_ACCOUNT_DISABLED"));
    }

    @Test
    void meEndpointValidatesJwtAndRejectsExpiredOrMissingTokens() throws Exception {
        String accessToken = loginAndExtractToken("admin@test.local", "StrongAdmin#123");

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("admin@test.local"));

        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_UNAUTHORIZED"));

        String expired = Jwts.builder()
                .subject(adminUser.getId())
                .issuer("stockflow-auth")
                .issuedAt(Date.from(Instant.now().minusSeconds(120)))
                .expiration(Date.from(Instant.now().minusSeconds(60)))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(TEST_SECRET)), Jwts.SIG.HS256)
                .compact();

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + expired))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refreshRotatesTokenAndDetectsReplayAttack() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "admin@test.local",
                                "password", "StrongAdmin#123"
                        ))))
                .andExpect(status().isOk())
                .andReturn();

        Cookie initialCookie = loginResult.getResponse().getCookie("refresh_token");
        assertThat(initialCookie).isNotNull();

        MvcResult refreshResult = mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(initialCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(cookie().exists("refresh_token"))
                .andReturn();

        Cookie rotatedCookie = refreshResult.getResponse().getCookie("refresh_token");
        assertThat(rotatedCookie).isNotNull();
        assertThat(rotatedCookie.getValue()).isNotEqualTo(initialCookie.getValue());

        // Reusing the old cookie triggers replay detection & revokes the family
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(initialCookie))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_REFRESH_REVOKED"));

        // Even the rotated cookie from the same family is now invalidated
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(rotatedCookie))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_REFRESH_REVOKED"));
    }

    @Test
    void logoutRevokesRefreshTokenAndClearsCookie() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "admin@test.local",
                                "password", "StrongAdmin#123"
                        ))))
                .andExpect(status().isOk())
                .andReturn();

        Cookie cookie = loginResult.getResponse().getCookie("refresh_token");
        assertThat(cookie).isNotNull();

        mockMvc.perform(post("/api/v1/auth/logout").cookie(cookie))
                .andExpect(status().isNoContent())
                .andExpect(cookie().maxAge("refresh_token", 0));

        mockMvc.perform(post("/api/v1/auth/refresh").cookie(cookie))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void roleAndPermissionBasedAuthorizationEnforced() throws Exception {
        String adminToken = loginAndExtractToken("admin@test.local", "StrongAdmin#123");
        String viewerToken = loginAndExtractToken("viewer@test.local", "ViewerPass#123");

        mockMvc.perform(get("/api/v1/auth/admin/users")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mockMvc.perform(get("/api/v1/auth/admin/users")
                        .header("Authorization", "Bearer " + viewerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("AUTH_FORBIDDEN"));
    }

    @Test
    void inputValidationRejectsMalformedLoginRequest() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "not-an-email",
                                "password", ""
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void rateLimitingBlocksExcessiveLoginAttempts() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "email", "ratelimit@test.local",
                "password", "wrong"
        ));
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isUnauthorized());
        }
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("AUTH_RATE_LIMITED"));
    }

    private String loginAndExtractToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", password
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("accessToken").asText();
    }
}
