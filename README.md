# Loan Application Platform

A Java 21 and Spring Boot fintech application for user management, loan evaluation, and asynchronous loan status notifications. It uses MySQL for persistent storage, Redis for user lookup caching, and Apache Kafka for event-driven communication.

## Architecture

```mermaid
flowchart TD
    Client[Client / Postman]

    Client --> US[User Service<br/>8081]
    Client --> LS[Loan Application Service<br/>8080]

    LS -->|REST API| US
    US --> DB[(MySQL<br/>loan_db)]
    LS --> DB
    US --> Redis[(Redis Cache)]

    LS -->|LoanStatusChangedEvent| Kafka[Kafka<br/>loan-status-changed]
    Kafka --> NS[Notification Service<br/>8082]
    NS --> NDB[(MySQL<br/>notification_db)]
    NS --> Logs[Notification Logs]
```

| Service | Port | Responsibility |
|---|---:|---|
| User Service | 8081 | User CRUD APIs and Redis caching |
| Loan Application Service | 8080 | Applicant verification, loan evaluation, persistence, and Kafka event publishing |
| Notification Service | 8082 | Kafka event consumption, event deduplication, and simulated notification processing |

The User Service and Loan Application Service share `loan_db` and own separate tables. The loan service stores the user ID and verifies it through the User Service HTTP API. The Notification Service uses its own `notification_db` database. Notifications are currently simulated in application logs; no email or SMS provider is configured.

## Key Features

- **User management:** Create, retrieve, update, and delete users with request validation and duplicate email handling.
- **Redis caching:** Cache user lookups by ID for 10 minutes. Updating or deleting a user evicts the corresponding cached entry.
- **Loan evaluation:** Verify the applicant, calculate EMI, apply eligibility rules, save approved and rejected decisions, and retrieve paginated loan history.
- **Kafka messaging:** Publish loan status events to `loan-status-changed` using the loan ID as the Kafka record key.
- **Consumer reliability:** Use consumer group `notification-service-group`, record acknowledgements, retry failed processing, route exhausted failures to `loan-status-changed.DLT`, and deduplicate events by event ID.
- **Monitoring:** Use Spring AOP to log service execution timing and outcomes.
- **Containerization:** Build each service with its own Dockerfile and run the platform and supporting infrastructure with Docker Compose.

## Technology Stack

| Category | Technologies |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.2.0 |
| Build | Maven and Maven Wrapper |
| Backend | Spring MVC, Spring Data JPA, Hibernate, Jakarta Validation |
| Database | MySQL 8.4 |
| Caching | Redis 7.4 |
| Messaging | Apache Kafka 4.4.0, Spring Kafka |
| Monitoring | Spring AOP |
| Containerization | Docker, Docker Compose |
| API tooling | Postman |

## Project Structure

```text
loan_application/
├── user-service/
│   ├── Dockerfile
│   └── src/
├── loan-application-service/
│   ├── DockerFile
│   └── src/
├── notification-service/
│   ├── DockerFile
│   └── src/
├── docker/
│   └── mysql/
│       └── init.sql
├── postman/
├── docker-compose.yml
├── .dockerignore
├── pom.xml
├── mvnw
└── mvnw.cmd
```

## Getting Started

### Prerequisites

- JDK 21
- MySQL 8.4
- Redis 7.4
- Apache Kafka 4.4.0
- Docker Desktop and Docker Compose for containerized execution

The included Maven Wrapper can be used instead of installing Maven separately.

### Database Setup for Local Runs

Create the databases if they do not already exist:

```sql
CREATE DATABASE IF NOT EXISTS loan_db;
CREATE DATABASE IF NOT EXISTS notification_db;
```

Set the MySQL password in each service process environment. For PowerShell:

```powershell
$env:DB_PASSWORD = "your-mysql-password"
```

For Docker Compose, set `DB_PASSWORD` in the root `.env` file:

```dotenv
DB_PASSWORD=your-mysql-password
```

Do not commit real credentials to GitHub.

### Run Locally

The local application properties expect MySQL at `localhost:3306`, Redis at `localhost:6379`, Kafka at `localhost:9092`, and the User Service at `http://localhost:8081`. Start those dependencies first, then run each service in a separate terminal from the project root:

**User Service**

```powershell
.\mvnw.cmd -f user-service/pom.xml spring-boot:run
```

**Loan Application Service**

```powershell
.\mvnw.cmd -f loan-application-service/pom.xml spring-boot:run
```

**Notification Service**

```powershell
.\mvnw.cmd -f notification-service/pom.xml spring-boot:run
```

### Run with Docker Compose

Build and start the complete environment in the background:

```bash
docker compose up --build -d
```

Check running containers and view logs:

```bash
docker compose ps
docker compose logs -f
```

Stop the environment:

```bash
docker compose down
```

Use `docker compose down -v` only when you also intend to delete persisted volumes and their data. The first MySQL initialization creates `loan_db` and `notification_db`.

### Docker Port Mapping

