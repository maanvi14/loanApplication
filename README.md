# Loan Application Platform

A Java 21, Spring Boot, and Maven multi-module project for user management, loan evaluation, and asynchronous loan status notifications. It contains three independently runnable services and a Docker Compose environment for the supporting infrastructure.

## Services and architecture

| Service | Port | Responsibility | Storage / dependencies |
| --- | ---: | --- | --- |
| `user-service` | `8081` | Create, retrieve, update, and delete users; cache user lookups | MySQL `loan_db`, Redis |
| `loan-application-service` | `8080` | Verify applicants, evaluate and persist loan applications, publish status events | MySQL `loan_db`, User Service, Kafka |
| `notification-service` | `8082` | Consume loan status events, track processed event IDs, and simulate notifications in logs | MySQL `notification_db`, Kafka |

```mermaid
flowchart LR
    Client --> UserService[User Service :8081]
    Client --> LoanService[Loan Application Service :8080]
    LoanService -->|verify applicant| UserService
    LoanService -->|loan-status-changed| Kafka[(Kafka)]
    Kafka --> Notification[Notification Service :8082]
    UserService --> Redis[(Redis cache)]
    UserService --> LoanDB[(MySQL loan_db)]
    LoanService --> LoanDB
    Notification --> NotificationDB[(MySQL notification_db)]
```

The User Service and Loan Application Service currently use the same `loan_db` database in both their local application configuration and Docker Compose configuration. They own separate tables and communicate over HTTP; the loan service stores a user ID rather than a cross-service JPA relationship. The Notification Service uses its own database. Notification delivery is currently simulated through application logs; no email or SMS provider is configured.

## Implemented features

- User CRUD endpoints with request validation and duplicate email handling.
- Redis caching for `GET /users/{id}`; successful user updates and deletions evict the corresponding cached entry. Cache TTL is 10 minutes.
- Loan submission with applicant verification through the User Service, EMI calculation, approval or rejection, and persistence of both decisions.
- Paginated loan history by user ID.
- Kafka events published to `loan-status-changed` after loan evaluation. The notification consumer records processed event IDs to prevent duplicate processing and logs a simulated notification. Failed events are routed to `loan-status-changed.DLT` after retries.
- Spring AOP service timing/monitoring aspects.

## Technology

- Java 21, Spring Boot 4.2.0, Maven
- Spring MVC, Spring Data JPA, Hibernate, Jakarta Validation, Spring AOP
- MySQL 8.4, Redis 7.4, Apache Kafka 4.4.0
- Docker and Docker Compose

## Run with Docker Compose

Docker Compose starts MySQL, Kafka, Redis, and all three application services. The Compose file reads `DB_PASSWORD` from a root `.env` file. Set it to the MySQL root password you want Compose to use; do not commit real credentials.

```dotenv
DB_PASSWORD=your-mysql-password
```

From the repository root:

```bash
docker compose up --build
```

The first MySQL initialization creates `loan_db` and `notification_db`. The `mysql_data` volume persists database data across container restarts. Published host ports are:

| Component | Host address |
| --- | --- |
| Loan Application Service | `http://localhost:8080` |
| User Service | `http://localhost:8081` |
| Notification Service | `http://localhost:8082` |
| MySQL | `localhost:3307` |
| Kafka | `localhost:9093` |
| Redis | `localhost:6380` |

Kafka and MySQL use different internal and host ports in Compose. Containers connect using service names and internal ports; locally run applications use the localhost configuration described below.

Stop the stack with `docker compose down`. Add `-v` only if you also intend to remove the persisted Compose volumes and their data.

## Run services locally

Prerequisites: JDK 21, MySQL, Redis, Kafka, and the included Maven Wrapper. Create the databases and set the database password in each service process environment:

```sql
CREATE DATABASE loan_db;
CREATE DATABASE notification_db;
```

PowerShell example:

```powershell
$env:DB_PASSWORD = "your-mysql-password"
```

Default local configuration expects MySQL at `localhost:3306`, Redis at `localhost:6379`, and Kafka at `localhost:9092`. Start the infrastructure first, then run each service in a separate terminal from the repository root:

```powershell
.\mvnw.cmd -pl user-service spring-boot:run
.\mvnw.cmd -pl loan-application-service spring-boot:run
.\mvnw.cmd -pl notification-service spring-boot:run
```

The Loan Application Service calls the User Service at `http://localhost:8081` by default. Override `user-service.base-url` when running it in a different environment. Override standard Spring datasource and Kafka properties as needed.

## Build and tests

Build all Maven modules from the repository root:

