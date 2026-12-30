# Backend

The API uses Spring Boot, Spring JDBC, and the existing MySQL schema. Spring SQL
script initialization is disabled (`spring.sql.init.mode=never`), and the
repository has no automatic migration runner. Apply the SQL setup and migration
scripts manually as described below.

## Requirements

- JDK 25
- MySQL Server 8.4
- Maven available as `mvn`

Use a local development database and a dedicated local database account. Do not
put passwords, OAuth credentials, tokens, or private keys in the repository.

## Database setup and safety

`database/database.sql` is the fresh-install baseline schema and safe catalogue
seed script for the `smart_engineering_roadmap` database. It creates missing
tables with `CREATE TABLE IF NOT EXISTS`, does not drop tables, and seeds
catalogue rows without replacing existing rows when a primary or unique key
already exists. It includes the schema for `study_schedules`, provider
identity, Gmail connection, auth session, password reset token, and
`career_skills` tables, plus the scheduling metadata columns:
`roadmap_items.subject_id`, `roadmap_items.estimated_minutes`,
`learning_resources.skill_id`, and `study_tasks.roadmap_item_id`. It does not
include the career-skill compatibility backfill from V12 or any AI tables from
V13. It does not seed user accounts or user-linked profile and roadmap records.

The root `backup.sql` and `backup2.sql` files are local database backups, are
not needed for setup, and are excluded from Git. Keep any local backup private;
never commit or upload it.

The script does not alter a table that already exists, so it will not repair an
older or partially migrated schema. Do not use it as an upgrade script. Back up
an existing database before any schema change.

### Fresh installation (new MySQL 8.4 database)

Use this path only for a new, empty database. Run these commands from the
repository root, replacing `your_user` with the local MySQL account. The `-p`
option prompts for the password.

```powershell
mysql -u your_user -p -e "CREATE DATABASE smart_engineering_roadmap CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;"
```

```cmd
cmd.exe /c "mysql -u your_user -p smart_engineering_roadmap < database\database.sql"
cmd.exe /c "mysql -u your_user -p smart_engineering_roadmap < database\migrations\V12__career_skill_mappings.sql"
cmd.exe /c "mysql -u your_user -p smart_engineering_roadmap < database\migrations\V13__ai_integration.sql"
```

Apply the three imports in that order:

1. `database/database.sql` creates the current baseline, including the schema
   changes represented by V2 through V11 and the `career_skills` table
   structure.
2. V12 runs after the catalogue seed data. It inserts compatibility mappings
   only for careers that do not already have mappings; it does not replace
   existing mappings.
3. V13 creates the five AI tables. Its foreign keys require the baseline
   `users`, `branch_semester_subjects`, `skills`, and `careers` tables.

Do not run V2 through V11 after importing this baseline. Those files are
conditional upgrades for older schemas, and several authentication migrations
overlap. Do not import the baseline or apply these migration commands again
after a successful fresh setup. The application does not apply these SQL files
on startup.

### AI data retention

AI cache rows in `ai_generated_content` are valid only until `expires_at`;
cache lookups already exclude expired rows. Shared cache entries default to a
168-hour TTL and personalized entries to 6 hours. These TTLs are configurable
within the bounds in `GeminiProperties`.

The backend purges expired cache rows daily at 03:15 UTC. Each MySQL delete
uses the existing `idx_ai_generated_content_expires` index and is limited to
500 rows; one run processes at most 20 batches (10,000 rows). The expiration
boundary is inclusive (`expires_at <= cutoff`). Each batch is an atomic delete,
so a failure leaves later expired rows for the next run without changing
unexpired cache entries.

There is no age-based cleanup for `ai_conversations` or `ai_messages`.
Conversation history remains until the user deletes a conversation, which
cascades to its messages. `ai_quiz_attempts` are retained for quiz history.
`ai_usage_logs` have no automatic expiry and are retained for billing and audit
needs until a separate retention period is approved. These tables still follow
their existing foreign-key cascades when a user is deleted. The AI rate limiter
keeps its one-minute request window in memory; it is not persisted in the
database.

