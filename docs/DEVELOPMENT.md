# Development notes

## Run tests

```bash
mvn test
```

## Build a runnable JAR

```bash
mvn clean package
java -jar target/querywatch-1.0.0.jar
```

## API smoke checks

```bash
curl http://localhost:8080/api/health
curl http://localhost:8080/api/overview
curl http://localhost:8080/api/slow-queries
curl http://localhost:8080/api/sessions
```

The first version deliberately keeps monitoring read-only. Before adding any feature that executes SQL supplied by a user, define a strict security model and review the feature for injection and privilege-escalation risks.
