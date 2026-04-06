# Implementation Summary

## Project Status: Complete (baseline)

This document describes the **current state** of the codebase as-delivered.
Trainees extend it through the exercises in `TRAINING_TASKS.md`.

---

## Module Overview

### 1. LPCO Module — Application Management (port 8081)

**Location:** `lpco-module/`

**Source files:**

| File | Purpose |
|------|---------|
| `LpcoApplication.java` | Spring Boot entry point |
| `controller/LpcoController.java` | 4 REST endpoints |
| `service/LpcoService.java` | Business logic, inter-module calls |
| `entity/Application.java` | JPA entity (`applications` table) |
| `repository/ApplicationRepository.java` | Spring Data JPA repository |
| `dto/ApplicationRequest.java` | Request body for application creation |
| `dto/PaymentRequest.java` | Payload sent to Payment module |
| `dto/ReviewRequest.java` | Payload sent to OGA module |

**Build files:**

| File | Purpose |
|------|---------|
| `build.gradle` | Gradle build, dependencies, `bootRun` config |
| `settings.gradle` | Declares subproject name `lpco-module` |
| `src/main/resources/lpco.properties` | Port 8081, H2 datasource, external module URLs |

**Endpoints:**

| # | Method | URL | Description |
|---|--------|-----|-------------|
| 1 | POST | `/api/applications` | Create application — auto-triggers payment creation |
| 2 | GET | `/api/applications/{id}` | Get application by ID |
| 3 | PUT | `/api/applications/{id}/paid` | Mark PAID (called by Payment module) |
| 4 | PUT | `/api/applications/{id}/approved` | Mark APPROVED or REJECTED (called by OGA module) |

**Application statuses:** `PENDING` → `PAID` → `APPROVED` / `REJECTED`

---

### 2. Payment Module — Payment Processing (port 8082)

**Location:** `payment-module/`

**Source files:**

| File | Purpose |
|------|---------|
| `PaymentApplication.java` | Spring Boot entry point |
| `controller/PaymentController.java` | 2 REST endpoints |
| `service/PaymentService.java` | Business logic, LPCO callback |
| `entity/Payment.java` | JPA entity (`payments` table) |
| `repository/PaymentRepository.java` | Spring Data JPA repository |
| `dto/PaymentRequest.java` | Request body (applicationId, amount) |

**Build files:**

| File | Purpose |
|------|---------|
| `build.gradle` | Gradle build, dependencies, `bootRun` config |
| `settings.gradle` | Declares subproject name `payment-module` |
| `src/main/resources/payment.properties` | Port 8082, H2 datasource, LPCO URL |

**Endpoints:**

| # | Method | URL | Description |
|---|--------|-----|-------------|
| 1 | POST | `/api/payments` | Create payment (called by LPCO) |
| 2 | PUT | `/api/payments/{id}/complete` | Complete payment — notifies LPCO |

**Payment statuses:** `PENDING` → `COMPLETED`

---

### 3. OGA Module — Review & Approval (port 8083)

**Location:** `oga-module/`

**Source files:**

| File | Purpose |
|------|---------|
| `OgaApplication.java` | Spring Boot entry point |
| `controller/OgaController.java` | 3 REST endpoints |
| `service/OgaService.java` | Business logic, LPCO callback |
| `entity/Review.java` | JPA entity (`reviews` table) |
| `repository/ReviewRepository.java` | Spring Data JPA repository |
| `dto/ReviewRequest.java` | Request body for review creation |
| `dto/ApprovalRequest.java` | Request body for approve/reject |

**Build files:**

| File | Purpose |
|------|---------|
| `build.gradle` | Gradle build, dependencies, `bootRun` config |
| `settings.gradle` | Declares subproject name `oga-module` |
| `src/main/resources/oga.properties` | Port 8083, H2 datasource, LPCO URL |

**Endpoints:**

| # | Method | URL | Description |
|---|--------|-----|-------------|
| 1 | POST | `/api/reviews` | Create review (called by LPCO) |
| 2 | GET | `/api/reviews` | Get all reviews |
| 3 | PUT | `/api/reviews/{id}/approve` | Approve or reject — notifies LPCO |

**Review statuses:** `PENDING` → `APPROVED` / `REJECTED`

---

## Root Launcher

**Location:** `src/main/java/com/nbr/microservice/MicroserviceApplication.java`

Starts all three Spring Boot `ApplicationContext`s in a single JVM using `SpringApplicationBuilder`.
Each context loads its own properties file (`lpco.properties`, `payment.properties`, `oga.properties`)
so there are no configuration conflicts.

