# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Note on repo layout

This repo (`taskflow_server`) is one of two independently git-managed projects under a shared parent directory (`taskflow/`) that has no root git repo. See `../CLAUDE.md` for how the backend and frontend (`../taskflow_frontend/`) fit together and for the overall deployment picture.

## Commands

No Maven wrapper is present; use a system `mvn`. Requires Java 21.

```bash
mvn spring-boot:run                          # run locally on :8080 (needs Postgres — see docker-compose.yml)
mvn test                                     # full test suite (JUnit 5 + Mockito, H2 in-memory DB)
mvn test -Dtest=AuthServiceTest              # single test class
mvn test -Dtest=AuthServiceTest#loginSuccess # single test method
mvn clean package                            # build jar
```

Local setup: copy `src/main/resources/application.yml.example` → `application.yml` (gitignored) and `.env.example` → `.env`, filling in DB password, JWT secret, Google OAuth2 client id/secret, Cloudinary credentials, and Gmail SMTP creds. Tests run against `application-test.yml` (H2, `create-drop`), so they need none of this.

To run Postgres locally: `docker-compose up db` (the `backend` service in `docker-compose.yml` is an alternative to `mvn spring-boot:run` — both talk to the same `db` service, don't run both against the same port).

## Deployment

Deployed to Azure App Service via Azure Container Registry. Full pipeline (build a `linux/amd64` image even on Apple Silicon, push, restart, verify, troubleshoot common failures like ACR pull errors or DB auth mismatches) is codified in `.claude/skills/deploy-server/SKILL.md` — use that skill rather than reinventing the steps.

## Architecture

Standard layered Spring Boot app under `com.taskflow`: `controller` → `service` → `repository`, with `entity` (JPA), `dto/request` + `dto/response`, and `mapper` (MapStruct) translating between entities and DTOs. Controllers hold no business logic; services own authorization checks and are `@Transactional` where needed.

**Domain model**: `User` owns/joins `Project`s through `ProjectMember` (composite key `ProjectMemberId`, role is `OWNER` or `MEMBER` via `ProjectRole`). Each `Project` has `Task`s, each `Task` has `Comment`s. Authorization checks in the service layer (e.g. `ProjectService`) gate mutations on project membership/role, not just authentication.

**Auth is dual-mode**, and both paths converge on the same JWT issuance so downstream request handling doesn't care how the user logged in:
- Password login: `AuthController` → `AuthService`, JWT issued via `JwtService` (jjwt), validated per-request by `JwtAuthFilter` (`OncePerRequestFilter`). Refresh tokens are persisted (`RefreshToken` entity) so they can be revoked on logout.
- OAuth2 (Google): `CustomOAuth2UserService` + `OAuth2AuthenticationSuccessHandler`, wired in `SecurityConfig`. On success it still issues the app's own JWTs.
- `CurrentUserResolver` pulls the authenticated principal (by email, from `SecurityContextHolder`) and resolves it to a `User`/`UUID` — use it in services instead of threading the user through every call chain.
- Password reset flow (`PasswordResetToken` + `EmailService`) sends reset links via Gmail SMTP; token expiry is `app.reset-token-expiry-ms`.

**Real-time**: WebSocket/STOMP under `/ws` (`WebSocketConfig`, `WebSocketAuthInterceptor`, `WebSocketEventListener`) with a simple broker on `/topic` — used for pushing live task/board updates rather than polling. `WebSocketAuthInterceptor` authenticates the STOMP `CONNECT` frame using the same JWT scheme as HTTP.

**File uploads**: `CloudinaryService` wraps the Cloudinary SDK for avatar/attachment uploads (5MB max via `spring.servlet.multipart`).

**Schema migrations**: Flyway (`src/main/resources/db/migration/V1__init_schema.sql`, `V2__add_oauth2_support.sql`, `V3__add_password_reset_tokens.sql`) is the source of truth for the DB schema — `ddl-auto: validate`, so schema changes must go through a new `Vn__*.sql` file, not entity annotation changes alone.

**Errors**: `GlobalExceptionHandler` (`@ControllerAdvice`) maps `ResourceNotFoundException` / `BadRequestException` / `ConflictException` / `ForbiddenException` to a consistent JSON error shape.

**API docs**: springdoc-openapi is wired (`OpenApiConfig`); Swagger UI at `/swagger-ui.html`, raw spec at `/v3/api-docs` — both are permitted without auth in `SecurityConfig`, useful for a quick liveness check post-deploy.

**CORS**: currently `setAllowedOriginPatterns(List.of("*"))` with credentials allowed in `SecurityConfig` — broader than the `cors.allowed-origins` / `CORS_ALLOWED_ORIGINS` property that's actually configured per-env; be aware if tightening this.

## Config surface

Config keys (see `application.yml.example` / `.env.example`) live under `spring.datasource.*`, `jwt.*`, `cors.allowed-origins`, `cloudinary.*`, `spring.security.oauth2.client.registration.google.*`, and `spring.mail.*`. All are environment-variable driven with dev defaults, letting the same jar run locally, in `docker-compose`, and on Azure App Service without code changes.