### Upgrading an existing database

Do not import `database/database.sql` into an existing database. There is no
migration-version table, so first take a verified backup and inspect the live
schema with `SHOW CREATE TABLE`; choose migration steps based on the objects
that are actually missing. Never run all migration files blindly or apply a
whole file to a partially migrated schema.

For a legacy schema, use prerequisite order and only the steps that are needed:

1. Apply V2 before V3 when their respective scheduling columns, indexes, or
   constraints are absent.
2. For authentication, either apply the applicable incremental V4 through V8
   steps after checking each prerequisite, or use V9 as the consolidated
   authentication-schema repair. V9 overlaps V4 through V8; do not apply both
   paths wholesale. V7 requires `google_identities` to exist.
3. Apply V10 and V11 only when their tables are absent and their definitions
   match the intended schema.
4. Apply V12 after `careers` and `skills` exist and after verifying the
   `career_skills` table shape. Its compatibility backfill does not fill gaps
   for a career that already has any mapping.
5. Apply V13 after its referenced baseline tables exist, and only if all five
   AI tables are absent. `CREATE TABLE IF NOT EXISTS` does not repair a
   partially created or mismatched table; stop and reconcile such a schema
   instead.

For a database already matching the current `database/database.sql` baseline,
skip V2 through V11. Check whether the V12 mappings are already present and
whether all V13 tables exist with the expected definitions before deciding
whether either migration is still needed. Back up the selected database before
applying any missing migration; do not apply changes to an unverified or shared
database.

The following older-schema migrations are one-time changes. Before applying
one, inspect the target columns, indexes, and foreign keys. Apply V2 only when
all of its objects are absent, V3 only when `study_tasks.roadmap_item_id` and
its related index/foreign key are absent, and V4 only when `password_hash` is
non-nullable and `google_identities` does not exist. V5 creates the GitHub
identity table; V6 creates the Gmail token table; V7 adds the Google
profile-image column. Apply each only when its objects are absent. If a
migration is partially applied or any object already exists, do not run the
whole file; reconcile only after a backup.

`V9__ensure_authentication_schema.sql` is an idempotent auth-schema repair for
existing databases. It ensures `users.password_hash` is nullable and ensures
the Google/GitHub identity, Gmail connection, and `auth_sessions` tables exist;
it also adds `google_identities.avatar_url` if that column is missing. Back up
the database, then run it from the repository root in Command Prompt:

```cmd
mysql -u roadmap_app -p smart_engineering_roadmap < database\migrations\V9__ensure_authentication_schema.sql
```

Replace `roadmap_app` or the database name if your local datasource settings
use different values. The `-p` option prompts for the MySQL password.

`V10__password_reset_tokens.sql` creates the password reset token table
idempotently. Back up the database, then run this from PowerShell at the
repository root:

```powershell
cmd.exe /c "mysql -u root -p smart_engineering_roadmap < database\migrations\V10__password_reset_tokens.sql"
```

The command prompts for the MySQL root password. Replace `root` or the database
name if your local MySQL setup uses different values.

`V11__study_schedules.sql` creates the schedule table for databases that do not
already have it. It intentionally does not use `IF NOT EXISTS`: if the table
exists, the migration stops with an error rather than silently treating a
possibly mismatched schema as complete. It does not alter or remove existing
data. Before considering V11, inspect the target:

```sql
SHOW CREATE TABLE study_schedules;
```

If that table exists, compare its columns, nullability, defaults, primary key,
foreign key and cascade behavior, check constraints, and
`idx_study_schedules_user_date` index with the definition in
`backend/src/main/resources/schema.sql`. If it matches, do not run V11; the
table is already present. If it differs, stop and plan a separately reviewed
schema reconciliation after a backup. Apply V11 only when the table is absent
and `users.user_id` exists. After backing up the database, run from the
repository root in Command Prompt:

