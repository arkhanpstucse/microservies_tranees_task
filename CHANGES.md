# Changes Made — All 14 Trainee Tasks

This document maps every file that was **added**, **changed**, or **deleted** against the original repo.

---

## Quick Reference: Files by Change Type

### 🆕 NEW files (did not exist in original repo)

| File | Task(s) |
|------|---------|
| `lpco-module/.../entity/ApplicationStatus.java` | Task 5 |
| `lpco-module/.../entity/Applicant.java` | Task 8 |
| `lpco-module/.../exception/EntityNotFoundException.java` | Task 2 |
| `lpco-module/.../exception/GlobalExceptionHandler.java` | Task 2, 3, 5 |
| `lpco-module/.../dto/ErrorResponse.java` | Task 2 |
| `lpco-module/.../dto/ApplicationResponse.java` | Task 9 |
| `lpco-module/.../dto/ApplicationUpdateRequest.java` | Task 3.5 |
| `lpco-module/.../dto/StatusUpdateRequest.java` | Task 5 |
| `lpco-module/.../dto/ApplicantRequest.java` | Task 8 |
| `lpco-module/.../dto/ApplicationSummaryResponse.java` | Task 14 |
| `lpco-module/.../repository/ApplicantRepository.java` | Task 8 |
| `lpco-module/.../service/ApplicantService.java` | Task 8 |
| `lpco-module/.../controller/ApplicantController.java` | Task 8 |
| `payment-module/.../exception/EntityNotFoundException.java` | Task 2 |
| `payment-module/.../exception/GlobalExceptionHandler.java` | Task 2, 3 |
| `payment-module/.../dto/ErrorResponse.java` | Task 2 |
| `payment-module/.../dto/CompletePaymentRequest.java` | Task 7 |
| `payment-module/.../dto/PaymentStatsResponse.java` | Task 11 |
| `oga-module/.../entity/ReviewStatus.java` | Task 10 |
| `oga-module/.../exception/EntityNotFoundException.java` | Task 2 |
| `oga-module/.../exception/GlobalExceptionHandler.java` | Task 2, 3, 11 |
| `oga-module/.../dto/ErrorResponse.java` | Task 2 |
| `docker-compose.yml` | Docker |
| `lpco-module/Dockerfile` | Docker |
| `payment-module/Dockerfile` | Docker |
| `oga-module/Dockerfile` | Docker |
| `.dockerignore` | Docker |

---

### ✏️ CHANGED files (existed in original, modified)

#### `lpco-module/build.gradle`
- **Task 1**: Added `spring-boot-starter-validation` dependency.

#### `lpco-module/.../entity/Application.java`
- **Task 4**: Added `createdAt`, `updatedAt`, `@PrePersist`, `@PreUpdate`.
- **Task 5**: Removed inner `ApplicationStatus` enum (now standalone file). Added `columnDefinition` CHECK constraint.
- **Task 9**: Removed `applicantName` String. Added `@ManyToOne Applicant applicant` with `@JoinColumn`.

#### `lpco-module/.../dto/ApplicationRequest.java`
- **Task 1**: Added `@NotBlank` + `@Size` validation.
- **Task 9**: Replaced `applicantName String` → `applicantId Long`.

#### `lpco-module/.../repository/ApplicationRepository.java`
- **Task 3**: Added `existsByApplicantNameAndProductNameAndStatusIn` (then replaced in Task 9).
- **Task 5**: Added `findByStatus(ApplicationStatus)`.
- **Task 9**: Replaced applicantName method with `existsByApplicant_IdAndProductNameAndStatusIn`. Added `findByApplicant_Email`.
- **Task 11**: Added `countByStatus`, `findByCreatedAtAfter`, `findByProductNameContainingIgnoreCase`.
- **Task 12**: Added `Page<Application> findByStatus(ApplicationStatus, Pageable)`.

