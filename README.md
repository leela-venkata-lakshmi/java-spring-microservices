# Patient Management System

A Java Spring Boot microservices application for creating, viewing, updating and deleting patient records. It uses JWT authentication, an API gateway, gRPC, Kafka and Protocol Buffers.

## Architecture

```mermaid
flowchart LR
    C[Client] --> G[API Gateway :4004]
    G -->|/auth/**| A[Auth Service :4005]
    G -->|/api/patients/**| P[Patient Service :4000]
    G -.->|validate token| A
    P -->|gRPC :9001| B[Billing Service :4001]
    P -->|topic: patient| K[(Kafka)]
    K --> N[Analytics Service]
```

| Service | Port | Responsibility |
|---|---|---|
| `api-gateway` | 4004 | Routes requests and checks JWTs on patient routes |
| `auth-service` | 4005 | Logs users in, issues and validates JWTs (valid for 10 hours) |
| `patient-service` | 4000 | Patient CRUD, calls billing, publishes patient events |
| `billing-service` | 4001 (HTTP), 9001 (gRPC) | Creates billing accounts (currently returns a stub response) |
| `analytics-service` | see note | Consumes patient events from Kafka and logs them |

> Note: the analytics service sets no `server.port`, so it starts on 8080 by default, while its Dockerfile exposes 4002.

## Tech stack

Java 21 (analytics service targets 17), Docker Desktop, Docker images & containers Spring Boot 4, Spring Security, Spring Data JPA, Spring Cloud Gateway, PostgreSQL , Apache Kafka, gRPC, Protocol Buffers, Docker, AWS CDK with LocalStack.

## Project structure

```
├── api-gateway/
├── auth-service/
├── patient-service/
├── billing-service/
├── analytics-service/
├── infrastructure/      # AWS CDK stack for LocalStack
├── integration-tests/   # Auth and patient API tests
├── api-requests/        # HTTP and Postman requests
└── grpc-requests/       # gRPC requests
```

## Configuration

Set these as environment variables. Never commit real values.

| Variable | Used by | Purpose |
|---|---|---|
| `JWT_SECRET` | auth | Base64-encoded signing key (at least 32 bytes) |
| `AUTH_SERVICE_URL` | gateway | For example `http://auth-service:4005` |
| `SPRING_PROFILES_ACTIVE` | gateway | `prod` routes by container name |
| `SPRING_DATASOURCE_URL`, `_USERNAME`, `_PASSWORD` | auth, patient | Database connection |
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | auth, patient | `update` |
| `SPRING_SQL_INIT_MODE` | auth, patient | `always`, to load `data.sql` |
| `BILLING_SERVICE_ADDRESS`, `BILLING_SERVICE_GRPC_PORT` | patient | Defaults: `localhost`, `9001` |
| `SPRING_KAFKA_BOOTSTRAP_SERVERS` | patient, analytics | Kafka brokers |

## Getting started

### Prerequisites

- JDK 21
- Maven (or the included `mvnw` wrapper)
- Kafka on `localhost:9092`
- PostgreSQL, or H2 for quick local runs

### Run locally

Start each service in its own terminal:

```bash
cd billing-service && ./mvnw spring-boot:run
```

Repeat for `analytics-service`, `patient-service`, `auth-service` and `api-gateway`, setting the variables above first. For example, for the auth service:

```bash
export JWT_SECRET=$(openssl rand -base64 32)
export SPRING_SQL_INIT_MODE=always
export SPRING_JPA_HIBERNATE_DDL_AUTO=update
./mvnw spring-boot:run
```

For the gateway:

```bash
export AUTH_SERVICE_URL=http://localhost:4005
./mvnw spring-boot:run
```

> Known issue: `api-gateway/src/main/resources/application.yml` uses `host.docker.innternal`. For local runs, change the route URIs to `localhost`.

### Build Docker images

```bash
for s in api-gateway auth-service patient-service billing-service analytics-service; do
  docker build -t $s ./$s
done
```

## API

All requests go through `http://localhost:4004`.

| Method | Path | Auth | Description |
|---|---|---|---|
| POST | `/auth/login` | No | Get a token |
| GET | `/auth/validate` | Bearer | Validate a token |
| GET | `/api/patients` | Bearer | List patients |
| POST | `/api/patients` | Bearer | Create a patient |
| PUT | `/api/patients/{id}` | Bearer | Update a patient |
| DELETE | `/api/patients/{id}` | Bearer | Delete a patient |
| GET | `/api-docs/patients` | No | Patient OpenAPI docs |
| GET | `/api-docs/auth` | No | Auth OpenAPI docs |

### Log in (local test user)

```bash
curl -X POST http://localhost:4004/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"testuser@test.com","password":"password123"}'
```

### Create a patient

```bash
curl -X POST http://localhost:4004/api/patients \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"name":"John Doe","email":"john@example.com","address":"123 Main Street","dateOfBirth":"1995-09-09","registeredDate":"2024-11-28"}'
```

## Deploy to LocalStack

Requires LocalStack with support for ECS, RDS and MSK, plus the AWS CLI. Generate the template by running the `main` method in `LocalStack.java`, then:

```bash
cd infrastructure
./localstack-deploy.sh
```

## Tests

With the services running:

```bash
cd integration-tests
mvn test
```
