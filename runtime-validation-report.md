# Runtime Validation Report

**Generated:** 2026-12-01 19:14 +05:30
**Target:** `C:\Users\namra\OneDrive\Desktop\SmartEngineeringRoadmap`

## Summary

| Check | Status | Exit code | Evidence |
|---|---|---:|---|
| Database connectivity | BLOCKED | N/A | MySQL service is running and TCP 3306 is open; `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` are missing from the execution environment, so authentication was not verified. |
| Backend package | PASS | 0 | `mvn -f backend\pom.xml -DskipTests package`; Boot JAR built with tests intentionally skipped. |
| Backend test-source compilation | PASS | 0 | `mvn -f backend\pom.xml test-compile`; production and test sources compiled. |
| Backend tests | FAIL | 1 | 12 tests, 0 assertion failures, 12 errors. MySQL rejected the unresolved `${DB_USERNAME}` value because the required environment variables were unavailable. |
| Frontend package in workspace | PASS | 0 | `mvn -f desktop-frontend\pom.xml package`. |
| Frontend clean package in workspace | FAIL | 1 | Maven clean could not delete a Microsoft Cloud Files reparse-point directory under OneDrive. The original inherited ACL was restored after the scoped ACL attempt did not help. |
| Frontend clean package in isolated copy | PASS | 0 | The same POM and 24 Java sources copied to a temporary directory outside OneDrive; `clean package` succeeded. The temporary copy was removed. |
| JavaFX launch and unauthenticated UI | PASS | 0 | `mvn -f desktop-frontend\pom.xml javafx:run` returned exit 0. A visible login window and registration mode were observed; the window closed and launcher exited. |
| Authenticated GUI workflow | BLOCKED | N/A | No backend session could be established without database credentials. No account credentials were entered. |
| Backend restart with active token | BLOCKED | N/A | Backend could not be started and authenticated; the existing in-memory store test is not a real process restart. |
| Demo user-ID scan | PASS | 0 | No hardcoded demo/current user IDs found in production Java sources. |
| Whitespace validation | PASS | 0 | Final `git diff --check` and whitespace scan of untracked reports/tests both passed. |

**Overall:** INCOMPLETE – BLOCKERS REMAIN. Source compilation, isolated clean packaging, and visible JavaFX login/registration screens are verified. DB-backed behavior, authenticated GUI navigation, two-account runtime isolation, and real process restart remain blocked by missing DB configuration.

## JavaFX Launch Findings

`Main` follows the JavaFX lifecycle (`Application.launch`, `start(Stage)`, scene setup, and `stage.show()`), and `desktop-frontend/pom.xml` configures `javafx-maven-plugin` with `com.smartengineering.desktop.Main`. The generic Java debugger had previously reported startup without producing a visible window. The configured Maven JavaFX launcher did produce a visible window in this run: the login screen and registration-mode form were observed, then the window closed and Maven exited 0. This identifies the reliable launch path; no production launch-code change was needed.

No registration form was submitted and no account or credential was created. Dashboard navigation, logout with a live session, and re-login were not exercised because the backend could not authenticate to MySQL.

## Requirement Checklist

| Requirement | Status | Evidence / blocker |
|---|---|---|
| Current datasource config has no hardcoded credentials | PASS | URL uses a local MySQL default; username/password are environment placeholders. |
| Rotate password previously committed to Git history | BLOCKED | User selected a scoped account/secure configuration; environment variables are still absent. Do not recover/reuse the historical secret. |
| MySQL service connectivity | PARTIAL | Service running; TCP 3306 open. Credential-based DB connection not verified. |
| Backend startup, health, auth, logout | BLOCKED | DB variables unavailable; port 8080 was closed at baseline. |
| User identity and ownership enforcement | SOURCE-REVIEWED | Production controllers compare requested user ID with the authenticated principal; runtime tests could not execute. |
| Remove demo user IDs | PASS | Scoped production-source search found no hardcoded demo IDs. |
| Two-account data isolation | BLOCKED | Integration tests exist, but current DB-backed test run failed during application-context initialization. |
| JavaFX login and registration screens | PASS | Observed in the visible JavaFX window. |
| Dashboard, roadmap, resources, schedule, progress UI | BLOCKED | Requires authenticated session; not navigated. |
| Logout, re-login, window-close invalidation | BLOCKED | No live backend session was available. |
| Real backend process restart with active token | BLOCKED | Requires successful DB startup and authentication. Existing in-memory store test is not process-level evidence. |
| Frontend clean build | PASS in isolated copy / FAIL in workspace | Source build succeeds outside OneDrive; workspace `target` contains a cloud reparse point that Maven clean cannot delete. |
| Step 14.8 full GUI/module verification | BLOCKED | API/UI live end-to-end flows cannot be executed without configured DB credentials and an authenticated session. |

## Changes Implemented

- `desktop-frontend/src/main/java/com/smartengineering/desktop/Main.java`
  - Tracks the active authenticated session.
  - Intercepts normal window close and waits for backend logout before closing.
  - Prevents duplicate logout requests and displays logout errors.
  - Adds a shutdown fallback that reports logout failures instead of silently ignoring them.
