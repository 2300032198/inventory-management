# Testing Strategy — StockFlow

## Testing Pyramid
1. **Unit Tests**: Fast, deterministic verification of services, token utilities, password hashing, rate limiting, and validation.
2. **Spring Boot Integration Tests**: Realistic Spring Security filter chains, WebFlux Gateway routing + JWT filters, JPA repositories with Flyway migrations (H2 in MySQL compatibility mode for fast CI/sandbox runs, plus Testcontainers MySQL 8.4 configuration for full container runs).
3. **Frontend Component & Flow Tests**: Vitest + React Testing Library verifying login form validation, auth state transitions, protected routes, logout, and expired-session handling.
4. **End-to-End Tests**: Playwright configuration & login spec ready to verify the full browser → Gateway → AuthService → MySQL flow.

## M1 Coverage Matrix
### AuthService
- Successful login & JWT claims validation
- Incorrect password & unknown user rejection
- Disabled account rejection
- Expired & malformed JWT rejection
- Refresh token rotation & replay/revocation detection
- Logout token revocation
- BCrypt password hashing verification
- Role-based & permission-based endpoint authorization (`@PreAuthorize`)
- Input validation (`@Valid`)
- Flyway schema migration & JPA persistence verification
- Login audit event persistence
- Rate limiting on repeated login failures

### API Gateway
- Public route access (`/api/v1/auth/login`)
- Protected route rejection without token (`401`)
- Valid JWT acceptance & trusted header propagation
- Invalid & expired JWT rejection (`401`)
- Untrusted client `X-User-*` header stripping
- Correlation ID generation & propagation
- Unified error response format
- Rate limiting configuration verification

### React Frontend
- Login page rendering & form validation
- Successful login → redirects to dashboard with user info
- Invalid credentials → displays server error without crashing
- Protected route redirect to `/login` when unauthenticated
- Unauthorized page rendering for insufficient role
- Logout clears memory token and redirects to `/login`
- Expired session handling triggers clean re-auth
- Loading and error states