**Root build files:**

| File | Purpose |
|------|---------|
| `build.gradle` | Depends on all three submodules; configures root `bootRun` |
| `settings.gradle` | Includes `lpco-module`, `payment-module`, `oga-module` |

---

## Database Schemas (current baseline)

### LPCO — `lpco_db`
```sql
CREATE TABLE applications (
    id             BIGINT       PRIMARY KEY AUTO_INCREMENT,
    applicant_name VARCHAR(255) NOT NULL,
    product_name   VARCHAR(255) NOT NULL,
    status         VARCHAR(20)  NOT NULL
);
```

### Payment — `payment_db`
```sql
CREATE TABLE payments (
    id             BIGINT  PRIMARY KEY AUTO_INCREMENT,
    application_id BIGINT  NOT NULL,
    amount         DOUBLE  NOT NULL,
    status         VARCHAR(20) NOT NULL
);
```

### OGA — `oga_db`
```sql
CREATE TABLE reviews (
    id             BIGINT      PRIMARY KEY AUTO_INCREMENT,
    application_id BIGINT      NOT NULL,
    status         VARCHAR(20) NOT NULL
);
```

> Tables are created automatically by Hibernate (`spring.jpa.hibernate.ddl-auto=update`).
> H2 in-memory databases are wiped on every restart.

---

## Inter-Module Communication

All calls use Spring's `RestTemplate`. Callee URLs are injected via `@Value` from each module's
properties file.

| Caller | Calls | When |
|--------|-------|------|
| LPCO | `POST payment-module/api/payments` | On application creation |
| Payment | `PUT lpco-module/api/applications/{id}/paid` | On payment completion |
| LPCO | `POST oga-module/api/reviews` | On application status → PAID |
| OGA | `PUT lpco-module/api/applications/{id}/approved` | On review approval/rejection |

---

## Technology Stack

```
Java 21
Spring Boot 3.2.1
Spring Web (REST APIs)
Spring Data JPA (repositories + Hibernate ORM)
H2 In-Memory Database (separate DB per module)
Lombok (@Data, @NoArgsConstructor, @AllArgsConstructor)
Gradle 8.x (multi-module build with root launcher)
RestTemplate (synchronous HTTP client for inter-module calls)
```

---

## Design Patterns Used

| Pattern | Where |
|---------|-------|
| Constructor-based DI with `@Autowired` | All three service classes |
| Service layer | `LpcoService`, `PaymentService`, `OgaService` |
| Repository pattern | `ApplicationRepository`, `PaymentRepository`, `ReviewRepository` |
| DTO pattern | All `*Request` classes decouple API contract from JPA entity |

---

## Functional Requirements — Baseline Checklist

| Requirement | Status | Details |
|-------------|--------|---------|
| 3 Spring Boot modules | Done | LPCO, Payment, OGA |
| Correct ports | Done | 8081, 8082, 8083 |
| Separate H2 databases | Done | `lpco_db`, `payment_db`, `oga_db` |
| Inter-module REST calls | Done | RestTemplate with `@Value` URLs |
| LPCO endpoints (4) | Done | Create, Get, Paid, Approved |
| Payment endpoints (2) | Done | Create, Complete |
| OGA endpoints (3) | Done | Create, GetAll, Approve |
| Status flow | Done | PENDING → PAID → APPROVED/REJECTED |
| Auto payment creation | Done | Triggered on application POST |
| Auto review creation | Done | Triggered when payment completed |
| LPCO status callbacks | Done | From Payment and OGA |

---

## Trainee Extensions (TRAINING_TASKS.md)

The baseline above is intentionally minimal. Trainees extend it through 14 structured tasks:

| Task | What is added |
|------|---------------|
| 1 | Input validation (`@NotBlank`, `@Valid`) |
| 2 | Global exception handler, `ErrorResponse` DTO |
| 3 | Duplicate application check (409 Conflict) |
| 3.5 | PATCH update for PENDING applications |
| 4 | `createdAt` / `updatedAt` audit timestamps |
| 5 | Get all applications with status filter |
| 6 | Get all payments / get by ID |
| 7 | Payment `remarks` field |
| 8 | New `Applicant` entity and CRUD |
| 9 | FK join: `Application` → `Applicant` |
| 10 | Review `reviewerName` and `remarks` |
| 11 | Custom repository queries + stats endpoint |
| 12 | Pagination and sorting |
| 13 | Cancel application (CANCELLED status) |
| 14 | Cross-module summary endpoint |
