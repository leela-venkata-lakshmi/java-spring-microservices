# Patient Management System

A Java Spring Boot microservices application for creating, viewing, updating and deleting patient records. It uses JWT authentication, an API gateway, gRPC, Kafka and Protocol Buffers.

## Architecture
 
```mermaid
flowchart LR
    C[Frontend Client]
 
    subgraph VPC
        ALB["Application Load Balancer<br/>(public subnet)"]
 
        subgraph ECS["ECS Cluster (private subnet)"]
            G["API Gateway"]
            A["Auth Service"]
            P["Patient Service<br/>gRPC client, Kafka producer"]
            B["Billing Service<br/>gRPC server"]
            N["Analytics Service<br/>Kafka consumer"]
        end
 
        subgraph RDS["RDS (private subnet)"]
            ADB[("Auth Service DB")]
            PDB[("Patient Service DB")]
        end
 
        subgraph MSK["MSK (private subnet)"]
            T["Kafka topic: patient"]
        end
    end
 
    C --> ALB
    ALB --> G
    G --> A
    G --> P
    A --> ADB
    P --> PDB
    P -->|gRPC| B
    P -.->|publish| T
    T -.->|consume| N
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

Java 21 (analytics service targets 17), Spring Boot 4, Spring Security, Spring Data JPA, Spring Cloud Gateway, PostgreSQL , Apache Kafka, gRPC, Protocol Buffers, Docker, AWS CDK with LocalStack.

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

## Getting started

### Prerequisites

- JDK 21
- Maven 
- Kafka on `localhost:9092`
- Docker Desktop

### Develop micro services 
Create each microservice.

### Build Docker images
Created docker images for all the services.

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
