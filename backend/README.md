# Backend

The API uses Spring Boot, Spring JDBC, and the existing MySQL schema. Production schema initialization and migrations are deliberately not automatic.
Fresh databases loaded from [`database.sql`](../database/database.sql) include
the nullable roadmap subject/duration, resource-skill, and study-task roadmap-item
columns. For a database created from the older dump, take a backup and apply
[`V2__roadmap_scheduling_metadata.sql`](../database/migrations/V2__roadmap_scheduling_metadata.sql)
once, followed by
[`V3__study_task_roadmap_item_link.sql`](../database/migrations/V3__study_task_roadmap_item_link.sql).
Do not apply migrations to a database that already contains their columns. Both
migrations are additive and leave existing rows unchanged.

Set the database and JWT environment variables before starting the API:

```powershell
$bytes = New-Object byte[] 32
$rng = [Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$rng.Dispose()
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)
$env:ROADMAP_DB_URL = "jdbc:mysql://localhost:3306/smart_engineering_roadmap"
$env:ROADMAP_DB_USERNAME = "roadmap_app"
$env:ROADMAP_DB_PASSWORD = "<your database password>"
mvn -f backend\pom.xml spring-boot:run
```

`MYSQL_URL`, `MYSQL_USER`, and `MYSQL_PASSWORD` are accepted as fallback database
settings. `JWT_SECRET` must be Base64 that decodes to at least 32 bytes. The
desktop client defaults to `http://localhost:8080`; set `ROADMAP_API_URL` to
override it.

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
| Study tasks | `GET /tasks`, `PUT /tasks/{taskId}/status?status=…`, `GET /tasks/completed/count`, `GET /tasks/pending/count` |
| Admin resource mapping | `PUT /admin/resources/{resourceId}/mapping` (ADMIN only) |

`PUT /profile` accepts the current student's `branchId`, `semesterId`,
`interests`, `existingSkills`, `careerGoal`, and `dailyStudyHours`. Do not send a
user/profile ID; identity comes from the JWT.

Generate a roadmap with `POST /roadmaps` and `{"careerId": 1}`. For every
pending item, set its `subjectId` and `estimatedMinutes` with
`PUT /roadmap-items/{itemId}/configuration`. The subject must belong to the
student's branch and semester; duration must be 1–1440 minutes. Schedule
generation returns HTTP 409 if required item configuration is missing. Task
generation is user-scoped, respects the profile's daily study-hour allowance,
avoids overlaps, does not duplicate generated tasks, and assigns priority by
sequence order.

Existing resources have no `skill_id` until an administrator maps them using
`PUT /admin/resources/{resourceId}/mapping` with `{"skillId": 10}` and optional
`"subjectId"`. Null skill mappings remain valid; filtering by skill then only
returns mapped resources.

## Tests

Backend tests use an isolated H2 database and do not require MySQL:

Run backend tests with:

```powershell
mvn -f backend\pom.xml test
```