- `backend/src/main/resources/application.properties`
  - Replaces inline datasource credentials with `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` environment variables.
  - Exposes only the minimal health endpoint and suppresses health details.
- `backend/pom.xml`
  - Adds Spring Boot Actuator for the health endpoint.
- `backend/src/main/java/com/smartengineering/backend/auth/SecurityConfiguration.java`
  - Allows unauthenticated `GET /actuator/health`; other protected routes remain protected.
- `backend/src/test/java/com/smartengineering/backend/integration/AuthenticationIntegrationTests.java`
  - Adds a test for public minimal health status.
  - Retains authentication coverage for duplicate registration, invalid login, logout invalidation, and relogin.
- Existing integration test support and journey suites from the preceding Step 14.7 work remain in the worktree.

## Test Evidence

### Backend

`mvn -f backend\pom.xml -DskipTests package` — exit code 0. Backend Boot JAR built; tests were intentionally skipped by this command.

`mvn -f backend\pom.xml test-compile` — exit code 0. Production and integration test sources compiled.

`mvn -f backend\pom.xml test` — latest recorded exit code 1; 12 tests, 0 failures, 12 errors, 0 skipped. The database connection attempted to authenticate with the unresolved `${DB_USERNAME}` placeholder. These errors do not establish an application assertion failure, but the test tier is FAIL because the command exited non-zero. No repeat was made because the environment remained unchanged.

### Frontend

- `mvn -f desktop-frontend\pom.xml package` — exit code 0 in the workspace.
- `mvn -f desktop-frontend\pom.xml clean package` — exit code 1 in the workspace because `target\classes\com\smartengineering\desktop\model` is a Microsoft Cloud Files directory reparse point. ACL inspection showed the root cause was not the inherited ACL; the original inherited ACL was restored.
- `mvn -f <temporary-copy>\pom.xml clean package` — exit code 0 after copying the frontend `pom.xml` and `src` outside OneDrive. Maven compiled 24 Java sources and packaged the JAR. The temporary directory was removed.
- No frontend test sources exist.

### Runtime

- MySQL service is running and `127.0.0.1:3306` is reachable; backend port `127.0.0.1:8080` was closed at baseline.
- `mvn -f desktop-frontend\pom.xml javafx:run` — exit code 0 after 52.886 seconds. Visible login and registration views observed; window close completed and process exited. No live session was active.
- Health/API/authentication, logout/re-login, and real server restart were not run in this execution because DB credentials were absent.
- Production Java source search found no hardcoded demo user IDs; controller source uses authenticated principals and rejects mismatched requested IDs.
- `git diff --check` — exit code 0 after report updates; untracked reports/test files also passed a trailing-whitespace scan.

## Security Note

Datasource values are no longer in the working configuration, but Git history confirms that a datasource password was committed in multiple revisions, including the initial commit. The `DB_*` variables remain absent; no credential value was printed or reused, and no rotation was performed. The user selected a least-privilege scoped database account and secure local configuration, but those changes are not yet visible to this process. A production-source scan found no password, access-token, or Authorization-header logging calls. Rotate the exposed credential through the approved configuration process and consider repository-history remediation if the repository has been shared. No credential value is reproduced here.

## Remaining Issues

| Severity | Issue |
|---|---|
| Blocker | Configure `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` securely for the tool process, then restart VS Code if needed. Do not send secrets in chat. |
| Blocker | Backend startup, auth, ownership integration tests, and real process restart remain unverified until the DB configuration is available. |
| Blocker | Authenticated GUI navigation and logout/re-login remain unverified; the visible login/registration UI itself launches successfully. |
| High | Workspace-local `mvn clean` is blocked by the OneDrive Cloud Files reparse point. Clean package succeeds in an isolated copy outside OneDrive. |
| High | Rotate the previously tracked datasource credential and consider repository-history remediation. |

No commit or push was performed.

## Current Verdict

```yaml
environment:
  docker: UNAVAILABLE — Docker CLI not found.
  node: AVAILABLE — v26.13.1.
  playwright: NOT_APPLICABLE — the UI is native JavaFX, not browser-rendered.
  infra-tier: BLOCKED — MySQL TCP is reachable, but required DB_* values are unavailable to this run.
  browser-tier: NOT_APPLICABLE — JavaFX desktop UI; desktop window verification was attempted separately.
startup: PARTIAL — exit_code: 0 for configured JavaFX Maven launch; login/registration window observed and closed. Backend startup blocked by missing DB configuration.
integration: FAIL — exit_code: 1; 12 tests, 0 failures, 12 errors, 0 skipped; DB authentication failed using the unresolved ${DB_USERNAME} placeholder. Test compilation exit_code: 0.
e2e: PARTIAL — exit_code: 0 for visible JavaFX launch/close only; authenticated dashboard/module workflow and server restart unverified.
overall: FAIL — required backend integration/authentication tiers remain blocked; workspace clean is OneDrive-limited; isolated clean build passes.
```