#### `lpco-module/.../service/LpcoService.java`
- **Task 2**: Replaced `RuntimeException` → `EntityNotFoundException`. Added `ApplicantRepository` injection.
- **Task 3**: Duplicate check in `createApplication()`.
- **Task 3.5**: Added `updateApplication()` PATCH method.
- **Task 5**: `updateToApproved()` param changed `String` → `ApplicationStatus`.
- **Task 9**: `createApplication()` fetches `Applicant` by ID. Added `toResponse()` mapper. All returns `Application` → `ApplicationResponse`.
- **Task 11**: Added `searchByKeyword()`, `getByApplicantEmail()`.
- **Task 12**: `getAllApplications()` accepts `Pageable`, returns `Page<ApplicationResponse>`.
- **Task 13**: Added `cancelApplication()`.
- **Task 14**: Added `getApplicationSummary()`, `fetchPaymentInfo()`, `fetchReviewInfo()`.

#### `lpco-module/.../controller/LpcoController.java`
- **Task 1**: Added `@Valid` to `createApplication`.
- **Task 3.5**: Added `PATCH /{id}` endpoint.
- **Task 5**: Added `GET /filter`, `GET /status/{status}`. Changed `updateToApproved` from `Map<String,String>` → `StatusUpdateRequest`.
- **Task 9**: All return types → `ApplicationResponse`.
- **Task 11**: Added `GET /search`.
- **Task 12**: Added `Pageable` + `@PageableDefault` to GET endpoints.
- **Task 13**: Added `DELETE /{id}`.
- **Task 14**: Added `GET /{id}/summary`.

#### `lpco-module/.../resources/lpco.properties`
- **Docker**: `payment.url` and `oga.url` now read from environment variables (`${PAYMENT_URL:...}`, `${OGA_URL:...}`). Added `spring.h2.console.settings.web-allow-others=true`.

#### `payment-module/build.gradle`
- **Task 1**: Added `spring-boot-starter-validation`.

#### `payment-module/.../entity/Payment.java`
- **Task 4**: Added `createdAt`, `updatedAt`, timestamps.
- **Task 7**: Added `remarks` column.

#### `payment-module/.../dto/PaymentRequest.java`
- **Task 1**: Added `@NotNull` on `applicationId`, `@Positive` on `amount`.

#### `payment-module/.../repository/PaymentRepository.java`
- **Task 6**: Added `findByApplicationId`.
- **Task 11**: Added `sumCompletedPayments()` JPQL query, `findByAmountGreaterThan`.

#### `payment-module/.../service/PaymentService.java`
- **Task 2**: `RuntimeException` → `EntityNotFoundException`.
- **Task 6**: Added `getAllPayments(applicationId)`, `getPaymentById(id)`.
- **Task 7**: `completePayment()` accepts `CompletePaymentRequest` for remarks.
- **Task 11**: Added `getStats()`.

#### `payment-module/.../controller/PaymentController.java`
- **Task 1**: Added `@Valid`.
- **Task 6**: Added `GET /payments` and `GET /payments/{id}`.
- **Task 7**: `completePayment` accepts optional `CompletePaymentRequest`.
- **Task 11**: Added `GET /payments/stats`.

#### `payment-module/.../resources/payment.properties`
- **Docker**: `lpco.url` reads from `${LPCO_URL:...}`. Added H2 console web-allow-others.

#### `oga-module/build.gradle`
- **Task 1**: Added `spring-boot-starter-validation`.

#### `oga-module/.../entity/Review.java`
- **Task 4**: Added audit timestamps.
- **Task 10**: Added `reviewerName`, `remarks` columns. Removed inner `ReviewStatus` enum.

#### `oga-module/.../dto/ApprovalRequest.java`
- **Task 10**: `status` changed from `String` → `ReviewStatus` enum. Added `reviewerName` (@NotBlank), `remarks` (optional).

#### `oga-module/.../repository/ReviewRepository.java`
- **Task 11**: Added `findByStatus(ReviewStatus)`, `findByApplicationId(Long)`.