```powershell
.\mvnw.cmd clean package
```

Run the automated tests:

```powershell
.\mvnw.cmd test
```

The repository includes tests for user persistence/integration, loan approval rules, loan controller validation, and User Service client behavior.

## HTTP API

All request and response bodies are JSON.

### User Service — `http://localhost:8081`

| Method | Path | Description | Success |
| --- | --- | --- | --- |
| `POST` | `/users` | Create a user | `201 Created` |
| `GET` | `/users/{id}` | Retrieve one user (Redis cached) | `200 OK` |
| `GET` | `/users` | List users | `200 OK` |
| `PUT` | `/users/{id}` | Update a user's name, email, and phone | `200 OK` |
| `DELETE` | `/users/{id}` | Delete a user | `204 No Content` |

Create a user:

```http
POST /users
Content-Type: application/json
```

```json
{
  "name": "Asha Kumar",
  "email": "asha@example.com",
  "phoneNumber": "9876543210"
}
```

Update uses the same fields at `PUT /users/{id}`. Both operations reject invalid email or blank required fields. The update endpoint also requires a ten-digit phone number. Duplicate email and unknown user errors are handled by the service's exception handler.

### Loan Application Service — `http://localhost:8080`

| Method | Path | Description | Success |
| --- | --- | --- | --- |
| `POST` | `/loans` | Submit, evaluate, and store a loan application | `201 Created` |
| `GET` | `/loans?userId={id}` | Return a user's applications, paginated | `200 OK` |

Submit an application:

```http
POST /loans
Content-Type: application/json
```

```json
{
  "userId": 1,
  "loanAmount": 250000,
  "annualIncome": 1200000,
  "creditScore": 750,
  "tenureMonths": 36,
  "existingEmi": 5000
}
```

The response contains the application ID, user ID, loan amount, status, monthly EMI, and rejection reason when applicable. The history endpoint uses Spring `Pageable` query parameters such as `page`, `size`, and `sort`.

### Loan evaluation

The service first verifies that `userId` exists. It then applies these business rules in order:

1. Loan amount must be between `10,000` and `1,000,000`, inclusive.
2. Tenure must be between 6 and 60 months, inclusive.
3. Credit score must be at least 700.
4. Existing EMI plus calculated EMI must not exceed 50% of monthly income (`annualIncome / 12`).

The default annual interest rate is 12%, configured by `loan.annual-interest-rate`. Business-rule failures are stored as rejected applications with one of `AMOUNT_OUT_OF_RANGE`, `TENURE_OUT_OF_RANGE`, `LOW_CREDIT_SCORE`, or `NOT_AFFORDABLE`. Missing or invalid request fields fail validation with `400 Bad Request`; an unknown applicant returns `404 Not Found`; an unavailable User Service returns `503 Service Unavailable`.

## Event flow

After saving an evaluated application, the Loan Application Service publishes a `LoanStatusChangedEvent` to Kafka topic `loan-status-changed`. The event includes an event ID, loan ID, user ID, status, and message. The Notification Service consumes the event, records its event ID in `notification_db.processed_events`, and logs a simulated notification. This processed-event record makes repeated delivery idempotent. The configured dead-letter topic is `loan-status-changed.DLT`.

## Data storage

- `loan_db.users` stores user records.
- `loan_db.loan_applications` stores application inputs, decision, EMI, and rejection reason.
- `notification_db.processed_events` stores event IDs already handled by the Notification Service.

Hibernate uses `ddl-auto=update` in the service configuration to create or update tables at startup. You can inspect records with:

```sql
USE loan_db;
SELECT * FROM users;
SELECT * FROM loan_applications;

USE notification_db;
SELECT * FROM processed_events;
```

## Project layout

```text
loan_application/
|-- docker-compose.yml
|-- docker/mysql/init.sql
|-- loan-application-service/
|   `-- src/main/java/com/example/loanapplication/
|       |-- client/       # User Service HTTP client
|       |-- event/        # Loan status event publisher and DTO
|       |-- loan/         # Controller, service, DTOs, entity, repository, errors
|       `-- aspect/       # Timing/monitoring
|-- notification-service/
|   `-- src/main/java/com/example/notification/
|       |-- consumer/     # Kafka event consumer
|       |-- config/       # Kafka consumer and DLT topic configuration
|       `-- repository/   # Processed event tracking
|-- user-service/
|   `-- src/main/java/com/example/userservice/
|       |-- controller/
|       |-- service/
|       |-- repository/
|       |-- entity/
|       `-- dto/
|-- postman/
|-- pom.xml
|-- mvnw
`-- mvnw.cmd
```