```cmd
mysql -u roadmap_app -p smart_engineering_roadmap < database\migrations\V11__study_schedules.sql
```

The `-p` option prompts for the MySQL password. Replace the account/database
name for your local setup. Verify the resulting table with `SHOW CREATE TABLE
study_schedules;` and a test schedule owned by a non-production test account.
Production compatibility with MySQL 8.4 has not been validated by this change.

`V12__career_skill_mappings.sql` creates the normalized many-to-many
`career_skills` table and backfills the former curated career-to-skill rules
only for careers that do not already have mappings. Existing mapping rows and
student roadmap records are not deleted or replaced. The join table uses
`(career_id, skill_id)` as its primary key and foreign keys to `careers` and
`skills`; each added row gets the existing `IMPORTANT` and `INTERMEDIATE`
defaults.

Before applying V12, inspect `SHOW CREATE TABLE career_skills;` if the table
already exists. It must include `career_id`, `skill_id`, `importance`,
`recommended_level`, the composite primary key, and foreign keys to both
catalogue tables. If its shape differs, stop and review the schema instead of
assuming `CREATE TABLE IF NOT EXISTS` repairs it. Back up first, then apply
from the repository root in Command Prompt:

```cmd
mysql -u roadmap_app -p smart_engineering_roadmap < database\migrations\V12__career_skill_mappings.sql
```

For fresh installs, the ordered procedure above applies V12 after
`database/database.sql` to seed compatibility mappings. New careers have no
default mapping; an administrator must map at least one skill before students
can generate a roadmap for that career. Roadmap generation reports this as a
conflict with instructions to contact an administrator. Existing roadmaps and
their items remain available.

Inspect the live schema with MySQL before deciding whether a legacy migration is
needed:

```sql
SHOW CREATE TABLE roadmap_items;
SHOW CREATE TABLE learning_resources;
SHOW CREATE TABLE study_tasks;
```

## Running the application

The legacy `roadmap` Spring profile uses a stable Base64-encoded `JWT_SECRET`
with at least 32 decoded bytes. The default profile used by the desktop client
uses database-backed bearer sessions and does not require `JWT_SECRET`. In a
PowerShell window at the repository root, configure the database and leave the
window open for backend startup:

```powershell
$env:ROADMAP_DB_URL = "jdbc:mysql://localhost:3306/smart_engineering_roadmap"
$env:ROADMAP_DB_USERNAME = "<database-user>"
$env:ROADMAP_DB_PASSWORD = "<database-password>"
```

Password reset email is optional and does not affect login when unconfigured.
Set all five SMTP values in the backend process environment to enable it:

```powershell
$env:MAIL_HOST = "<smtp-host>"
$env:MAIL_PORT = "<smtp-port>"
$env:MAIL_USERNAME = "<smtp-username>"
$env:MAIL_PASSWORD = "<smtp-password>"
$env:MAIL_FROM = "<sender-address>"
```

For Google sign-in, configure the same Desktop OAuth client ID in both
processes. In the backend PowerShell window, set the ID and the client secret
before starting Spring Boot:

```powershell
$env:GOOGLE_OAUTH_CLIENT_ID = "<installed.client_id>"
$env:GOOGLE_OAUTH_CLIENT_SECRET = "<installed.client_secret>"
$env:GITHUB_OAUTH_CLIENT_ID = "<github-oauth-app-client-id>"
$env:GITHUB_OAUTH_CLIENT_SECRET = "<github-oauth-app-client-secret>"
$env:OAUTH_TOKEN_ENCRYPTION_KEY = "<base64-encoded-32-byte-random-key>"
mvn -f backend\pom.xml spring-boot:run
```

From the repository root, in a second PowerShell window, set the client ID (do
not set the client secret) and launch the JavaFX desktop client:

