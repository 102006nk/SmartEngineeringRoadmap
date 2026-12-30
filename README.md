# Smart Engineering Roadmap

## Requirements

- JDK 25
- MySQL Server 8.4
- Maven available as `mvn`

Use a local development database and a dedicated database account. Do not
commit credentials, local configuration, database backups, or real user data.
The fresh-install and catalogue seed scripts contain schema and catalogue
data, not user accounts or user-linked student records. The test-only
`backend/src/test/resources/test-data.sql` uses synthetic fixtures.

## Database setup

Create a local database, then import the fresh-install schema and catalogue
seed script from the repository root. In PowerShell:

```powershell
mysql -u your_user -p -e "CREATE DATABASE IF NOT EXISTS smart_engineering_roadmap CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;"
```

Import the script from Command Prompt:

```cmd
mysql -u your_user -p smart_engineering_roadmap < database\database.sql
```

Replace `your_user` with your local MySQL account. Both commands prompt for
the password.

The SQL script does not create an ADMIN or STUDENT account. Do not import
database backups. For an existing database, inspect its current schema and
review the applicable migration instructions in [backend/README.md](backend/README.md)
before applying any migration. Migrations are not applied automatically.

## Start the backend

In a PowerShell window at the repository root, set the connection for your
local MySQL instance and start Spring Boot:

```powershell
$env:ROADMAP_DB_URL = "jdbc:mysql://localhost:3306/smart_engineering_roadmap"
$env:ROADMAP_DB_USERNAME = "<database-user>"
$env:ROADMAP_DB_PASSWORD = "<database-password>"
# Optional; defaults to 8080.
# $env:SERVER_PORT = "8081"
mvn -f backend\pom.xml spring-boot:run
```

Replace the placeholders locally; do not save real values in tracked files.
If you select a port other than 8080, set `$env:ROADMAP_API_URL` to
`http://localhost:<port>` in the desktop client's PowerShell window before
launching it.

## Start the JavaFX desktop client

After the backend is running, open a second PowerShell window at the
repository root:

```powershell
.\run-desktop.cmd
```

Alternatively, run `mvn -f desktop-frontend\pom.xml javafx:run`.

See [backend/README.md](backend/README.md) for detailed environment,
authentication, migration, and testing instructions.
