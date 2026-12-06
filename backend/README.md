# Backend

The API uses Spring Boot, Spring JDBC, and the existing MySQL schema. Production schema initialization and migrations are deliberately not automatic.
The supplied database.sql includes the study_tasks.roadmap_item_id column. The roadmap_items.subject_id, roadmap_items.estimated_minutes and learning_resources.skill_id columns must be added using V2__roadmap_scheduling_metadata.sql. Do not run V3 on this supplied database because study_tasks.roadmap_item_id already exists.PS C:\Users\GIRISH\SmartEngineeringRoadmap\backend> mvn clean compile  
[INFO] Scanning for projects...
[INFO] Loaded 24771 auto-discovered prefixes for remote repository central (prefixes-central.txt)
[INFO] 
[INFO] ----------------< com.smartengineering:roadmap-backend >----------------
[INFO] Building roadmap-backend 1.0.0
[INFO]   from pom.xml
[INFO] --------------------------------[ jar ]---------------------------------
[INFO] 
[INFO] --- clean:3.4.1:clean (default-clean) @ roadmap-backend ---
[INFO] Deleting C:\Users\GIRISH\SmartEngineeringRoadmap\backend\target
[INFO] 
[INFO] --- resources:3.3.1:resources (default-resources) @ roadmap-backend ---
[INFO] Copying 1 resource from src\main\resources to target\classes
[INFO] Copying 1 resource from src\main\resources to target\classes
[INFO] 
[INFO] --- compiler:3.13.0:compile (default-compile) @ roadmap-backend ---
[INFO] Recompiling the module because of changed source code.
[INFO] Compiling 89 source files with javac [debug parameters release 21] to target\classes
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
[INFO] Total time:  6.563 s
[INFO] Finished at: 2026-12-06T10:33:48+05:30
[INFO] ------------------------------------------------------------------------
PS C:\Users\GIRISH\SmartEngineeringRoadmap\backend> mvn spring-boot:run
[INFO] Scanning for projects...
[INFO] Loaded 24771 auto-discovered prefixes for remote repository central (prefixes-central.txt)
[INFO] 
[INFO] ----------------< com.smartengineering:roadmap-backend >----------------
[INFO] Building roadmap-backend 1.0.0
[INFO]   from pom.xml
[INFO] --------------------------------[ jar ]---------------------------------
[INFO] 
[INFO] >>> spring-boot:3.4.5:run (default-cli) > test-compile @ roadmap-backend >>>
[INFO] 
[INFO] --- resources:3.3.1:resources (default-resources) @ roadmap-backend ---
[INFO] Copying 1 resource from src\main\resources to target\classes
[INFO] Copying 1 resource from src\main\resources to target\classes
[INFO] 
[INFO] --- compiler:3.13.0:compile (default-compile) @ roadmap-backend ---
[INFO] Nothing to compile - all classes are up to date.
[INFO] 
[INFO] --- resources:3.3.1:testResources (default-testResources) @ roadmap-backend ---
[INFO] Copying 3 resources from src\test\resources to target\test-classes
[INFO] 
[INFO] --- compiler:3.13.0:testCompile (default-testCompile) @ roadmap-backend ---
[INFO] Recompiling the module because of changed source code.
[INFO] Compiling 13 source files with javac [debug parameters release 21] to target\test-classes
[INFO] 
[INFO] <<< spring-boot:3.4.5:run (default-cli) < test-compile @ roadmap-backend <<<
[INFO] 
[INFO] 
[INFO] --- spring-boot:3.4.5:run (default-cli) @ roadmap-backend ---
[INFO] Attaching agents: []

  .   ____          _            __ _ _
 /\\ / ___'_ __ _ _(_)_ __  __ _ \ \ \ \
( ( )\___ | '_ | '_| | '_ \/ _` | \ \ \ \
 \\/  ___)| |_)| | | | | || (_| |  ) ) ) )
  '  |____| .__|_| |_|_| |_\__, | / / / /
 =========|_|==============|___/=/_/_/_/

 :: Spring Boot ::                (v3.4.5)

2026-12-06T10:33:58.082+05:30  INFO 31696 --- [           main] c.s.backend.BackendApplication           : Starting BackendApplication using Java 27.0.1.1 with PID 31696 (C:\Users\GIRISH\SmartEngineeringRoadmap\backend\target\classes started by GIRISH in C:\Users\GIRISH\SmartEngineeringRoadmap\backend)
2026-12-06T10:33:58.090+05:30  INFO 31696 --- [           main] c.s.backend.BackendApplication           : No active profile set, falling back to 1 default profile: "default"
2026-12-06T10:33:59.207+05:30  INFO 31696 --- [           main] o.s.b.w.embedded.tomcat.TomcatWebServer  : Tomcat initialized with port 8080 (http)
2026-12-06T10:33:59.221+05:30  INFO 31696 --- [           main] o.apache.catalina.core.StandardService   : Starting service [Tomcat]
2026-12-06T10:33:59.221+05:30  INFO 31696 --- [           main] o.apache.catalina.core.StandardEngine    : Starting Servlet engine: [Apache Tomcat/10.1.40]
2026-12-06T10:33:59.284+05:30  INFO 31696 --- [           main] o.a.c.c.C.[Tomcat].[localhost].[/]       : Initializing Spring embedded WebApplicationContext
2026-12-06T10:33:59.284+05:30  INFO 31696 --- [           main] w.s.c.ServletWebServerApplicationContext : Root WebApplicationContext: initialization completed in 1096 ms
2026-12-06T10:33:59.315+05:30  INFO 31696 --- [           main] o.s.boot.web.servlet.RegistrationBean    : Filter jwtFilterRegistration was not registered (disabled)
2026-12-06T10:33:59.599+05:30  INFO 31696 --- [           main] o.s.b.a.w.s.WelcomePageHandlerMapping    : Adding welcome page: class path resource [static/index.html]
2026-12-06T10:33:59.905+05:30  INFO 31696 --- [           main] o.s.b.w.embedded.tomcat.TomcatWebServer  : Tomcat started on port 8080 (http) with context path '/'
2026-12-06T10:33:59.911+05:30  INFO 31696 --- [           main] c.s.backend.BackendApplication           : Started BackendApplication in 2.278 seconds (process running for 2.593)
2026-12-06T10:35:16.828+05:30  INFO 31696 --- [nio-8080-exec-1] o.a.c.c.C.[Tomcat].[localhost].[/]       : Initializing Spring DispatcherServlet 'dispatcherServlet'
2026-12-06T10:35:16.829+05:30  INFO 31696 --- [nio-8080-exec-1] o.s.web.servlet.DispatcherServlet        : Initializing Servlet 'dispatcherServlet'
2026-12-06T10:35:16.833+05:30  INFO 31696 --- [nio-8080-exec-1] o.s.web.servlet.DispatcherServlet        : Completed initialization in 4 ms
2026-12-06T10:35:17.037+05:30  INFO 31696 --- [nio-8080-exec-1] com.zaxxer.hikari.HikariDataSource       : HikariPool-1 - Starting...
2026-12-06T10:35:17.376+05:30  INFO 31696 --- [nio-8080-exec-1] com.zaxxer.hikari.pool.HikariPool        : HikariPool-1 - Added connection com.mysql.cj.jdbc.ConnectionImpl@5fd5e68b
2026-12-06T10:35:17.378+05:30  INFO 31696 --- [nio-8080-exec-1] com.zaxxer.hikari.HikariDataSource       : HikariPool-1 - Start completed. For a database created from the older dump, take a backup and apply
[`V2__roadmap_scheduling_metadata.sql`](../database/migrations/V2__roadmap_scheduling_metadata.sql)
once, followed by
[`V3__study_task_roadmap_item_link.sql`](../database/migrations/V3__study_task_roadmap_item_link.sql).
Do not apply migrations to a database that already contains their columns. Both
migrations are additive and leave existing rows unchanged.

Create a stable JWT signing key once, then reuse it for every backend start.
Changing this key invalidates all existing sessions. Run this in PowerShell:

```powershell
if ([string]::IsNullOrWhiteSpace([Environment]::GetEnvironmentVariable("JWT_SECRET", "User"))) {
    $bytes = New-Object byte[] 32
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    $rng.GetBytes($bytes)
    $rng.Dispose()
    $secret = [Convert]::ToBase64String($bytes)
    [Environment]::SetEnvironmentVariable("JWT_SECRET", $secret, "User")
}
$env:JWT_SECRET = [Environment]::GetEnvironmentVariable("JWT_SECRET", "User")
$env:ROADMAP_DB_URL = "jdbc:mysql://localhost:3306/smart_engineering_roadmap"
$env:ROADMAP_DB_USERNAME = "<your database user>"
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
mvn -f backend\pom.xml test
```
