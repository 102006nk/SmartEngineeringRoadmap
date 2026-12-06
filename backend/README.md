# Backend

The API uses Spring Boot, Spring JDBC, and the existing MySQL schema. Production schema initialization and migrations are deliberately not automatic.

## Database setup and safety

`database/database.sql` targets the existing `smart_engineering_roadmap` schema. It creates missing tables with `CREATE TABLE IF NOT EXISTS`, does not drop tables, and seeds rows without replacing existing rows when a primary or unique key already exists. The dump contains all 13 tables and the current scheduling metadata columns: `roadmap_items.subject_id`, `roadmap_items.estimated_minutes`, `learning_resources.skill_id`, and `study_tasks.roadmap_item_id`.

The script does not alter a table that already exists, so it is safe to rerun for its table/seed setup but will not repair an older or partially migrated schema. Back up the database before any schema change. For a fresh database, create the schema first, then run `database/database.sql` against it.

`V2__roadmap_scheduling_metadata.sql` and `V3__study_task_roadmap_item_link.sql` are one-time migrations for older schemas only. Before applying either, inspect the target columns, indexes, and foreign keys. Apply V2 only when all of its objects are absent, and V3 only when `study_tasks.roadmap_item_id` and its related index/foreign key are absent. If a migration is partially applied or any object already exists, do not run the whole file; reconcile the remaining objects individually after a backup. Never apply migrations automatically or reapply them to the supplied current schema.

Inspect the live schema with MySQL before deciding whether a legacy migration is
needed:

```sql
SHOW CREATE TABLE roadmap_items;
SHOW CREATE TABLE learning_resources;
SHOW CREATE TABLE study_tasks;
```

For a fresh database, create the schema from PowerShell, then import the dump
from Command Prompt (`cmd.exe`) at the repository root. Replace `your_user`
with your local MySQL account:

```powershell
mysql -u your_user -p -e "CREATE DATABASE IF NOT EXISTS smart_engineering_roadmap CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;"
```

```cmd
mysql -u your_user -p smart_engineering_roadmap < database\database.sql
```

## Running the application

The backend requires a stable Base64-encoded `JWT_SECRET` with at least 32
decoded bytes. Generate it once for the current Windows user, then reuse it
across backend restarts. In a PowerShell window at the repository root:

```powershell
if ([string]::IsNullOrWhiteSpace([Environment]::GetEnvironmentVariable("JWT_SECRET", "User"))) {
    $bytes = New-Object byte[] 32
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    $rng.GetBytes($bytes)
    $rng.Dispose()
    [Environment]::SetEnvironmentVariable("JWT_SECRET", [Convert]::ToBase64String($bytes), "User")
}
$env:JWT_SECRET = [Environment]::GetEnvironmentVariable("JWT_SECRET", "User")
$env:ROADMAP_DB_URL = "jdbc:mysql://localhost:3306/smart_engineering_roadmap"
$env:ROADMAP_DB_USERNAME = "<database-user>"
$env:ROADMAP_DB_PASSWORD = "<database-password>"
mvn -f backend\pom.xml spring-boot:run
```

In a second PowerShell window, launch the JavaFX desktop client:

```powershell
mvn -f backend\frontend\pom.xml javafx:run
```

The desktop client defaults to `http://localhost:8080`; set `ROADMAP_API_URL`
to override it. `MYSQL_URL`, `MYSQL_USER`, and `MYSQL_PASSWORD` are accepted as
fallback database settings.

## Authentication and authorization

`POST /api/auth/register` and `POST /api/auth/login` are public. Registration
creates a `STUDENT` account; login returns a signed JWT. All other `/api/**`
routes require `Authorization: Bearer <JWT>`. User-scoped operations derive
`users.user_id` from the validated JWT, not from a request parameter. Student
profile creation/update links that same user ID to `student_profiles.user_id`.
Admin resource mapping routes require the `ADMIN` role; provision admin
accounts through the existing database/user administration process.

## Workflow API

All paths below are under `/api` and require a bearer token unless noted.

| Area | Routes |
| --- | --- |
| Authentication | `POST /auth/register`, `POST /auth/login` (public) |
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
| Admin resource mapping | `PUT /admin/resources/{resourceId}/mapping` (ADMIN only) |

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
mvn -f backend\frontend\pom.xml clean test
```