```powershell
$env:GOOGLE_OAUTH_CLIENT_ID = "<installed.client_id>"
$env:GITHUB_OAUTH_CLIENT_ID = "<github-oauth-app-client-id>"
.\run-desktop.cmd
```

The launcher works from the repository root and always runs Maven from
`desktop-frontend`. If launching Maven directly, use
`mvn -f desktop-frontend\pom.xml javafx:run` from the repository root, or
`mvn javafx:run` from inside `desktop-frontend`.
In VS Code, choose **Terminal > Run Task > Run Smart Engineering Roadmap
desktop** to use the same launcher.

`OAUTH_TOKEN_ENCRYPTION_KEY` is a backend-only AES-256 key used to encrypt
retained GitHub and Gmail provider tokens. Generate it once and store it in a
local secret manager or the backend-only environment; keep the same key across
restarts and backups. Losing it makes already stored provider tokens
undecryptable:

```powershell
$generator = [Security.Cryptography.RandomNumberGenerator]::Create()
$bytes = New-Object byte[] 32
$generator.GetBytes($bytes)
[Convert]::ToBase64String($bytes)
```

The desktop reads `GOOGLE_OAUTH_CLIENT_ID` directly from its process
environment. Spring reads the same environment variable as the configured
Google ID-token audience. The backend listens on port 8080 by default; set
`SERVER_PORT` in the backend process environment to use another port. The
desktop client defaults to `http://localhost:8080`; set `ROADMAP_API_URL` in
the desktop process environment to the matching `http://localhost:<port>` when
using an alternate local port. `MYSQL_URL`, `MYSQL_USER`, and
`MYSQL_PASSWORD` are accepted as fallback database settings.

## Google sign-in configuration

Google sign-in uses a system browser, a loopback callback, state validation,
and PKCE. Use `installed.client_id` and `installed.client_secret` from the
Google Desktop OAuth client JSON. Set `GOOGLE_OAUTH_CLIENT_ID` in both the
backend and desktop process environments. Keep `GOOGLE_OAUTH_CLIENT_SECRET`
backend-only: set it in the backend process environment, or add these
properties to `%USERPROFILE%\.smart-engineering-roadmap\application-local.properties`:

```properties
google.oauth.client-id=<installed.client_id>
google.oauth.client-secret=<installed.client_secret>
```

Do not commit the local properties file or put the client secret in desktop
configuration. On an existing database, back it up and inspect the `users`
table before applying `database\migrations\V4__google_oauth_identities.sql`
once. Google-only student accounts have a null `password_hash` and continue to
authenticate through Google; the existing email/password registration and login
routes are unchanged.

The loopback page reports sign-in complete only after the backend exchanges the
authorization code, verifies Google's ID token, and returns a valid Pathfinder
session. If that exchange fails, the page reports failure and the desktop shows
the safe backend reason; the callback listener is closed after the result.
Setting the client ID for Spring Boot does not set it for JavaFX: each process
must inherit `GOOGLE_OAUTH_CLIENT_ID` before it is launched.

## Gmail and GitHub account connections

Gmail authorization is separate from Google sign-in. Enable the Gmail API in
the Google Cloud project, configure the OAuth consent screen for
`openid`, `email`, `profile`, and
`https://www.googleapis.com/auth/gmail.metadata`, and authorize the app for
that scope. Pathfinder requests offline access and keeps the access and refresh
tokens encrypted on the backend; the desktop receives only the connected
account's email. The metadata scope does not grant message-body access. Gmail
connection requires the same Google client ID and backend-only secret as
Google sign-in, plus `OAUTH_TOKEN_ENCRYPTION_KEY`.

