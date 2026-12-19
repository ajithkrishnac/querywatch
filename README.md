# QueryWatch

**QueryWatch** is an open-source SQL Server performance monitoring dashboard built with Java, Spring Boot and a lightweight web UI. It gives developers and database administrators a single place to inspect query performance and current database sessions.

> Current release: **v1.0.0** · Initial SQL Server implementation


## Features

- **Performance overview** — active sessions, slow-query count, average query duration and database status.
- **Slow query explorer** — inspect query text, procedure name, maximum duration, average CPU time, executions and severity.
- **Session monitoring** — inspect user sessions, login, host, command, elapsed time and status.
- **Automatic refresh** — dashboard refreshes every 30 seconds, with a manual refresh button.
- **Demo mode** — starts with representative sample data; no database required.
- **Live SQL Server mode** — reads SQL Server Dynamic Management Views (DMVs).
- **Read-only monitoring** — the application does not change schema or data.

## Technology

| Layer | Technology |
|---|---|
| Backend | Java 17, Spring Boot 3.4 |
| Database connectivity | Spring JDBC, Microsoft SQL Server JDBC |
| Frontend | HTML, CSS, JavaScript |
| Charts | Chart.js |
| Build | Maven |

## Requirements

- Java 17 or later
- Maven 3.8+ (or use the Maven Wrapper if you add one)
- SQL Server 2019+ for live mode (demo mode does not need SQL Server)

## Run locally (demo mode)

1. Clone the repository:

   ```bash
   git clone https://github.com/YOUR_USERNAME/querywatch.git
   cd querywatch
   ```

2. Start the application:

   ```bash
   mvn spring-boot:run
   ```

3. Open **http://localhost:8080**.

Demo mode is enabled by default. The dashboard uses sample data, so you can explore the UI immediately.

## Connect to SQL Server

Set these environment variables before starting the app:

**Linux / macOS**

```bash
export QUERYWATCH_DEMO_MODE=false
export QUERYWATCH_DB_URL='jdbc:sqlserver://localhost:1433;databaseName=YourDatabase;encrypt=true;trustServerCertificate=true'
export QUERYWATCH_DB_USERNAME='querywatch_reader'
export QUERYWATCH_DB_PASSWORD='change-me'
mvn spring-boot:run
```

**Windows PowerShell**

```powershell
$env:QUERYWATCH_DEMO_MODE = "false"
$env:QUERYWATCH_DB_URL = "jdbc:sqlserver://localhost:1433;databaseName=YourDatabase;encrypt=true;trustServerCertificate=true"
$env:QUERYWATCH_DB_USERNAME = "querywatch_reader"
$env:QUERYWATCH_DB_PASSWORD = "change-me"
mvn spring-boot:run
```

Use a dedicated, least-privilege SQL login. Do not use the `sa` account in production. The configured account needs access to the target database and permission to read the DMVs used by QueryWatch. Depending on SQL Server version, grant `VIEW SERVER STATE` (SQL Server 2019 and earlier) or `VIEW SERVER PERFORMANCE STATE` (SQL Server 2022 and later), subject to your security policy.

Example permission setup (run as an administrator and adapt the database/login names):

```sql
-- Create the login/user separately according to your organisation's policy.
GRANT VIEW SERVER STATE TO [querywatch_reader];
-- In the target database:
CREATE USER [querywatch_reader] FOR LOGIN [querywatch_reader];
GRANT CONNECT TO [querywatch_reader];
```

For SQL Server 2022+, use the appropriate `VIEW SERVER PERFORMANCE STATE` permission where required. Review your organisation's access-control policy before granting server-level permissions.

### Important live-mode notes

- SQL Server DMV query statistics are cache-based and can reset after a restart, failover, or cache eviction.
- The slow-query list is ordered by maximum observed elapsed time among cached query-statistics entries; it is not a permanent query history.
- `avgDurationMs` is currently reported as `0` in live mode because the first release does not yet calculate a server-wide historical average.
- CPU and memory percentages are shown as unavailable in live mode in this release. The UI will show `N/A`.
- The dashboard's session list excludes its own monitoring connection.

## API endpoints

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/overview` | Overview metrics and duration trend |
| GET | `/api/slow-queries` | Top cached slow-query statistics |
| GET | `/api/sessions` | Current user sessions |
| GET | `/api/health` | Application-to-database connectivity |

Example:

```bash
curl http://localhost:8080/api/overview
```

## Project structure

```text
querywatch/
├── .gitignore
├── LICENSE
├── README.md
├── pom.xml
└── src/
    └── main/
        ├── java/io/querywatch/
        │   ├── QueryWatchApplication.java
        │   ├── config/MonitoringConfig.java
        │   ├── controller/MonitoringController.java
        │   └── service/MonitoringService.java
        └── resources/
            ├── application.properties
            └── static/
                ├── app.js
                ├── index.html
                └── styles.css
```

## Security

- Keep database credentials in environment variables or a secrets manager.
- Never commit `.env` files, passwords, production connection strings or query output containing sensitive data.
- Run with a read-only database identity and restrict network access to the monitoring service.
- This first release is intended for trusted development/internal environments. Add authentication, authorization, TLS and audit logging before exposing it to a wider network.
- Query text can contain sensitive literals. Treat monitoring output as sensitive operational data.

## Roadmap

- [ ] Authentication and role-based access
- [ ] PostgreSQL and MySQL adapters
- [ ] Query history persistence
- [ ] Execution-plan viewer
- [ ] Index and missing-index insights
- [ ] Configurable alert rules and notifications
- [ ] Docker image and deployment examples
- [ ] Automated integration tests against SQL Server

## Contributing

Issues and pull requests are welcome. For substantial changes, open an issue first to discuss the proposed approach. Please include steps to reproduce bugs and tests for new behaviour.

## License

QueryWatch is released under the [MIT License](LICENSE).
