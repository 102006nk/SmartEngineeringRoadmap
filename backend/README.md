# Backend

The backend uses Spring Boot, Spring JDBC, and the existing MySQL schema. It does
not initialize or migrate the production database. Set the database and JWT
environment variables before starting the API:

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

## API

- `POST /api/auth/register` and `POST /api/auth/login` are public.
- All other API endpoints require `Authorization: Bearer <JWT>`.
- Bookmarks and resource progress use `/api/resource-progress`.
- Study tasks use `/api/tasks`; schedule routes use `/api/study-schedule`.
- Learning resources use `/api/resources`.

Registration creates a user. Student profile details are completed through the
existing profile workflow because the current schema requires branch and
semester IDs. Schedule generation returns HTTP 409 until roadmap items have
subject mappings and estimated durations. Skill-filtered resource queries also
return HTTP 409 because the current schema has no resource-to-skill mapping.

Run backend tests with:

```powershell
mvn -f backend\pom.xml test
```
