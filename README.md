# Loan Application Backend

A Java 21 and Spring Boot project that manages users and evaluates loan applications. The repository contains two independently runnable services backed by separate MySQL databases:

- **User Service** manages applicant records on port `8081`.
- **Loan Application Service** validates applications, calculates EMI, verifies applicants through the User Service, and stores decisions on port `8080`.

## Features

- Create and retrieve users, including listing all users.
- Submit loan applications and retrieve a user's applications with pagination.
- Validate request data and return structured HTTP errors.
- Calculate monthly EMI using the configured annual interest rate (12% by default).
- Persist both approved and rejected loan decisions.
- Verify applicant existence through an HTTP call from Loan Application Service to User Service.
- Log service timings with Spring AOP.

## Architecture

The repository is a Maven multi-module project with two Spring Boot applications. Each service owns its own HTTP API, business logic, persistence layer, and database. The Loan Application Service calls the User Service over HTTP to confirm that an applicant exists before evaluating or saving an application.

```mermaid
flowchart LR
    Client[Client]
    UserService[user-service<br/>:8081]
    LoanService[loan-application-service<br/>:8080]
    UserDB[(user_db)]
    LoanDB[(loan_db)]

    Client -->|"POST /users"| UserService
    Client -->|"POST /loans"| LoanService
    LoanService -->|"GET /users/{id}"| UserService
    UserService --> UserDB
    LoanService --> LoanDB
```

Within each service, controllers handle HTTP requests and DTO conversion, service classes hold application or business logic, and Spring Data repositories persist entities using JPA/Hibernate. The loan database stores the user ID with an application; the services do not share a cross-database entity relationship. The User Service is a separately running Spring Boot application, while the loan domain remains in its own application/module.

## Technology

- Java 21
- Spring Boot 4.2.0
- Spring Web MVC, Spring Data JPA, Jakarta Validation, Spring AOP
- Hibernate and MySQL Connector/J
- Maven multi-module build

## Prerequisites

- JDK 21
- MySQL Server
- Maven (or use the included Maven Wrapper)

Create the two databases before starting the services:

```sql
CREATE DATABASE user_db;
CREATE DATABASE loan_db;
```

The services use the MySQL account `root` and read its password from the `DB_PASSWORD` environment variable. Set it in the terminal where you start the services. For PowerShell:

```powershell
$env:DB_PASSWORD = "your-mysql-password"
```

Configure a different username, database URL, or port by overriding the corresponding Spring properties. Hibernate is configured with `ddl-auto=update`, so it creates or updates the tables when each service starts.

## Build

From the repository root:

```bash
./mvnw clean package
```

On Windows, use `mvnw.cmd` instead of `./mvnw`.

## Run the services

Start each service in a separate terminal from the repository root. The `DB_PASSWORD` variable must be available in both terminals.

```bash
./mvnw -pl user-service spring-boot:run
```

```bash
./mvnw -pl loan-application-service spring-boot:run
```

Windows commands:

```powershell
.\mvnw.cmd -pl user-service spring-boot:run
.\mvnw.cmd -pl loan-application-service spring-boot:run
```

The services are available at `http://localhost:8081` (users) and `http://localhost:8080` (loans). Start the User Service before submitting loan applications because the Loan Application Service checks that the applicant exists.

## API

All request and response bodies use JSON.

### User Service (`http://localhost:8081`)

| Method | Path | Description | Success |
| --- | --- | --- | --- |
| `POST` | `/users` | Create a user | `201 Created` |
| `GET` | `/users/{id}` | Retrieve a user by ID | `200 OK` |
| `GET` | `/users` | List users | `200 OK` |

Create user example:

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

### Loan Application Service (`http://localhost:8080`)

| Method | Path | Description | Success |
| --- | --- | --- | --- |
| `POST` | `/loans` | Submit and evaluate a loan application | `201 Created` |
| `GET` | `/loans?userId={id}` | Get a user's applications (Spring Data pagination parameters are supported) | `200 OK` |

Submit application example:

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

The response includes the application ID, user ID, loan amount, decision (`APPROVED` or `REJECTED`), calculated monthly EMI, and a rejection reason when applicable.

### Loan decision rules

The applicant must exist in User Service. The application is approved only when all of these conditions pass:

- Loan amount is from `10,000` to `1,000,000`, inclusive.
- Tenure is from 6 to 60 months, inclusive.
- Credit score is at least 700.
- Existing monthly EMI plus the calculated EMI is no more than 50% of monthly income (`annualIncome / 12`).