#### `oga-module/.../service/OgaService.java`
- **Task 2**: `RuntimeException` → `EntityNotFoundException`.
- **Task 10**: `approveReview()` accepts full `ApprovalRequest`. Guards against PENDING target status. Stores `reviewerName` + `remarks`.
- **Task 11**: Added `getAllReviews(ReviewStatus)`, `getReviewByApplicationId(Long)`.

#### `oga-module/.../controller/OgaController.java`
- **Task 10**: `@Valid` on `approveReview`. Passes full request to service.
- **Task 11**: `getAllReviews` accepts `?status=` and `?applicationId=` query params.

#### `oga-module/.../resources/oga.properties`
- **Docker**: `lpco.url` reads from `${LPCO_URL:...}`. Added H2 console web-allow-others.

---

## Docker Setup

### Files Added
| File | Purpose |
|------|---------|
| `docker-compose.yml` | Orchestrates all 3 services on a shared `trade-network` bridge |
| `lpco-module/Dockerfile` | Multi-stage build: compiles fat JAR, runs on slim JRE |
| `payment-module/Dockerfile` | Same pattern for Payment service |
| `oga-module/Dockerfile` | Same pattern for OGA service |
| `.dockerignore` | Excludes `build/`, `.gradle/` etc. from Docker build context |

### Key Docker Design Decisions
- **Build context = repo root** — each Dockerfile copies all three modules' sources so the Gradle multi-project build can resolve cross-module dependencies.
- **Inter-service URLs via env vars** — `PAYMENT_URL`, `OGA_URL`, `LPCO_URL` override the `localhost` defaults from `.properties` files so containers reach each other by Docker service name.
- **`restart: on-failure`** — if a service starts before a peer is ready, Docker retries automatically.
- **H2 `web-allow-others=true`** — required for H2 console to be accessible from outside the container.

---

## How to Run

```bash
# 1. Clone / copy this folder to your machine
# 2. From the repo root (where docker-compose.yml lives):
docker-compose up --build

# Services will be available at:
#   LPCO    → http://localhost:8081
#   Payment → http://localhost:8082
#   OGA     → http://localhost:8083

# H2 Consoles (while running):
#   http://localhost:8081/h2-console  (JDBC URL: jdbc:h2:mem:lpco_db)
#   http://localhost:8082/h2-console  (JDBC URL: jdbc:h2:mem:payment_db)
#   http://localhost:8083/h2-console  (JDBC URL: jdbc:h2:mem:oga_db)
```

## Full Test Flow (run in order after startup)

```
# 1. Create applicant
POST http://localhost:8081/api/applicants
{"name":"John Doe","email":"john@example.com","phone":"01711000000"}

# 2. Create application (triggers automatic payment creation)
POST http://localhost:8081/api/applications
{"applicantId":1,"productName":"Laptop"}

# 3. Complete the payment (triggers LPCO status → PAID, auto-creates review)
PUT http://localhost:8082/api/payments/1/complete
{"remarks":"Paid via bank transfer"}

# 4. Approve the review (triggers LPCO status → APPROVED)
PUT http://localhost:8083/api/reviews/1/approve
{"status":"APPROVED","reviewerName":"Jane Officer","remarks":"All documents verified"}

# 5. View cross-module summary
GET http://localhost:8081/api/applications/1/summary

# 6. Test pagination
GET http://localhost:8081/api/applications?page=0&size=5&sort=createdAt,desc

# 7. Test status filter
GET http://localhost:8081/api/applications?status=APPROVED
GET http://localhost:8081/api/applications/status/APPROVED

# 8. Test keyword search
GET http://localhost:8081/api/applications/search?keyword=lap

# 9. Test payment stats
GET http://localhost:8082/api/payments/stats

# 10. Test cancel (create a new one first)
POST http://localhost:8081/api/applications
{"applicantId":1,"productName":"Tablet"}
DELETE http://localhost:8081/api/applications/2
```