GitHub sign-in and account connection use a GitHub OAuth App with
`read:user user:email`. Set `GITHUB_OAUTH_CLIENT_ID` in the desktop process and
both `GITHUB_OAUTH_CLIENT_ID` and backend-only
`GITHUB_OAUTH_CLIENT_SECRET` in the backend process. The backend retrieves the
verified primary email, encrypts the provider token, and revokes it on
disconnect. Do not configure OAuth credentials in the desktop client other
than provider client IDs.

Apply migrations V5 and V6 once to existing databases after checking for
existing objects. `GET /api/auth/github` and `GET /api/auth/gmail` return
connection status only; `DELETE` on those paths disconnects the provider.
Gmail connection uses `POST /api/auth/gmail`; GitHub account linking uses
`POST /api/auth/github/connect`. Provider access and refresh tokens are never
returned to Pathfinder's desktop client.

## Authentication and authorization

`POST /api/auth/register`, `/api/auth/login`, `/api/auth/google`,
`/api/auth/github`, `/api/auth/forgot-password`, and
`/api/auth/reset-password` are public.
Registration creates a `STUDENT` account. Email/password and Google login both
issue the existing opaque bearer session, whose hash is stored against the
authenticated `user_id`; user-scoped API access continues to use that session.
Google accounts are created as students, and an existing account is linked only
when the verified Google email is authoritative. Admin resource mapping routes
require the `ADMIN` role; Google sign-in cannot authenticate an admin account.

### Provision a local ADMIN test account

The public registration flow always creates a `STUDENT`. To create a separate
ADMIN test account, use the one-shot local command below. It is not an HTTP
endpoint and refuses to run unless the `local-admin-provisioning` profile, an
explicit opt-in, non-web mode, and the exact local MySQL target
`localhost:3306/smart_engineering_roadmap` are all active. It also asks for a
confirmation phrase before accepting account details. SQL initialization is
disabled and the command does not apply schema migrations. Do not run it against
a production or shared database.

In PowerShell, from the repository root:

```powershell
$previousOptIn = $env:ROADMAP_ALLOW_LOCAL_ADMIN_PROVISIONING
$env:ROADMAP_ALLOW_LOCAL_ADMIN_PROVISIONING = "true"
try {
    mvn -f backend\pom.xml spring-boot:run `
        "-Dspring-boot.run.main-class=com.smartengineering.backend.auth.AdminAccountProvisioningCommand" `
        "-Dspring-boot.run.profiles=local-admin-provisioning" `
        "-Dspring-boot.run.arguments=--spring.main.web-application-type=none --spring.sql.init.mode=never"
}
finally {
    if ($null -eq $previousOptIn) {
        Remove-Item Env:\ROADMAP_ALLOW_LOCAL_ADMIN_PROVISIONING
    }
    else {
        $env:ROADMAP_ALLOW_LOCAL_ADMIN_PROVISIONING = $previousOptIn
    }
}
```

The command reads the password twice using a non-echoing console prompt. In a
normal interactive PowerShell terminal, typed password characters are
intentionally invisible: type the password and press Enter at each prompt.
The command hashes it with the application's BCrypt password encoder and
inserts a new ADMIN row only. It refuses an existing email and never promotes
or updates an existing account. If secure console input is unavailable, the
command aborts rather than falling back to visible input. Failure output
includes only a safe failure category; it does not print an account
identifier, password, password hash, session token, or exception details.

After provisioning, sign in through the desktop application's existing email
and password login screen using the new account. The returned `ADMIN` role
routes to the Admin Dashboard; backend authorization remains unchanged. The
provisioning command itself is not run by the normal backend application.

## Workflow API

All paths below are under `/api` and require a bearer token unless noted.

| Area | Routes |
| --- | --- |
| Authentication | `POST /auth/register`, `/auth/login`, `/auth/google`, `/auth/github`, `/auth/forgot-password`, `/auth/reset-password` (public); `POST /auth/github/connect`, `/auth/gmail`, `GET` or `DELETE /auth/github` and `/auth/gmail` (authenticated) |
| Reference data | `GET /reference/branches`, `/reference/semesters`, `/reference/subjects?branchId=…&semesterId=…`, `/reference/skills`, `/reference/resource-types` |
| Student profile | `GET /profile`, `PUT /profile` |
| Student skills | `GET /student-skills`, `PUT /student-skills/{skillId}`, `DELETE /student-skills/{skillId}` |
| Careers | `GET /careers`, `GET /careers/{careerId}/skills` |
| Roadmaps | `GET /roadmaps`, `GET /roadmaps/active`, `POST /roadmaps`, `GET /roadmaps/{roadmapId}/items` |
| Roadmap items | `PUT /roadmap-items/{itemId}/configuration`, `PUT /roadmap-items/{itemId}/status?status=…` |
| Dashboard | `GET /dashboard` |
| Learning resources | `GET /resources` with optional `subjectId`, `skillId`, `difficulty`, `type`, and `search`; `GET /resources/by-skill/{skillId}` |
| Bookmarks/progress | `GET /resource-progress`, `GET /resource-progress/bookmarks`, `PUT` or `DELETE /resource-progress/{resourceId}/bookmark`, `PUT /resource-progress/{resourceId}/status?status=…` |
| Study schedule | `POST /study-schedule/generate`, `GET /study-schedule/today`, `GET /study-schedule/upcoming` |
| Study tasks | `GET /tasks`, `PUT /tasks/{taskId}/status?status=…`, `PUT /tasks/{taskId}/schedule`, `GET /tasks/completed/count`, `GET /tasks/pending/count` |
| Admin console | ADMIN-only `GET /admin/dashboard/overview`, `/admin/users`, `/admin/branches`, `/admin/semesters`, `/admin/subjects`, `/admin/skills`, `/admin/content/roadmaps`, `/admin/content/roadmap-items`, `/admin/progress`, `/admin/activity`, and `/admin/reports/summary`; management collections also support their documented `POST`, `PUT`, and `DELETE` operations |
| Admin career skills | ADMIN-only `GET` and `PUT /admin/content/careers/{careerId}/skills`, `POST` to assign a skill, and `DELETE /admin/content/careers/{careerId}/skills/{skillId}` |
| Admin resource mapping | `PUT /admin/resources/{resourceId}/mapping` (ADMIN only) |

`GET /admin/progress` returns a per-student snapshot derived from profiles,
completed study tasks, and learning-resource progress. The admin console uses
the existing MySQL tables and does not apply schema changes.

Reschedule a pending task with `PUT /tasks/{taskId}/schedule` and JSON fields
`scheduledDate` (`YYYY-MM-DD`) and `startTime` (`HH:mm`). The service preserves
the task's estimated duration and rejects dates/times that violate the daily
study limit, the 09:00–22:00 window, or another task's schedule.

`PUT /profile` accepts the current student's `branchId`, `semesterId`,
`interests`, `existingSkills`, `careerGoal`, and `dailyStudyHours`. Do not send a
user/profile ID; identity comes from the JWT.

Generate a roadmap with `POST /roadmaps` and `{"careerId": 1}`. New roadmap
items are assigned matching subjects from the student's branch and semester
and estimated study durations automatically. Schedule generation uses the
profile's `dailyStudyHours`, schedules pending and in-progress work, avoids
overlaps and duplicates, and preserves completed tasks. Legacy items missing
their subject or duration are prepared when possible; generation returns a
clear conflict if the profile has no matching subjects.

Existing resources have no `skill_id` until an administrator maps them using
`PUT /admin/resources/{resourceId}/mapping` with `{"skillId": 10}` and optional
`"subjectId"`. Null skill mappings remain valid; filtering by skill then only
returns mapped resources.

## Tests

Backend tests use an isolated H2 database and do not require MySQL:

Run backend tests with:

```powershell
mvn -f backend\pom.xml clean test
mvn -f desktop-frontend\pom.xml clean test
```