The annual interest rate is configured by `loan.annual-interest-rate` in the Loan Application Service and defaults to `12` (%). Business rule failures are stored as rejected applications with a reason: `AMOUNT_OUT_OF_RANGE`, `TENURE_OUT_OF_RANGE`, `LOW_CREDIT_SCORE`, or `NOT_AFFORDABLE`. Invalid request fields return `400 Bad Request`; unknown applicants return `404 Not Found`; an unavailable User Service returns `503 Service Unavailable`.

Evaluation checks are applied in this order after the User Service confirms the applicant:

1. **Loan amount:** reject amounts below 10,000 or above 1,000,000 with `AMOUNT_OUT_OF_RANGE`.
2. **Tenure:** reject terms shorter than 6 months or longer than 60 months with `TENURE_OUT_OF_RANGE`.
3. **Credit score:** reject scores below 700 with `LOW_CREDIT_SCORE`.
4. **Affordability:** calculate monthly EMI at the configured annual rate, then compare `existingEmi + monthlyEmi` with `annualIncome / 12 × 0.50`. Reject when total monthly repayments exceed that limit with `NOT_AFFORDABLE`.

Applications rejected by these business rules are still saved with their decision, calculated EMI, and rejection reason. Invalid or missing request fields are rejected by request validation before the business rules run.

## Database layout

- `user_db` stores user records in the `users` table.
- `loan_db` stores application data in the `loan_applications` table, including the applicant ID, input values, decision, EMI, and rejection reason.

The applicant ID is verified through the User Service; it is stored as an ID in the loan service rather than as a cross-database JPA relationship. You can inspect persisted records in MySQL Workbench or with:

```sql
USE user_db;
SELECT * FROM users;

USE loan_db;
SELECT * FROM loan_applications;
```

## Project structure

```text
loan_application/
|-- pom.xml
|-- mvnw / mvnw.cmd
|-- user-service/
|   |-- pom.xml
|   `-- src/
|       |-- main/java/com/example/userservice/
|       |   |-- controller/
|       |   |-- service/
|       |   |-- repository/
|       |   |-- entity/
|       |   |-- dto/
|       |   |-- exception/
|       |   `-- UserServiceApplication.java
|       |-- main/resources/application.properties
|       `-- test/java/com/example/userservice/
`-- loan-application-service/
    |-- pom.xml
    `-- src/
        |-- main/java/com/example/loanapplication/
        |   |-- loan/controller/
        |   |-- loan/service/
        |   |-- loan/repository/
        |   |-- loan/entity/
        |   |-- loan/dto/
        |   |-- loan/exception/
        |   |-- client/
        |   |-- config/
        |   `-- LoanApplication.java
        |-- main/resources/application.properties
        `-- test/java/com/example/loanapplication/
```

The root `pom.xml` builds both service modules. Each service separates its REST controllers, business logic, persistence, entities, and request/response DTOs. The loan service has additional `client` and `config` packages for calling and configuring the User Service connection.

## Tests

The modules include automated tests for User Service integration and Loan Service client behavior, approval rules, and controller validation. Run them from the repository root with:

```bash
./mvnw test
```

## Milestones 1–3

### Milestone 1: Persistence and API verification

- Configured the Spring Boot applications to persist data in MySQL databases `user_db` and `loan_db`.
- Implemented user creation and retrieval APIs, plus loan submission and retrieval APIs.
- Added JPA/Hibernate persistence for users and loan applications, including approved and rejected loan decisions.
- Verified API behavior with Postman and inspected database tables and persisted records with MySQL Workbench.

### Milestone 2: Modular organization and loan approval

- Refactored the application as a modular monolith, organizing functionality into clear modules and layers while keeping it in one deployment unit at that stage.
- Separated controller, service, repository, entity, and DTO responsibilities to keep the code maintainable and testable.
- Implemented loan eligibility checks for amount, tenure, credit score, and affordability, with explicit rejection reasons.
- Added validation and error handling for invalid input and missing applicants, and persisted business-rule rejections as loan records.
- Added automated tests around approval decisions and controller validation.

### Milestone 3: Extracted User Service

- Moved user management into the independently runnable `user-service` application on port `8081`, with its own API and `user_db` persistence.
- Kept loan processing in `loan-application-service` on port `8080`, backed by `loan_db`.
- Integrated the services over HTTP using Spring `RestClient`; loan submission checks the user before applying loan rules.
- Mapped a missing user to `404 Not Found` and an unavailable User Service to `503 Service Unavailable`.