| Component | Host port | Container port |
|---|---:|---:|
| User Service | 8081 | 8081 |
| Loan Application Service | 8080 | 8080 |
| Notification Service | 8082 | 8082 |
| MySQL | 3307 | 3306 |
| Kafka | 9093 | 9092 (external); 29092 (internal) |
| Redis | 6380 | 6379 |

Containers communicate using Docker service names and internal ports. Applications running on the host connect to Kafka at `localhost:9093` when using the Compose broker.

## API Overview

All request and response bodies use JSON.

### User Service — `http://localhost:8081`

| Method | Endpoint | Description | Success |
|---|---|---|---|
| `POST` | `/users` | Create a user | `201 Created` |
| `GET` | `/users/{id}` | Retrieve a user by ID | `200 OK` |
| `GET` | `/users` | List users | `200 OK` |
| `PUT` | `/users/{id}` | Update a user | `200 OK` |
| `DELETE` | `/users/{id}` | Delete a user | `204 No Content` |

Create a user with `POST /users`:

```json
{
  "name": "Asha Kumar",
  "email": "asha@example.com",
  "phoneNumber": "9876543210"
}
```

The update endpoint accepts the same fields. It validates the email and requires a 10-digit phone number. Duplicate email and unknown user errors are handled by the service exception handler.

### Loan Application Service — `http://localhost:8080`

| Method | Endpoint | Description | Success |
|---|---|---|---|
| `POST` | `/loans` | Submit and evaluate a loan application | `201 Created` |
| `GET` | `/loans?userId={id}` | Retrieve a user's paginated loan history | `200 OK` |

Sample loan application:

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

The response includes the application ID, user ID, loan amount, status, monthly EMI, and rejection reason when applicable. The history endpoint accepts Spring `Pageable` parameters such as `page`, `size`, and `sort`.

## Loan Evaluation Rules

The applicant must exist in the User Service. The Loan Application Service applies these business rules in order:

| Rule | Condition |
|---|---|
| Loan amount | ₹10,000–₹10,00,000, inclusive |
| Tenure | 6–60 months, inclusive |
| Credit score | At least 700 |
| Affordability | Existing EMI + new EMI ≤ 50% of monthly income |

Monthly income is `annualIncome / 12`. The default annual interest rate is 12%, configured with `loan.annual-interest-rate`.

Business rule failures are stored as rejected applications with one of these reason codes:

- `AMOUNT_OUT_OF_RANGE`
- `TENURE_OUT_OF_RANGE`
- `LOW_CREDIT_SCORE`
- `NOT_AFFORDABLE`

Invalid request fields return `400 Bad Request`, an unknown applicant returns `404 Not Found`, and an unavailable User Service returns `503 Service Unavailable`.

## Kafka Event Flow

1. The Loan Application Service evaluates and saves an application.
2. It publishes a `LoanStatusChangedEvent` to `loan-status-changed` with the loan ID as the record key.
3. Kafka assigns the record to a partition based on its key.
4. The Notification Service consumes it as part of `notification-service-group`.
5. The consumer claims the event ID in the `processed_events` table before processing the simulated notification.
6. A repeated event ID is skipped. Processing failures are retried and then sent to `loan-status-changed.DLT` if retries are exhausted.

Event fields: `eventId`, `loanId`, `userId`, `status`, and `message`. Notifications are currently written to application logs.

## Useful Kafka CLI Commands

The Compose broker is available to host tools at `localhost:9093`. A Kafka broker installed and run directly on the host is expected at `localhost:9092`. The examples below use the Windows Kafka scripts; replace the bootstrap address as appropriate for your setup.

Run these from the Kafka installation directory:

**List topics**

```powershell
.\bin\windows\kafka-topics.bat --bootstrap-server localhost:9093 --list
```

**Describe the loan status topic and partitions**

```powershell
.\bin\windows\kafka-topics.bat --bootstrap-server localhost:9093 --describe --topic loan-status-changed
```

**Create the loan status topic with three partitions**

```powershell
.\bin\windows\kafka-topics.bat --bootstrap-server localhost:9093 --create --topic loan-status-changed --partitions 3 --replication-factor 1
```

**List consumer groups**

```powershell
.\bin\windows\kafka-consumer-groups.bat --bootstrap-server localhost:9093 --list
```

**Inspect consumer offsets and lag**

```powershell
.\bin\windows\kafka-consumer-groups.bat --bootstrap-server localhost:9093 --describe --group notification-service-group
```

**Inspect the Dead Letter Topic**

```powershell
.\bin\windows\kafka-topics.bat --bootstrap-server localhost:9093 --describe --topic loan-status-changed.DLT
```

The Notification Service declares the DLT with three partitions and one replica. The loan status topic is created by the broker when first used unless it is created ahead of time.

## Build and Testing

Build an individual service from the repository root, for example:

```powershell
.\mvnw.cmd -f loan-application-service/pom.xml clean package
```

Run the available automated tests for that service:

```powershell
.\mvnw.cmd -f loan-application-service/pom.xml test
```

The repository includes tests for user persistence/integration, loan approval rules, loan controller validation, and User Service client behavior. The Notification Service currently has no test source files.

---

**Built with Java 21, Spring Boot, MySQL, Redis, Apache Kafka, and Docker.**
