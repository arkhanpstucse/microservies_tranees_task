# Trainee Tasks — Three-Module Trade System

Welcome! This document contains structured hands-on tasks for the **LPCO / Payment / OGA** microservice project.  
Each task tells you **which module to work in**, **which files to touch**, and **what the expected outcome is**.  
Work through the tasks in order — later tasks build on earlier ones.

---

## Project Overview

```
microservice/                  ← root launcher (port agnostic)
├── lpco-module/               ← LPCO Service  (port 8081)
│   └── src/main/java/com/nbr/lpco/
│       ├── controller/LpcoController.java
│       ├── service/LpcoService.java
│       ├── entity/Application.java
│       ├── repository/ApplicationRepository.java
│       └── dto/ApplicationRequest.java  PaymentRequest.java  ReviewRequest.java
├── payment-module/            ← Payment Service (port 8082)
│   └── src/main/java/com/nbr/payment/
│       ├── controller/PaymentController.java
│       ├── service/PaymentService.java
│       ├── entity/Payment.java
│       ├── repository/PaymentRepository.java
│       └── dto/PaymentRequest.java
└── oga-module/                ← OGA Service    (port 8083)
    └── src/main/java/com/nbr/oga/
        ├── controller/OgaController.java
        ├── service/OgaService.java
        ├── entity/Review.java
        ├── repository/ReviewRepository.java
        └── dto/ReviewRequest.java  ApprovalRequest.java
```

### Current Database Tables

| Module  | Table          | Columns                                              |
|---------|----------------|------------------------------------------------------|
| LPCO    | `applications` | `id`, `applicant_name`, `product_name`, `status`     |
| Payment | `payments`     | `id`, `application_id`, `amount`, `status`           |
| OGA     | `reviews`      | `id`, `application_id`, `status`                     |

### Current API Flow

```
POST /api/applications (LPCO)
        └─► auto-calls POST /api/payments (Payment)

PUT /api/payments/{id}/complete (Payment)
        └─► auto-calls PUT /api/applications/{id}/paid (LPCO)
                └─► auto-calls POST /api/reviews (OGA)

PUT /api/reviews/{id}/approve (OGA)
        └─► auto-calls PUT /api/applications/{id}/approved (LPCO)
```

H2 consoles (while the app is running):
- LPCO    → http://localhost:8081/h2-console  (JDBC URL: `jdbc:h2:mem:lpco_db`)
- Payment → http://localhost:8082/h2-console  (JDBC URL: `jdbc:h2:mem:payment_db`)
- OGA     → http://localhost:8083/h2-console  (JDBC URL: `jdbc:h2:mem:oga_db`)

> **⚠️ H2 in-memory data is wiped on every restart.**  
> Because all three databases use `jdbc:h2:mem:...`, every time you stop and restart the  
> application all tables are recreated empty. Any applicants, applications, payments, or reviews  
> you created during the previous run will be gone.  
> This is expected behaviour — keep it in mind while testing multi-step flows across tasks.  
> If you want data to survive restarts during development, change the JDBC URL to a file-based  
> H2 database in the relevant `.properties` file:
> ```properties
> # Replace this:
> spring.datasource.url=jdbc:h2:mem:lpco_db
> # With this (data stored in a file next to the project):
> spring.datasource.url=jdbc:h2:file:./data/lpco_db
> ```

---

## Architecture — Chained Workflow Across All 14 Tasks

The diagram below shows how every task connects across the three modules.  
Use it as a map when you are unsure which file to touch or why a change in one task affects another.

```
┌──────────────────────────────────────────────────────────────────────────────┐
│                           LPCO MODULE (port 8081)                            │
│                                                                              │
│  [Task 8]  Applicant ──────────────────────────────────────────────────┐     │
│            (applicants table)                                          │     │
│                 ↓  @ManyToOne  [Task 9]                                │     │
│  [Task 1,3] Application ──────────────────────── [Task 5,12] GET all   │     │
│  [Task 4]   + createdAt/updatedAt               [Task 11-A] search     │     │
│  [Task 5]   + ApplicationStatus (standalone)    [Task 13]  CANCEL      │     │
│  [Task 9]   + ApplicationResponse DTO           [Task 3.5] PATCH       │     │
│                                                                        │     │
│  [Task 2]  GlobalExceptionHandler                                      │     │
│  [Task 2]  EntityNotFoundException                                     │     │
└──────────────────────────────────────────────────────────────────────┬─┘     │
                                                                       │
           POST /api/payments  ◄───────────────────────────────────────┘
           (auto-triggered on application create)
                                                                       │
┌──────────────────────────────────────────────────────────────────────▼──────┐
│                         PAYMENT MODULE (port 8082)                          │
│                                                                             │
│  [Task 6]   Payment + GET all / GET by ID                                   │
│  [Task 7]   + remarks column                                                │
│  [Task 11-B] + stats endpoint (SUM of completed)                            │
│                                                                             │
│  PUT /api/payments/{id}/complete                                            │
│       │                                                                     │
│       ├─► PUT /api/applications/{id}/paid  ────────────► back to LPCO       │
│       │                                                                     │
└───────┼─────────────────────────────────────────────────────────────────────┘
        │
        │   POST /api/reviews  ◄──────────────────────────────────────────────
        │   (auto-triggered by LPCO.updateToPaid)
        │
┌───────▼─────────────────────────────────────────────────────────────────────┐
│                           OGA MODULE (port 8083)                            │
│                                                                             │
│  [Task 10]   Review + reviewerName + remarks                                │
│  [Task 11-C] + filter by status / find by applicationId                     │
│                                                                             │
│  PUT /api/reviews/{id}/approve  {status: APPROVED | REJECTED}               │
│       │                                                                     │
│       └─► PUT /api/applications/{id}/approved  ────────► back to LPCO       │
│                                                                             │
└─────────────────────────────────────────────────────────────────────────────┘

        [Task 14]  GET /api/applications/{id}/summary  (LPCO)
               calls Payment + OGA modules via RestTemplate
               returns aggregated ApplicationSummaryResponse
```

### Task Dependency Order

The tasks are designed to be completed in order. The table below shows which tasks are  
**independent** (can be done at any time) and which have **hard dependencies**.

| Task | Depends On | Note |
|------|-----------|------|
| 1 | — | Independent |
| 2 | — | Independent, but 1 + 2 together give you clean 400 errors immediately |
| 3 | 1, 2 | Needs `IllegalStateException` handler from Task 2 |
| 3.5 | 3 | Patch endpoint — extends the same service method |
| 4 | — | Independent |
| 5 | 4 | `createdAt` sort requires timestamps from Task 4 |
| 6 | — | Independent (Payment module) |
| 7 | 6 | Extends Payment — needs GET endpoint from Task 6 to verify |
| 8 | 1, 2 | New entity — validation and error handling must be in place |
| 9 | 8 | Cannot join to `Applicant` before it exists |
| 10 | 2 | Needs validation handler for `reviewerName` |
| 11-A | 4, 9 | `findByCreatedAtAfter` needs timestamps; `searchByKeyword` should return `ApplicationResponse` |
| 11-B | 6, 7 | Stats endpoint uses `remarks` column from Task 7 |
| 11-C | 10 | `findByApplicationId` needed by Task 14 |
| 12 | 5, 9 | `Page<ApplicationResponse>` requires both the response DTO and the status filter |
| 13 | 5 | `CANCELLED` enum value added in Task 5 |
| 14 | 9, 11-B, 11-C | Summary aggregates data from all modules; needs the `?applicationId=` query params |

---

## TO-DO Checklist

- [ ] Task 1 — Input Validation
- [ ] Task 2 — Global Exception Handler & Error Response
- [ ] Task 3 — Uniqueness / Duplicate Check
- [ ] Task 3.5 — Update (PATCH) a PENDING Application
- [ ] Task 4 — Audit Timestamps (`createdAt` / `updatedAt`)
- [ ] Task 5 — New API: Get All Applications (with status filter)
- [ ] Task 6 — New API: Get All Payments + Get Payment by ID
- [ ] Task 7 — Extend Payment with `remarks`
- [ ] Task 8 — New Entity: `Applicant` table (LPCO module)
- [ ] Task 9 — Link `Application` → `Applicant` (Foreign Key / Join)
- [ ] Task 10 — Extend Review with `reviewerName` and `remarks`
- [ ] Task 11 — Custom Repository Queries
- [ ] Task 12 — Pagination & Sorting
- [ ] Task 13 — Cancel an Application (new status + new endpoint)
- [ ] Task 14 — Cross-module summary endpoint

---

## Task 1 — Input Validation

**Module:** `lpco-module`  
**Difficulty:** ⭐  

The `ApplicationRequest` DTO currently accepts any value including empty strings.  
Add validation so that bad requests are rejected before they reach the service layer.

### Steps

1. Add the `spring-boot-starter-validation` dependency to `lpco-module/build.gradle`:
   ```groovy
   implementation 'org.springframework.boot:spring-boot-starter-validation'
   ```

2. Open `dto/ApplicationRequest.java` and annotate each field:
   ```java
   @NotBlank(message = "Applicant name must not be blank")
   @Size(min = 2, max = 100, message = "Applicant name must be between 2 and 100 characters")
   private String applicantName;

   @NotBlank(message = "Product name must not be blank")
   @Size(min = 2, max = 100, message = "Product name must be between 2 and 100 characters")
   private String productName;
   ```
   Import: `jakarta.validation.constraints.*`

3. Open `controller/LpcoController.java`. Add `@Valid` before the `@RequestBody` parameter of `createApplication`:
   ```java
   public ResponseEntity<Application> createApplication(@Valid @RequestBody ApplicationRequest request)
   ```

4. **Test it** — send a POST to `http://localhost:8081/api/applications` with an empty body `{}`.  
   You should receive a `400 Bad Request`. Note the default Spring error format — you will improve it in Task 2.

5. Also add `@NotNull` + `@Positive` validation to `payment-module`'s `PaymentRequest`:
   - `applicationId` → `@NotNull`
   - `amount` → `@Positive(message = "Amount must be greater than zero")`

   First add the validation dependency to `payment-module/build.gradle`:
   ```groovy
   implementation 'org.springframework.boot:spring-boot-starter-validation'
   ```

6. Do the same for `oga-module/build.gradle` — the `ApprovalRequest` DTO added in Task 10 also uses `@NotBlank` and `@Size`:
   ```groovy
   implementation 'org.springframework.boot:spring-boot-starter-validation'
   ```

---

## Task 2 — Global Exception Handler & Custom Error Response

**Module:** all three modules  
**Difficulty:** ⭐⭐  

Right now, when something goes wrong the caller gets either a raw Spring error page or a plain `RuntimeException` stack trace.  
Build a consistent, clean error format returned for every error.

### Expected Error Response Format

```json
{
  "timestamp": "2026-03-31T10:15:30",
  "status": 400,
  "error": "Bad Request",
  "message": "Applicant name must not be blank",
  "path": "/api/applications"
}
```

### Steps

1. Create a new class `dto/ErrorResponse.java` in **each** module:
   ```java
   @Data
   @AllArgsConstructor
   public class ErrorResponse {
       private LocalDateTime timestamp;
       private int status;
       private String error;
       private String message;
       private String path;
   }
   ```

2. Create `exception/GlobalExceptionHandler.java` in **each** module, annotated with `@RestControllerAdvice`:

   > **⚠️ Import Warning — Spring Boot 3 uses `jakarta.*`, not `javax.*`**  
   > This project uses Spring Boot 3 which migrated all Java EE APIs to the `jakarta` namespace.  
   > Every import that previously started with `javax.` must now use `jakarta.` instead.  
   > The two most common places trainees get this wrong in the exception handler are:
   >
   > | Class | Correct import (Spring Boot 3) | Wrong import (Spring Boot 2) |
   > |-------|-------------------------------|------------------------------|
   > | `HttpServletRequest` | `jakarta.servlet.http.HttpServletRequest` | ~~`javax.servlet.http.HttpServletRequest`~~ |
   > | `@Valid` | `jakarta.validation.Valid` | ~~`javax.validation.Valid`~~ |
   > | `@NotBlank`, `@Size`, etc. | `jakarta.validation.constraints.*` | ~~`javax.validation.constraints.*`~~ |
   >
   > If your IDE auto-imports `javax.servlet.http.HttpServletRequest`, delete it and re-import  
   > manually with `jakarta`. The code will compile with `javax` if the old dependency is on the  
   > classpath but the servlet container will inject the `jakarta` version at runtime, causing a  
   > `ClassCastException` that is very hard to trace.

   ```java
   @RestControllerAdvice
   public class GlobalExceptionHandler {

       // Handle entity-not-found errors thrown by services
       @ExceptionHandler(RuntimeException.class)
       public ResponseEntity<ErrorResponse> handleRuntimeException(
               RuntimeException ex, HttpServletRequest request) {
           ErrorResponse error = new ErrorResponse(
               LocalDateTime.now(), 404, "Not Found",
               ex.getMessage(), request.getRequestURI()
           );
           return ResponseEntity.status(404).body(error);
       }

       // Handle @Valid / @Validated failures
       @ExceptionHandler(MethodArgumentNotValidException.class)
       public ResponseEntity<ErrorResponse> handleValidation(
               MethodArgumentNotValidException ex, HttpServletRequest request) {
           String message = ex.getBindingResult().getFieldErrors().stream()
               .map(f -> f.getField() + ": " + f.getDefaultMessage())
               .collect(Collectors.joining(", "));
           ErrorResponse error = new ErrorResponse(
               LocalDateTime.now(), 400, "Bad Request",
               message, request.getRequestURI()
           );
           return ResponseEntity.badRequest().body(error);
       }

       // Catch-all
       @ExceptionHandler(Exception.class)
       public ResponseEntity<ErrorResponse> handleGeneric(
               Exception ex, HttpServletRequest request) {
           ErrorResponse error = new ErrorResponse(
               LocalDateTime.now(), 500, "Internal Server Error",
               ex.getMessage(), request.getRequestURI()
           );
           return ResponseEntity.status(500).body(error);
       }
   }
   ```

   > **Required imports for `GlobalExceptionHandler`:**
   > ```java
   > import jakarta.servlet.http.HttpServletRequest;
   > import org.springframework.http.HttpStatus;
   > import org.springframework.http.ResponseEntity;
   > import org.springframework.web.bind.MethodArgumentNotValidException;
   > import org.springframework.web.bind.annotation.ExceptionHandler;
   > import org.springframework.web.bind.annotation.RestControllerAdvice;
   > import java.time.LocalDateTime;
   > import java.util.stream.Collectors;
   > ```
   > If your IDE suggests `javax.servlet.http.HttpServletRequest` instead, reject it — see the warning table above.

   > **⚠️ This version of `GlobalExceptionHandler` is not final.**  
   > Step 3 below replaces the `RuntimeException → 404` handler with `EntityNotFoundException → 404`  
   > and demotes the generic `RuntimeException` handler to `500`.  
   > Task 3 then adds an `IllegalStateException → 409` handler.  
   > Build the handler incrementally as you work through the steps.

3. Replace bare `throw new RuntimeException(...)` calls in each service with a custom `EntityNotFoundException`:

   **Step 3a** — Create `exception/EntityNotFoundException.java` in **each** module:
   ```java
   package com.nbr.lpco.exception;  // change package per module: com.nbr.payment / com.nbr.oga

   public class EntityNotFoundException extends RuntimeException {

       private final String entityName;
       private final Object entityId;

       public EntityNotFoundException(String entityName, Object entityId) {
           super(entityName + " not found with id: " + entityId);
           this.entityName = entityName;
           this.entityId = entityId;
       }

       // Convenience constructor when you already have the full message
       public EntityNotFoundException(String message) {
           super(message);
           this.entityName = null;
           this.entityId = null;
       }

       public String getEntityName() { return entityName; }
       public Object getEntityId()   { return entityId; }
   }
   ```

   **Step 3b** — Replace every `throw new RuntimeException("... not found ...")` in service classes.

   In `LpcoService.java`:
   ```java
   // Before
   .orElseThrow(() -> new RuntimeException("Application not found with id: " + id));

   // After
   .orElseThrow(() -> new EntityNotFoundException("Application", id));
   ```

   In `PaymentService.java`:
   ```java
   // Before
   .orElseThrow(() -> new RuntimeException("Payment not found with id: " + id));

   // After
   .orElseThrow(() -> new EntityNotFoundException("Payment", id));
   ```

   In `OgaService.java`:
   ```java
   // Before
   .orElseThrow(() -> new RuntimeException("Review not found with id: " + id));

   // After
   .orElseThrow(() -> new EntityNotFoundException("Review", id));
   ```

   **Step 3c** — Add a **dedicated handler** for `EntityNotFoundException` in `GlobalExceptionHandler.java`  
   and **demote** the generic `RuntimeException` handler to `500` so it no longer swallows unexpected errors:
   ```java
   // Handles EntityNotFoundException → 404
   @ExceptionHandler(EntityNotFoundException.class)
   public ResponseEntity<ErrorResponse> handleEntityNotFound(
           EntityNotFoundException ex, HttpServletRequest request) {
       ErrorResponse error = new ErrorResponse(
           LocalDateTime.now(), 404, "Not Found",
           ex.getMessage(), request.getRequestURI()
       );
       return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
   }

   // Handles unexpected RuntimeExceptions → 500  (no longer 404)
   @ExceptionHandler(RuntimeException.class)
   public ResponseEntity<ErrorResponse> handleRuntimeException(
           RuntimeException ex, HttpServletRequest request) {
       ErrorResponse error = new ErrorResponse(
           LocalDateTime.now(), 500, "Internal Server Error",
           ex.getMessage(), request.getRequestURI()
       );
       return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
   }
   ```
   > **Why the order matters:** Spring picks the most specific handler first. Because `EntityNotFoundException`  
   > extends `RuntimeException`, placing the `EntityNotFoundException` handler above the `RuntimeException`  
   > handler (or simply having it defined at all) ensures 404s are never mistakenly returned as 500s.

4. **Test it:**
   - `GET /api/applications/999` → should return `404` with your JSON format.
   - `POST /api/applications` with `{}` → should return `400` with field-level messages.

---

## Task 3 — Uniqueness / Duplicate Check

**Module:** `lpco-module`  
**Difficulty:** ⭐⭐  

Prevent creating a duplicate application for the same applicant and product when one is already `PENDING` or `PAID`.

### Steps

1. Open `repository/ApplicationRepository.java`. Add:
   ```java
   boolean existsByApplicantNameAndProductNameAndStatusIn(
       String applicantName, String productName, List<ApplicationStatus> statuses);
   ```

2. Open `service/LpcoService.java`. At the top of `createApplication()`, before saving, add:
   ```java
   boolean duplicate = applicationRepository.existsByApplicantNameAndProductNameAndStatusIn(
       request.getApplicantName(),
       request.getProductName(),
       List.of(ApplicationStatus.PENDING, ApplicationStatus.PAID)
   );
   if (duplicate) {
       throw new IllegalStateException(
           "An active application already exists for '"
           + request.getApplicantName() + "' with product '" + request.getProductName() + "'");
   }
   ```

3. Add a handler for `IllegalStateException` in your `GlobalExceptionHandler` that returns `409 Conflict`:
   ```java
   // Handles duplicate / business-rule violations → 409
   @ExceptionHandler(IllegalStateException.class)
   public ResponseEntity<ErrorResponse> handleConflict(
           IllegalStateException ex, HttpServletRequest request) {
       ErrorResponse error = new ErrorResponse(
           LocalDateTime.now(), 409, "Conflict",
           ex.getMessage(), request.getRequestURI()
       );
       return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
   }
   ```
   Add this method to the `GlobalExceptionHandler` in **all three modules** — the same pattern is used for email conflicts (Task 8) and review status violations (Task 10).

4. **Test it:**
   - Create an application for `John Doe / Laptop` → success.
   - Try to create the same application again → `409 Conflict`.
   - Complete the payment and approve the review for that application (status = `APPROVED`).
   - Create `John Doe / Laptop` again → it should now **succeed** (because the old one is `APPROVED`, not `PENDING`/`PAID`).

> **⚠️ Logic note — what if the user wants to change their PENDING application instead of creating a new one?**  
> The current duplicate check blocks re-submission while an application is `PENDING` or `PAID`, which is correct  
> for preventing accidental duplicates. However it also blocks a legitimate case: the applicant made a typo  
> in their product name and wants to correct it before payment.  
> A `409 Conflict` with no way forward is a poor user experience.

### Task 3.5 — Update (PATCH) an Existing Application

**Difficulty:** ⭐⭐  

Add a `PATCH /api/applications/{id}` endpoint that lets an applicant update `productName`  
**only while the application is still `PENDING`**. Once it moves to `PAID` or beyond, updates are locked.

1. Create `dto/ApplicationUpdateRequest.java` — only `productName` is patchable:
   ```java
   @Data
   @NoArgsConstructor
   @AllArgsConstructor
   public class ApplicationUpdateRequest {
       @NotBlank(message = "Product name must not be blank")
       @Size(min = 2, max = 100)
       private String productName;
   }
   ```

2. Add to `LpcoService`:
   ```java
   public Application updateApplication(Long id, ApplicationUpdateRequest request) {
       Application application = getApplication(id);
       if (application.getStatus() != ApplicationStatus.PENDING) {
           throw new IllegalStateException(
               "Application can only be updated while PENDING. Current status: "
               + application.getStatus());
       }
       application.setProductName(request.getProductName());
       return applicationRepository.save(application);
   }
   ```

3. Add to `LpcoController`:
   ```java
   @PatchMapping("/{id}")
   public ResponseEntity<Application> updateApplication(
           @PathVariable Long id,
           @Valid @RequestBody ApplicationUpdateRequest request) {
       return ResponseEntity.ok(lpcoService.updateApplication(id, request));
   }
   ```
   > **After Task 9 is done**, update the return type of both the service method and this controller  
   > endpoint from `Application` to `ApplicationResponse`, and call `toResponse()` in the service  
   > before returning — the same change you make to all other `LpcoService` methods in Task 9 Step 5.

4. **Test it:**
   - Create `John Doe / Lapto` (typo) → note the ID returned (e.g. `1`).
   - `PATCH /api/applications/1` with `{"productName": "Laptop"}` → corrected.
   - Complete the payment → try `PATCH` again → `409 Conflict` (locked because status is `PAID`).

---

## Task 4 — Audit Timestamps

**Module:** all three modules  
**Difficulty:** ⭐  

Add `createdAt` and `updatedAt` columns to every entity so you can see when records were inserted and last modified.

### Steps

1. Add to **each** entity (`Application`, `Payment`, `Review`):
   ```java
   @Column(name = "created_at", nullable = false, updatable = false)
   private LocalDateTime createdAt;

   @Column(name = "updated_at")
   private LocalDateTime updatedAt;

   @PrePersist
   protected void onCreate() {
       this.createdAt = LocalDateTime.now();
       this.updatedAt = LocalDateTime.now();
   }

   @PreUpdate
   protected void onUpdate() {
       this.updatedAt = LocalDateTime.now();
   }
   ```

2. Verify via H2 console that both columns appear after an insert and that `updated_at` changes when you complete a payment.

3. **Bonus:** Include `createdAt` and `updatedAt` in all API responses. Open the H2 console and run:
   ```sql
   SELECT * FROM applications;
   SELECT * FROM payments;
   SELECT * FROM reviews;
   ```

---

## Task 5 — New API: Get All Applications (with optional status filter)

**Module:** `lpco-module`  
**Difficulty:** ⭐⭐  

Add an endpoint that returns all applications and optionally filters them by status.

### Expected Endpoints

| Method | URL                                          | Style          | Description                         |
|--------|----------------------------------------------|----------------|-------------------------------------|
| GET    | `/api/applications`                          | —              | Returns all applications            |
| GET    | `/api/applications?status=PENDING`           | Query param    | Returns only PENDING applications   |
| GET    | `/api/applications?status=PAID`              | Query param    | Returns only PAID applications      |
| GET    | `/api/applications?status=APPROVED`          | Query param    | Returns only APPROVED applications  |
| GET    | `/api/applications?status=REJECTED`          | Query param    | Returns only REJECTED applications  |
| GET    | `/api/applications?status=CANCELLED`         | Query param    | Returns only CANCELLED applications |
| GET    | `/api/applications/status/PENDING`           | Path variable  | Returns only PENDING applications   |
| GET    | `/api/applications/status/PAID`              | Path variable  | Returns only PAID applications      |
| GET    | `/api/applications/status/APPROVED`          | Path variable  | Returns only APPROVED applications  |
| GET    | `/api/applications/status/REJECTED`          | Path variable  | Returns only REJECTED applications  |
| GET    | `/api/applications/status/CANCELLED`         | Path variable  | Returns only CANCELLED applications |

> Both styles call the same service method internally — only the controller mappings differ.

### Steps

1. The `ApplicationStatus` enum is currently defined as an **inner enum** inside `Application.java`.  
   Before touching any other file, decide where it should live using the rule below.

   > ### Best Practice: Inner enum vs. Standalone enum
   >
   > | Situation | Recommendation |
   > |-----------|---------------|
   > | The enum is used **only inside its own entity** (nowhere else) | Keep it as an **inner enum** — it is conceptually owned by that class and co-locating them is idiomatic Java |
   > | The enum is referenced in **two or more classes** (service, controller, repository, DTO, etc.) | Extract it to a **standalone file** — inner enums force every outside caller to write `Application.ApplicationStatus`, which is verbose and creates unnecessary coupling to the entity class |
   >
   > **In this project `ApplicationStatus` is used across:**
   > - `Application.java` (entity field)
   > - `ApplicationRepository.java` (repository query methods)
   > - `LpcoService.java` (service logic)
   > - `LpcoController.java` (`@PathVariable` / `@RequestParam`)
   > - `StatusUpdateRequest.java` (DTO field)
   >
   > Because it crosses multiple layers, **standalone is the correct choice here**.

   Extract it into its own top-level file.

   > **⚠️ Package placement — avoid circular dependencies as the project grows**  
   > Where you put the standalone enum file matters more than it first appears.
   >
   > | Option | Package | When to use |
   > |--------|---------|-------------|
   > | **A — entity package** (used here) | `com.nbr.lpco.entity` | Fine for a small single-module project where DTOs and entities are in the same module. Simple, zero extra setup. |
   > | **B — model/enums package** | `com.nbr.lpco.model` or `com.nbr.lpco.enums` | Use this when your DTO package must **not** import from the entity package (e.g. if entities pull in heavy JPA dependencies that DTOs should not see). Avoids `dto → entity` circular imports. |
   > | **C — shared module** | separate `common` Gradle module | Use when enums are shared across multiple microservices (rare at trainee level, common in production). |
   >
   > **For this project:** Option A (`entity` package) is fine because all layers live inside the same  
   > `lpco-module`. If you later split DTOs into their own Gradle module, move the enum to a `model` package first.

   Create `entity/ApplicationStatus.java`:
   ```java
   package com.nbr.lpco.entity;

   public enum ApplicationStatus {
       PENDING,
       PAID,
       APPROVED,
       REJECTED,
       CANCELLED   // added in Task 13 — add it now so all tasks compile together
   }
   ```

   Then remove the inner enum from `Application.java`:
   ```java
   // Remove this block from Application.java
   public enum ApplicationStatus {
       PENDING,
       PAID,
       APPROVED,
       REJECTED
   }
   ```

   The `@Enumerated(EnumType.STRING)` annotation on the `status` field in `Application.java` stays unchanged —  
   JPA resolves it correctly whether the enum is inner or standalone, as long as both are in the same package.

   **Enforce that only `ApplicationStatus` values are accepted — no raw strings allowed anywhere:**

   **a) Entity layer** — `Application.java` already uses `@Enumerated(EnumType.STRING)` which stores  
   the enum name as a string in the database. JPA will throw an exception if the database contains  
   a value that doesn't match any enum constant. You can also add a database-level check constraint  
   via `columnDefinition`:
   ```java
   @Enumerated(EnumType.STRING)
   @Column(nullable = false, columnDefinition = "VARCHAR(20) CHECK (status IN ('PENDING','PAID','APPROVED','REJECTED','CANCELLED'))")
   private ApplicationStatus status;
   ```

   > **⚠️ H2 gotcha — CHECK constraints are not reliably enforced in all H2 modes**  
   > H2 in in-memory mode (`jdbc:h2:mem:...`) parses `CHECK` constraints in DDL but **does not always  
   > enforce them at insert/update time** depending on the H2 version and compatibility mode in use.  
   > This means a bad value written directly via JDBC (bypassing JPA) may silently succeed in H2  
   > even though the same SQL would be rejected by PostgreSQL or Oracle.  
   >
   > **What this means for you:**  
   > - Do **not** rely on the `CHECK` constraint as your primary guard — treat it as a last line of  
   >   defence for production databases only.  
   > - Your **primary guards are the DTO/Jackson layer and the service layer** (steps b–d below),  
   >   because they return a clean `400 Bad Request` with a readable message rather than an opaque  
   >   `500 Internal Server Error` from a DB constraint violation.  
   > - If you want to verify constraint enforcement locally, switch H2 to PostgreSQL compatibility  
   >   mode by adding `MODE=PostgreSQL` to the JDBC URL in your `.properties` file:  
   >   ```properties
   >   spring.datasource.url=jdbc:h2:mem:lpco_db;MODE=PostgreSQL
   >   ```

   **b) DTO / Request layer** — any DTO that accepts a status from the caller must declare it as  
   `ApplicationStatus`, never `String`. Spring's `HttpMessageConverter` (Jackson) will automatically  
   reject unknown values with a `400` error.  
   If you currently have a `Map<String, String>` receiving the status (e.g. in `updateToApproved`),  
   replace it with a proper DTO:
   ```java
   // dto/StatusUpdateRequest.java
   @Data
   @NoArgsConstructor
   @AllArgsConstructor
   public class StatusUpdateRequest {
       @NotNull(message = "Status must not be null")
       private ApplicationStatus status;
   }
   ```
   Then update the controller method signature:
   ```java
   // Before
   @PutMapping("/{id}/approved")
   public ResponseEntity<Application> updateToApproved(
           @PathVariable Long id,
           @RequestBody Map<String, String> request) {
       String status = request.get("status");
       ...
   }

   // After
   @PutMapping("/{id}/approved")
   public ResponseEntity<Application> updateToApproved(
           @PathVariable Long id,
           @Valid @RequestBody StatusUpdateRequest request) {
       ...
   }
   ```

   **c) Service layer** — `LpcoService.updateToApproved()` currently accepts a raw `String` and does  
   a manual `equalsIgnoreCase` check. Replace the parameter type with `ApplicationStatus` so the  
   compiler enforces valid values — no runtime string comparison needed:
   ```java
   // Before
   public Application updateToApproved(Long id, String status) {
       if ("APPROVED".equalsIgnoreCase(status)) { ... }
       else if ("REJECTED".equalsIgnoreCase(status)) { ... }
       else { throw new RuntimeException("Invalid status: " + status); }
   }

   // After
   public Application updateToApproved(Long id, ApplicationStatus status) {
       Application application = applicationRepository.findById(id)
           .orElseThrow(() -> new EntityNotFoundException("Application", id));
       application.setStatus(status);   // enum already guarantees a valid value
       return applicationRepository.save(application);
   }
   ```
   > After completing Task 9, update the return type to `ApplicationResponse` and wrap the return  
   > with `toResponse()` — consistent with all other service methods.

   **d) Path variable / query param** — because `@PathVariable ApplicationStatus status` and  
   `@RequestParam ApplicationStatus status` tell Spring to convert the incoming string to the enum,  
   any value not in the enum will be caught by the `MethodArgumentTypeMismatchException` handler  
   (added in Step 4 below) and returned as `400 Bad Request` before it ever reaches the service.

   > **Summary of enforcement layers (outermost → innermost):**
   >
   > | Layer       | Mechanism                                      | Error returned       | Reliability on H2 |
   > |-------------|------------------------------------------------|----------------------|-------------------|
   > | DTO field   | `@NotNull` + `ApplicationStatus` type          | `400 Bad Request`    | ✅ Always         |
   > | Request body| Jackson deserialization to `ApplicationStatus` | `400 Bad Request`    | ✅ Always         |
   > | Path var    | Spring type conversion + `MethodArgumentTypeMismatchException` handler | `400 Bad Request` | ✅ Always |
   > | Query param | Spring type conversion + `MethodArgumentTypeMismatchException` handler | `400 Bad Request` | ✅ Always |
   > | Service     | `ApplicationStatus` parameter type            | Compile-time error   | ✅ Always         |
   > | Entity/JPA  | `@Enumerated(EnumType.STRING)`                 | Mapping exception    | ✅ Always         |
   > | Database    | `CHECK` constraint in `columnDefinition`       | DB exception → `500` | ⚠️ Not enforced by H2 in-memory; works in PostgreSQL/Oracle |
   >
   > **Prioritise the top layers.** A `400` with a readable message is always a better outcome than  
   > a `500` from a database constraint — fix problems at the earliest possible point.

2. Add to `ApplicationRepository`:
   ```java
   List<Application> findByStatus(ApplicationStatus status);
   ```

3. Add to `LpcoService`:
   ```java
   public List<Application> getAllApplications(ApplicationStatus status) {
       if (status != null) {
           return applicationRepository.findByStatus(status);
       }
       return applicationRepository.findAll();
   }
   ```

4. Add to `LpcoController`:

   **Endpoint A — Get all applications (no filter):**
   ```java
   @GetMapping
   public ResponseEntity<List<Application>> getAllApplications() {
       return ResponseEntity.ok(lpcoService.getAllApplications(null));
   }
   ```

   **Endpoint B — Get applications filtered by status via `@RequestParam` (optional query parameter):**
   ```java
   @GetMapping("/filter")
   public ResponseEntity<List<Application>> getApplicationsByParam(
           @RequestParam(required = false) ApplicationStatus status) {
       return ResponseEntity.ok(lpcoService.getAllApplications(status));
   }
   ```
   > `required = false` means the query param is optional. Calling `/api/applications/filter`  
   > without `?status=` returns all applications, just like Endpoint A.

   **Endpoint C — Get applications filtered by status via `@PathVariable`:**
   ```java
   @GetMapping("/status/{status}")
   public ResponseEntity<List<Application>> getApplicationsByPath(
           @PathVariable ApplicationStatus status) {
       return ResponseEntity.ok(lpcoService.getAllApplications(status));
   }
   ```

   > **⚠️ Return type upgrade required after Task 9**  
   > The three endpoints above currently return `List<Application>` (the raw JPA entity).  
   > After you complete **Task 9** and introduce `ApplicationResponse` + the `toResponse()` mapper,  
   > you **must** come back here and update all three endpoint return types, the service method  
   > signature, and the repository calls to return `List<ApplicationResponse>` (or  
   > `Page<ApplicationResponse>` once Task 12 is done). Returning the raw entity after Task 9 will  
   > cause a `LazyInitializationException` at serialisation time because the `@ManyToOne` applicant  
   > relationship is `FetchType.LAZY` and the JPA session will already be closed by the time Jackson  
   > tries to traverse it.
   >
   > Quick reference — final signatures after Task 9:
   > ```java
   > // Service
   > public List<ApplicationResponse> getAllApplications(ApplicationStatus status) { ... }
   >
   > // Controller (all three endpoints)
   > public ResponseEntity<List<ApplicationResponse>> getAllApplications() { ... }
   > public ResponseEntity<List<ApplicationResponse>> getApplicationsByParam(...) { ... }
   > public ResponseEntity<List<ApplicationResponse>> getApplicationsByPath(...) { ... }
   > ```
   > The path variable is **mandatory** — omitting it would not match this mapping at all.  
   > Both Endpoint B and Endpoint C call the same service method; only the way the  
   > caller supplies the filter value differs.

   **Add to `GlobalExceptionHandler` — handle invalid enum values for both styles:**
   ```java
   @ExceptionHandler(MethodArgumentTypeMismatchException.class)
   public ResponseEntity<ErrorResponse> handleTypeMismatch(
           MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
       String message = "Invalid value '" + ex.getValue() + "' for parameter '" + ex.getName() + "'. "
           + "Accepted values: " + Arrays.toString(ex.getRequiredType().getEnumConstants());
       ErrorResponse error = new ErrorResponse(
           LocalDateTime.now(), 400, "Bad Request", message, request.getRequestURI()
       );
       return ResponseEntity.badRequest().body(error);
   }
   ```
   > This handler catches bad values for **both** `@RequestParam` and `@PathVariable` enum  
   > conversions, so you only need to write it once.

5. **Test it** via Postman or curl:
   ```
   GET http://localhost:8081/api/applications                          ← all applications (no filter)

   -- Query param style --
   GET http://localhost:8081/api/applications/filter                   ← all applications (param omitted)
   GET http://localhost:8081/api/applications/filter?status=PENDING    ← only PENDING
   GET http://localhost:8081/api/applications/filter?status=APPROVED   ← only APPROVED
   GET http://localhost:8081/api/applications/filter?status=PAID       ← only PAID
   GET http://localhost:8081/api/applications/filter?status=REJECTED   ← only REJECTED
   GET http://localhost:8081/api/applications/filter?status=UNKNOWN    ← 400 Bad Request

   -- Path variable style --
   GET http://localhost:8081/api/applications/status/PENDING           ← only PENDING
   GET http://localhost:8081/api/applications/status/APPROVED          ← only APPROVED
   GET http://localhost:8081/api/applications/status/PAID              ← only PAID
   GET http://localhost:8081/api/applications/status/REJECTED          ← only REJECTED
   GET http://localhost:8081/api/applications/status/UNKNOWN           ← 400 Bad Request with accepted values list
   ```

---

## Task 6 — New API: Get All Payments + Get Payment by ID

**Module:** `payment-module`  
**Difficulty:** ⭐  

The Payment module currently has no read endpoints. Add them.

### Expected Endpoints

| Method | URL                         | Description               |
|--------|-----------------------------|---------------------------|
| GET    | `/api/payments`             | Returns all payments      |
| GET    | `/api/payments/{id}`        | Returns a single payment  |
| GET    | `/api/payments?applicationId=1` | Returns payments for a specific application |

### Steps

1. Add to `PaymentRepository`:
   ```java
   List<Payment> findByApplicationId(Long applicationId);
   ```

2. Add to `PaymentService`:
   ```java
   public List<Payment> getAllPayments(Long applicationId) {
       if (applicationId != null) {
           return paymentRepository.findByApplicationId(applicationId);
       }
       return paymentRepository.findAll();
   }

   public Payment getPaymentById(Long id) {
       return paymentRepository.findById(id)
           .orElseThrow(() -> new EntityNotFoundException("Payment not found with id: " + id));
   }
   ```

3. Add two new `@GetMapping` methods to `PaymentController`:
   ```java
   @GetMapping
   public ResponseEntity<List<Payment>> getAllPayments(
           @RequestParam(required = false) Long applicationId) {
       return ResponseEntity.ok(paymentService.getAllPayments(applicationId));
   }

   @GetMapping("/{id}")
   public ResponseEntity<Payment> getPaymentById(@PathVariable Long id) {
       return ResponseEntity.ok(paymentService.getPaymentById(id));
   }
   ```

4. **Test it:**
   ```
   GET http://localhost:8082/api/payments
   GET http://localhost:8082/api/payments/1
   GET http://localhost:8082/api/payments?applicationId=1
   GET http://localhost:8082/api/payments/999   ← should return 404
   ```

---

## Task 7 — Extend Payment with `remarks`

**Module:** `payment-module`  
**Difficulty:** ⭐  

When completing a payment an operator should be able to optionally include a free-text `remarks` field  
(e.g. `"Payment received via bank transfer ref #TXN-2026-001"`).

### Steps

1. Add a nullable column to `Payment.java`:
   ```java
   @Column(length = 500)
   private String remarks;
   ```

2. Create a new `CompletePaymentRequest.java` DTO in the `dto` package:
   ```java
   @Data
   @NoArgsConstructor
   @AllArgsConstructor
   public class CompletePaymentRequest {
       @Size(max = 500, message = "Remarks must not exceed 500 characters")
       private String remarks;
   }
   ```

3. Update `PaymentController.completePayment` to accept an optional `@RequestBody`:
   ```java
   @PutMapping("/{id}/complete")
   public ResponseEntity<Payment> completePayment(
           @PathVariable Long id,
           @RequestBody(required = false) CompletePaymentRequest request) {
       Payment payment = paymentService.completePayment(id, request);
       return ResponseEntity.ok(payment);
   }
   ```

4. Update `PaymentService.completePayment` to accept and store the remarks:
   ```java
   public Payment completePayment(Long id, CompletePaymentRequest request) {
       Payment payment = paymentRepository.findById(id)
           .orElseThrow(() -> new EntityNotFoundException("Payment", id));
       payment.setStatus(Payment.PaymentStatus.COMPLETED);
       if (request != null && request.getRemarks() != null) {
           payment.setRemarks(request.getRemarks());
       }
       Payment saved = paymentRepository.save(payment);
       notifyLpcoModule(saved.getApplicationId());   // triggers LPCO → updateToPaid
       return saved;
   }
   ```
   > `request` is `null` when the caller omits the body entirely (because `@RequestBody(required = false)`  
   > is used in the controller). The null-check prevents a `NullPointerException` in that case.

5. **Test it:**
   - Complete a payment without a body → remarks should be `null`.
   - Complete a payment with `{"remarks": "Paid via SWIFT"}` → remarks should be stored.
   - Check `GET /api/payments/1` — the `remarks` field should appear in the response.

---

## Task 8 — New Entity: `Applicant` Table (LPCO Module)

**Module:** `lpco-module`  
**Difficulty:** ⭐⭐⭐  

Create a separate `Applicant` entity to hold reusable applicant information.

### New Table: `applicants`

| Column   | Type         | Constraint      |
|----------|--------------|-----------------|
| `id`     | BIGINT       | PK, auto        |
| `name`   | VARCHAR(100) | NOT NULL        |
| `email`  | VARCHAR(150) | NOT NULL, UNIQUE |
| `phone`  | VARCHAR(20)  | nullable        |

### Steps

1. Create `entity/Applicant.java`:
   ```java
   @Entity
   @Table(name = "applicants")
   @Data @NoArgsConstructor @AllArgsConstructor
   public class Applicant {
       @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
       private Long id;

       @Column(nullable = false, length = 100)
       private String name;

       @Column(nullable = false, unique = true, length = 150)
       private String email;

       @Column(length = 20)
       private String phone;
   }
   ```

2. Create `repository/ApplicantRepository.java`:
   ```java
   public interface ApplicantRepository extends JpaRepository<Applicant, Long> {
       Optional<Applicant> findByEmail(String email);
       boolean existsByEmail(String email);
   }
   ```

3. Create `dto/ApplicantRequest.java` with validation:
   ```java
   @Data
   @NoArgsConstructor
   @AllArgsConstructor
   public class ApplicantRequest {
       @NotBlank(message = "Name must not be blank")
       @Size(max = 100, message = "Name must not exceed 100 characters")
       private String name;

       @NotBlank(message = "Email must not be blank")
       @Email(message = "Email must be a valid address")
       private String email;

       @Size(max = 20, message = "Phone must not exceed 20 characters")
       private String phone;  // optional
   }
   ```

4. Create `service/ApplicantService.java`:
   ```java
   @Service
   public class ApplicantService {

       private final ApplicantRepository applicantRepository;

       @Autowired
       public ApplicantService(ApplicantRepository applicantRepository) {
           this.applicantRepository = applicantRepository;
       }

       public Applicant createApplicant(ApplicantRequest request) {
           if (applicantRepository.existsByEmail(request.getEmail())) {
               throw new IllegalStateException(
                   "An applicant with email '" + request.getEmail() + "' already exists");
           }
           Applicant applicant = new Applicant();
           applicant.setName(request.getName());
           applicant.setEmail(request.getEmail());
           applicant.setPhone(request.getPhone());
           return applicantRepository.save(applicant);
       }

       public Applicant getApplicant(Long id) {
           return applicantRepository.findById(id)
               .orElseThrow(() -> new EntityNotFoundException("Applicant", id));
       }

       public List<Applicant> getAllApplicants() {
           return applicantRepository.findAll();
       }

       public Applicant updateApplicant(Long id, ApplicantRequest request) {
           Applicant applicant = getApplicant(id);
           // If the email is being changed, check the new email isn't already taken by someone else
           if (!applicant.getEmail().equalsIgnoreCase(request.getEmail())
                   && applicantRepository.existsByEmail(request.getEmail())) {
               throw new IllegalStateException(
                   "Email '" + request.getEmail() + "' is already used by another applicant");
           }
           applicant.setName(request.getName());
           applicant.setEmail(request.getEmail());
           applicant.setPhone(request.getPhone());
           return applicantRepository.save(applicant);
       }
   }
   ```

5. Create `controller/ApplicantController.java`:
   ```java
   @RestController
   @RequestMapping("/api/applicants")
   public class ApplicantController {

       private final ApplicantService applicantService;

       @Autowired
       public ApplicantController(ApplicantService applicantService) {
           this.applicantService = applicantService;
       }

       @PostMapping
       public ResponseEntity<Applicant> createApplicant(@Valid @RequestBody ApplicantRequest request) {
           return ResponseEntity.status(HttpStatus.CREATED).body(applicantService.createApplicant(request));
       }

       @GetMapping
       public ResponseEntity<List<Applicant>> getAllApplicants() {
           return ResponseEntity.ok(applicantService.getAllApplicants());
       }

       @GetMapping("/{id}")
       public ResponseEntity<Applicant> getApplicant(@PathVariable Long id) {
           return ResponseEntity.ok(applicantService.getApplicant(id));
       }

       @PutMapping("/{id}")
       public ResponseEntity<Applicant> updateApplicant(
               @PathVariable Long id,
               @Valid @RequestBody ApplicantRequest request) {
           return ResponseEntity.ok(applicantService.updateApplicant(id, request));
       }
   }
   ```

6. **Test it:**
   - `POST /api/applicants` with `{"name":"John Doe","email":"john@example.com","phone":"01711000000"}` → `201 Created`.
   - `POST /api/applicants` with the same email again → `409 Conflict`.
   - `GET /api/applicants` → list with one entry.
   - `GET /api/applicants/999` → `404 Not Found` with your `ErrorResponse` format.
   - `PUT /api/applicants/1` changing email to one already used by another applicant → `409 Conflict`.
   - `PUT /api/applicants/1` changing email to the **same** email it already has → `200 OK` (the self-check in `updateApplicant` uses `equalsIgnoreCase` to allow this).

---

## Task 9 — Link `Application` → `Applicant` (Foreign Key Join)

**Module:** `lpco-module`  
**Difficulty:** ⭐⭐⭐  

Connect the `applications` table to the `applicants` table with a real JPA relationship.

### Target Schema

```
applicants          applications
----------          ------------
id  ◄───────────── applicant_id (FK)
name                product_name
email               status
phone               created_at
```

### Steps

> **⚠️ Compilation break warning — Task 3 code will stop compiling after Step 1**  
> Task 3 added this method to `ApplicationRepository`:
> ```java
> boolean existsByApplicantNameAndProductNameAndStatusIn(
>     String applicantName, String productName, List<ApplicationStatus> statuses);
> ```
> And called it in `LpcoService.createApplication()` using `request.getApplicantName()`.  
> Once you remove the `applicantName` column from `Application` in Step 1 below, **both of these  
> will fail to compile**. Follow Step 1b to update them before moving on.

1. **Modify `Application.java`** — remove the plain `applicantName` String column and replace it with a `@ManyToOne` relationship:
   ```java
   @ManyToOne(fetch = FetchType.LAZY)
   @JoinColumn(name = "applicant_id", nullable = false)
   private Applicant applicant;
   ```
   > **Note:** Using `FetchType.LAZY` means the applicant data is only loaded when accessed. This is the recommended default for `@ManyToOne`.

   **Step 1b — Migrate the duplicate-check logic from Task 3** to use `applicant.id` instead of the removed `applicantName` field.

   Update `ApplicationRepository.java` — replace the old method:
   ```java
   // Remove this (applicantName column no longer exists)
   boolean existsByApplicantNameAndProductNameAndStatusIn(
       String applicantName, String productName, List<ApplicationStatus> statuses);

   // Add this instead (uses the FK relationship)
   boolean existsByApplicant_IdAndProductNameAndStatusIn(
       Long applicantId, String productName, List<ApplicationStatus> statuses);
   ```
   > Spring Data JPA traverses `@ManyToOne` relationships in derived query names using `_`  
   > as a path separator, so `Applicant_Id` means "navigate to the `applicant` field, then read its `id`".

   Update `LpcoService.createApplication()` — replace the old check:
   ```java
   // Remove this
   boolean duplicate = applicationRepository.existsByApplicantNameAndProductNameAndStatusIn(
       request.getApplicantName(), request.getProductName(),
       List.of(ApplicationStatus.PENDING, ApplicationStatus.PAID));

   // Add this
   boolean duplicate = applicationRepository.existsByApplicant_IdAndProductNameAndStatusIn(
       request.getApplicantId(), request.getProductName(),
       List.of(ApplicationStatus.PENDING, ApplicationStatus.PAID));
   if (duplicate) {
       throw new IllegalStateException(
           "An active application already exists for applicant ID "
           + request.getApplicantId() + " with product '" + request.getProductName() + "'");
   }
   ```

2. **Modify `ApplicationRequest.java`** — replace `applicantName` with `applicantId` (keep `productName`):
   ```java
   @Data
   @NoArgsConstructor
   @AllArgsConstructor
   public class ApplicationRequest {

       @NotNull(message = "Applicant ID is required")
       private Long applicantId;

       @NotBlank(message = "Product name must not be blank")
       @Size(min = 2, max = 100, message = "Product name must be between 2 and 100 characters")
       private String productName;
   }
   ```

3. **Modify `LpcoService.createApplication()`** — look up the `Applicant` by ID and set it on the entity:
   ```java
   public ApplicationResponse createApplication(ApplicationRequest request) {
       // Duplicate check (updated in Task 9 Step 1b)
       boolean duplicate = applicationRepository.existsByApplicant_IdAndProductNameAndStatusIn(
           request.getApplicantId(), request.getProductName(),
           List.of(ApplicationStatus.PENDING, ApplicationStatus.PAID));
       if (duplicate) {
           throw new IllegalStateException(
               "An active application already exists for applicant ID "
               + request.getApplicantId() + " with product '" + request.getProductName() + "'");
       }

       Applicant applicant = applicantRepository.findById(request.getApplicantId())
           .orElseThrow(() -> new EntityNotFoundException("Applicant", request.getApplicantId()));

       Application application = new Application();
       application.setApplicant(applicant);
       application.setProductName(request.getProductName());
       application.setStatus(ApplicationStatus.PENDING);

       Application saved = applicationRepository.save(application);
       createPaymentInPaymentModule(saved.getId());
       return toResponse(saved);
   }
   ```
   > Note: `applicantRepository` must be injected into `LpcoService` — add it as a constructor parameter alongside `applicationRepository`:
   > ```java
   > private final ApplicationRepository applicationRepository;
   > private final ApplicantRepository applicantRepository;
   > private final RestTemplate restTemplate;
   >
   > @Autowired
   > public LpcoService(ApplicationRepository applicationRepository,
   >                    ApplicantRepository applicantRepository,
   >                    RestTemplate restTemplate) {
   >     this.applicationRepository = applicationRepository;
   >     this.applicantRepository = applicantRepository;
   >     this.restTemplate = restTemplate;
   > }
   > ```

4. **Create a new DTO `ApplicationResponse.java`** — avoid exposing the lazy-loaded `Applicant` entity directly to the caller. A separate response DTO decouples the API contract from the JPA model:
   ```java
   @Data
   @NoArgsConstructor
   @AllArgsConstructor
   public class ApplicationResponse {
       private Long id;
       private Long applicantId;
       private String applicantName;    // from applicant.getName()
       private String applicantEmail;   // from applicant.getEmail()
       private String productName;
       private ApplicationStatus status;
       private LocalDateTime createdAt;
       private LocalDateTime updatedAt;
   }
   ```

   Add a private helper method `toResponse()` inside `LpcoService` to map `Application` → `ApplicationResponse`. Centralising this mapping avoids repeating the field assignments in every service method:
   ```java
   private ApplicationResponse toResponse(Application app) {
       ApplicationResponse response = new ApplicationResponse();
       response.setId(app.getId());
       response.setApplicantId(app.getApplicant().getId());
       response.setApplicantName(app.getApplicant().getName());
       response.setApplicantEmail(app.getApplicant().getEmail());
       response.setProductName(app.getProductName());
       response.setStatus(app.getStatus());
       response.setCreatedAt(app.getCreatedAt());
       response.setUpdatedAt(app.getUpdatedAt());
       return response;
   }
   ```
   > **Why not return `Application` directly?**  
   > `Application` has a `@ManyToOne(fetch = FetchType.LAZY)` relationship. If Jackson tries to  
   > serialize the entity while the JPA session is closed, it will throw a  
   > `LazyInitializationException`. The response DTO is eagerly populated inside the service  
   > (while the session is still open), so serialization is always safe.

5. Update **every** method in `LpcoService` that returns `Application` to return `ApplicationResponse` instead, calling `toResponse()` before returning:
   ```java
   public ApplicationResponse getApplication(Long id) {
       return toResponse(applicationRepository.findById(id)
           .orElseThrow(() -> new EntityNotFoundException("Application", id)));
   }

   public ApplicationResponse updateToPaid(Long id) {
       Application application = applicationRepository.findById(id)
           .orElseThrow(() -> new EntityNotFoundException("Application", id));
       application.setStatus(ApplicationStatus.PAID);
       Application updated = applicationRepository.save(application);
       createReviewInOgaModule(id);
       return toResponse(updated);
   }

   public ApplicationResponse updateToApproved(Long id, ApplicationStatus status) {
       Application application = applicationRepository.findById(id)
           .orElseThrow(() -> new EntityNotFoundException("Application", id));
       application.setStatus(status);
       return toResponse(applicationRepository.save(application));
   }
   ```

   Update `LpcoController` return types accordingly:
   ```java
   // All methods now return ResponseEntity<ApplicationResponse>
   @PostMapping
   public ResponseEntity<ApplicationResponse> createApplication(@Valid @RequestBody ApplicationRequest request) {
       return ResponseEntity.status(HttpStatus.CREATED).body(lpcoService.createApplication(request));
   }

   @GetMapping("/{id}")
   public ResponseEntity<ApplicationResponse> getApplication(@PathVariable Long id) {
       return ResponseEntity.ok(lpcoService.getApplication(id));
   }
   ```

6. **Test the join** — open the H2 console and run:
   ```sql
   SELECT a.id, ap.name, ap.email, a.product_name, a.status
   FROM applications a
   JOIN applicants ap ON a.applicant_id = ap.id;
   ```

7. **Bonus:** Add a new repository method to get all applications for a given applicant email:
   ```java
   List<Application> findByApplicant_Email(String email);
   ```
   Expose it as `GET /api/applications?email=john@example.com`.

---

## Task 10 — Extend Review with `reviewerName` and `remarks`

**Module:** `oga-module`  
**Difficulty:** ⭐⭐  

When an OGA officer approves or rejects a review, record who did it and why.

### Steps

1. Add two new columns to `Review.java`:
   ```java
   @Column(name = "reviewer_name", length = 100)
   private String reviewerName;

   @Column(length = 500)
   private String remarks;
   ```

2. Open `dto/ApprovalRequest.java` — the current file only has a `status` field. Update it to include the two new fields:
   ```java
   @Data
   @NoArgsConstructor
   @AllArgsConstructor
   public class ApprovalRequest {

       @NotNull(message = "Status must not be null")
       private ReviewStatus status;  // use enum, not String (same principle as ApplicationStatus in Task 5)

       @NotBlank(message = "Reviewer name must not be blank")
       @Size(max = 100, message = "Reviewer name must not exceed 100 characters")
       private String reviewerName;

       @Size(max = 500, message = "Remarks must not exceed 500 characters")
       private String remarks;  // optional — no @NotBlank
   }
   ```
   > Also extract `ReviewStatus` into its own standalone file `entity/ReviewStatus.java`  
   > for the same reasons as `ApplicationStatus` in Task 5 — it is now used in both the entity  
   > and the DTO.
   >
   > Create `entity/ReviewStatus.java`:
   > ```java
   > package com.nbr.oga.entity;
   >
   > public enum ReviewStatus {
   >     PENDING,
   >     APPROVED,
   >     REJECTED
   > }
   > ```
   > Then remove the inner `ReviewStatus` enum from `Review.java` (same pattern as Task 5).

   > Also ensure `oga-module/build.gradle` includes the validation dependency (added in Task 1 Step 6):
   > ```groovy
   > implementation 'org.springframework.boot:spring-boot-starter-validation'
   > ```
   > Without it, `@NotBlank` and `@Size` on `ApprovalRequest` will silently have no effect.

3. Update `OgaService.approveReview()` to accept the full `ApprovalRequest` and set the new fields:
   ```java
   public Review approveReview(Long id, ApprovalRequest request) {
       Review review = reviewRepository.findById(id)
           .orElseThrow(() -> new EntityNotFoundException("Review", id));

       if (request.getStatus() == ReviewStatus.APPROVED) {
           review.setStatus(ReviewStatus.APPROVED);
       } else if (request.getStatus() == ReviewStatus.REJECTED) {
           review.setStatus(ReviewStatus.REJECTED);
       } else {
           // PENDING is not a valid target status for this endpoint
           throw new IllegalStateException(
               "Cannot set review status to " + request.getStatus()
               + ". Only APPROVED or REJECTED are accepted.");
       }

       review.setReviewerName(request.getReviewerName());
       review.setRemarks(request.getRemarks());

       Review updated = reviewRepository.save(review);
       notifyLpcoModule(review.getApplicationId(), request.getStatus().name());
       return updated;
   }
   ```

   Update `OgaController` to pass the full request object to the service (instead of only `request.getStatus()`):
   ```java
   @PutMapping("/{id}/approve")
   public ResponseEntity<Review> approveReview(
           @PathVariable Long id,
           @Valid @RequestBody ApprovalRequest request) {
       return ResponseEntity.ok(ogaService.approveReview(id, request));
   }
   ```

4. **Test it:**
   - `PUT /api/reviews/1/approve` with `{"status":"APPROVED","reviewerName":"Jane Officer","remarks":"All documents verified"}` → `200 OK`, both fields stored.
   - `GET /api/reviews` → confirm `reviewerName` and `remarks` appear in the response.
   - `PUT /api/reviews/1/approve` with `{"status":"APPROVED"}` (missing `reviewerName`) → `400 Bad Request`.
   - `PUT /api/reviews/1/approve` with `{"status":"PENDING","reviewerName":"Jane Officer"}` → `409 Conflict` (PENDING is rejected by the service guard).

---

## Task 11 — Custom Repository Queries

**Difficulty:** ⭐⭐  

Practice writing JPQL and derived query methods.

### Steps

#### 11-A: LPCO Module — `ApplicationRepository`

Add the following query methods to `ApplicationRepository`:
```java
// Count applications by status
long countByStatus(ApplicationStatus status);

// Find all applications created after a given date
List<Application> findByCreatedAtAfter(LocalDateTime dateTime);

// Find applications where product name contains a keyword (case-insensitive)
List<Application> findByProductNameContainingIgnoreCase(String keyword);
```

Add to `LpcoService`:
```java
public List<ApplicationResponse> searchByKeyword(String keyword) {
    return applicationRepository.findByProductNameContainingIgnoreCase(keyword)
        .stream()
        .map(this::toResponse)   // toResponse() is defined in Task 9
        .collect(Collectors.toList());
}
```
> **Note:** `toResponse()` is only available after Task 9 is complete. If you are implementing  
> Task 11 before Task 9, return `List<Application>` for now and update it when Task 9 is done —  
> the same `LazyInitializationException` risk described in Task 5 applies here too.

Add to `LpcoController`:
```java
@GetMapping("/search")
public ResponseEntity<List<ApplicationResponse>> searchApplications(
        @RequestParam @NotBlank String keyword) {
    return ResponseEntity.ok(lpcoService.searchByKeyword(keyword));
}
```

**Test it:**
```
GET http://localhost:8081/api/applications/search?keyword=lap     ← matches "Laptop"
GET http://localhost:8081/api/applications/search?keyword=LAPTOP  ← case-insensitive, same result
GET http://localhost:8081/api/applications/search?keyword=xyz     ← empty list []
GET http://localhost:8081/api/applications/search                 ← 400 Bad Request (keyword is blank)
```

---

#### 11-B: Payment Module — `PaymentRepository`

Add to `PaymentRepository`:
```java
// Sum of all COMPLETED payment amounts
@Query("SELECT SUM(p.amount) FROM Payment p WHERE p.status = com.nbr.payment.entity.Payment.PaymentStatus.COMPLETED")
Double sumCompletedPayments();

// Find payments above a certain amount
List<Payment> findByAmountGreaterThan(Double amount);
```
> **Note on the JPQL enum reference:** When using a `@Query` with an enum comparison, you must  
> use the fully qualified enum class name in JPQL (e.g. `com.nbr.payment.entity.Payment.PaymentStatus.COMPLETED`)  
> or use a string literal with `'COMPLETED'`. Both work; the fully qualified form is safer because  
> a rename refactor will break the string literal silently.

Create `dto/PaymentStatsResponse.java`:
```java
@Data
@AllArgsConstructor
public class PaymentStatsResponse {
    private Double totalCompleted;
}
```

Add to `PaymentService`:
```java
public PaymentStatsResponse getStats() {
    Double total = paymentRepository.sumCompletedPayments();
    return new PaymentStatsResponse(total != null ? total : 0.0);
}
```
> `sumCompletedPayments()` returns `null` when there are no completed payments (SQL `SUM` of an  
> empty set is `NULL`). The null-check prevents a `NullPointerException` in the DTO constructor.

Add to `PaymentController`:
```java
@GetMapping("/stats")
public ResponseEntity<PaymentStatsResponse> getStats() {
    return ResponseEntity.ok(paymentService.getStats());
}
```

**Test it:**
```
GET http://localhost:8082/api/payments/stats          ← {"totalCompleted": 0.0} if none completed
-- Complete one payment, then:
GET http://localhost:8082/api/payments/stats          ← {"totalCompleted": 100.0}
```

---

#### 11-C: OGA Module — `ReviewRepository`

Add to `ReviewRepository`:
```java
// Find reviews by status
List<Review> findByStatus(ReviewStatus status);

// Find review by application ID (used by Task 14 summary endpoint)
Optional<Review> findByApplicationId(Long applicationId);
```

Add to `OgaService`:
```java
public List<Review> getAllReviews(ReviewStatus status) {
    if (status != null) {
        return reviewRepository.findByStatus(status);
    }
    return reviewRepository.findAll();
}

public Optional<Review> getReviewByApplicationId(Long applicationId) {
    return reviewRepository.findByApplicationId(applicationId);
}
```

Update `OgaController.getAllReviews()` to accept an optional status filter **and** an optional `applicationId` filter:
```java
@GetMapping
public ResponseEntity<List<Review>> getAllReviews(
        @RequestParam(required = false) ReviewStatus status,
        @RequestParam(required = false) Long applicationId) {
    if (applicationId != null) {
        // Task 14 calls GET /api/reviews?applicationId={id}
        return ResponseEntity.ok(
            ogaService.getReviewByApplicationId(applicationId)
                .map(List::of)
                .orElse(List.of())
        );
    }
    return ResponseEntity.ok(ogaService.getAllReviews(status));
}
```
> **Why this matters for Task 14:** `LpcoService.fetchReviewInfo()` calls  
> `GET /api/reviews?applicationId={id}` to retrieve the review for a specific application.  
> Without the `applicationId` query param support here, the call would return **all** reviews  
> instead of just the one that belongs to the application — Task 14's summary response  
> would be incorrect.

**Test it:**
```
GET http://localhost:8083/api/reviews                       ← all reviews
GET http://localhost:8083/api/reviews?status=PENDING        ← only pending reviews
GET http://localhost:8083/api/reviews?status=APPROVED       ← only approved reviews
GET http://localhost:8083/api/reviews?applicationId=1       ← review for application 1 (used by Task 14)
GET http://localhost:8083/api/reviews?status=INVALID        ← 400 Bad Request
```

---

## Task 12 — Pagination & Sorting

**Module:** `lpco-module` (then apply to others)  
**Difficulty:** ⭐⭐  

The `GET /api/applications` endpoint currently returns all records.  
Add pagination so large datasets don't overwhelm the caller.

### Expected Request

```
GET /api/applications?page=0&size=5&sort=createdAt,desc
```

### Expected Response

```json
{
  "content": [ ... ],
  "page": 0,
  "size": 5,
  "totalElements": 42,
  "totalPages": 9,
  "last": false
}
```

### Steps

1. `JpaRepository` already provides a `findAll(Pageable)` overload, so no new method is needed for the  
   unfiltered case. For the status-filtered case, add one new method to `ApplicationRepository`:
   ```java
   Page<Application> findByStatus(ApplicationStatus status, Pageable pageable);
   ```
   > `findAll(Pageable)` is inherited — do **not** redeclare it in your interface or Spring will  
   > get confused about which method to bind.

2. Update `LpcoService.getAllApplications()` to accept a `Pageable` and return `Page<ApplicationResponse>`:
   ```java
   public Page<ApplicationResponse> getAllApplications(ApplicationStatus status, Pageable pageable) {
       Page<Application> page = (status != null)
           ? applicationRepository.findByStatus(status, pageable)
           : applicationRepository.findAll(pageable);

       // Map each Application entity to ApplicationResponse while preserving Page metadata
       return page.map(this::toResponse);
   }
   ```
   > `Page.map()` transforms the content of the page without losing `totalElements`, `totalPages`,  
   > or any other pagination metadata. Always use it instead of streaming the content manually.

3. Update the controller — the `GET /api/applications` endpoint now supports pagination and sorting  
   through Spring's built-in `Pageable` argument resolver:
   ```java
   @GetMapping
   public ResponseEntity<Page<ApplicationResponse>> getAllApplications(
           @RequestParam(required = false) ApplicationStatus status,
           @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC)
           Pageable pageable) {
       return ResponseEntity.ok(lpcoService.getAllApplications(status, pageable));
   }
   ```
   > `@PageableDefault` sets what Spring uses when the caller provides **no** pagination params.  
   > The caller can always override it by passing `?page=`, `?size=`, or `?sort=` query params.

   Also update the path variable endpoint to support pagination — paginated filtering by status is a  
   common real-world requirement:
   ```java
   @GetMapping("/status/{status}")
   public ResponseEntity<Page<ApplicationResponse>> getApplicationsByPath(
           @PathVariable ApplicationStatus status,
           @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC)
           Pageable pageable) {
       return ResponseEntity.ok(lpcoService.getAllApplications(status, pageable));
   }
   ```
   > Required imports:
   > ```java
   > import org.springframework.data.domain.Page;
   > import org.springframework.data.domain.Pageable;
   > import org.springframework.data.domain.Sort;
   > import org.springframework.data.web.PageableDefault;
   > ```

4. **Test it:**
   - Create 5+ applications.
   - `GET /api/applications?page=0&size=2` → first 2 records; `totalElements` shows the full count.
   - `GET /api/applications?page=1&size=2` → next 2 records.
   - `GET /api/applications?page=99&size=2` → `content: []`, `last: true` (page beyond data).
   - `GET /api/applications?sort=id,asc` → sorted by ID ascending.
   - `GET /api/applications?sort=createdAt,desc&size=3` → 3 most recently created.
   - `GET /api/applications/status/PENDING?page=0&size=5` → paginated PENDING applications via path variable endpoint.

---

## Task 13 — Cancel an Application

**Module:** `lpco-module`  
**Difficulty:** ⭐⭐  

Add a `CANCELLED` status and a `DELETE`-style cancel endpoint.  
An application can only be cancelled while it is still `PENDING` (not after it has been paid or reviewed).

### Steps

1. `CANCELLED` was already added to `ApplicationStatus.java` in Task 5 Step 1 so that all tasks  
   compile together from the start. Verify it is present — no change needed if Task 5 is complete:
   ```java
   public enum ApplicationStatus {
       PENDING, PAID, APPROVED, REJECTED, CANCELLED
   }
   ```

2. Add `cancelApplication()` to `LpcoService`. The method must return `ApplicationResponse`  
   (consistent with all other service methods after Task 9):
   ```java
   public ApplicationResponse cancelApplication(Long id) {
       Application application = applicationRepository.findById(id)
           .orElseThrow(() -> new EntityNotFoundException("Application", id));

       if (application.getStatus() != ApplicationStatus.PENDING) {
           throw new IllegalStateException(
               "Cannot cancel an application in status '"
               + application.getStatus()
               + "'. Only PENDING applications can be cancelled.");
       }

       application.setStatus(ApplicationStatus.CANCELLED);
       return toResponse(applicationRepository.save(application));
   }
   ```

3. Expose it in `LpcoController`. Return `200 OK` with the updated record so the caller  
   can confirm the new status without making a second GET call:
   ```java
   @DeleteMapping("/{id}")
   public ResponseEntity<ApplicationResponse> cancelApplication(@PathVariable Long id) {
       return ResponseEntity.ok(lpcoService.cancelApplication(id));
   }
   ```
   > **Why `DELETE` and not `PUT /cancel`?**  
   > REST convention: `DELETE /{id}` signals the resource is being removed from the active workflow.  
   > Returning `200 OK` with a body (instead of `204 No Content`) is intentional here — the updated  
   > `ApplicationResponse` with `status: CANCELLED` gives the caller immediate confirmation without  
   > a second round-trip.

4. **Test it:**
   ```
   POST /api/applications           → creates app id=1, status=PENDING
   DELETE /api/applications/1       → 200 OK, status=CANCELLED
   DELETE /api/applications/1       → 409 Conflict ("cannot cancel ... CANCELLED")
   DELETE /api/applications/999     → 404 Not Found
   ```
   - Create a second application, complete its payment → try to cancel it → `409 Conflict`  
     (`"Cannot cancel an application in status 'PAID'"`).
   - Verify via H2 console that the `status` column in `applications` shows `CANCELLED`:
     ```sql
     SELECT id, product_name, status FROM applications WHERE status = 'CANCELLED';
     ```

---

## Task 14 — Cross-Module Summary Endpoint

**Module:** `lpco-module`  
**Difficulty:** ⭐⭐⭐  

Add a summary endpoint that aggregates data by calling the Payment and OGA modules.

### Expected Response for `GET /api/applications/{id}/summary`

```json
{
  "applicationId": 1,
  "applicantName": "John Doe",
  "productName": "Laptop",
  "applicationStatus": "APPROVED",
  "payment": {
    "paymentId": 1,
    "amount": 100.0,
    "paymentStatus": "COMPLETED",
    "remarks": "Paid via SWIFT"
  },
  "review": {
    "reviewId": 1,
    "reviewStatus": "APPROVED",
    "reviewerName": "Jane Officer",
    "remarks": "All documents verified"
  }
}
```

### Steps

> **Pre-requisite:** Task 11-B must be complete so that `GET /api/payments?applicationId={id}`  
> exists in the Payment module, and Task 11-C must be complete so that  
> `GET /api/reviews?applicationId={id}` works in the OGA module.

> **⚠️ RestTemplate is not auto-configured by Spring Boot — you must declare it as a `@Bean`.**  
> Unlike `JpaRepository` or `@Service` classes, Spring Boot does not create a `RestTemplate`  
> instance for you. If `LpcoService` tries to `@Autowired`-inject one without a bean definition,  
> the application will fail to start with `No qualifying bean of type 'RestTemplate'`.  
>
> Add a `@Bean` factory method to `LpcoApplication.java` (or any `@Configuration` class in the  
> `lpco-module`):
> ```java
> import org.springframework.context.annotation.Bean;
> import org.springframework.context.annotation.Configuration;
> import org.springframework.web.client.RestTemplate;
>
> @Configuration
> public class AppConfig {
>
>     @Bean
>     public RestTemplate restTemplate() {
>         return new RestTemplate();
>     }
> }
> ```
> The existing `LpcoService` and `PaymentService` constructors already use `@Autowired RestTemplate` —  
> they just need this bean to exist on the classpath. Once the `@Bean` is declared, Spring injects  
> the same singleton instance into every service that requests it.

1. Create `dto/ApplicationSummaryResponse.java` with two static inner classes for the nested sections:
   ```java
   @Data
   @NoArgsConstructor
   @AllArgsConstructor
   public class ApplicationSummaryResponse {

       private Long applicationId;
       private String applicantName;
       private String productName;
       private ApplicationStatus applicationStatus;
       private PaymentInfo payment;   // null if payment module is unreachable
       private ReviewInfo review;     // null if OGA module is unreachable

       @Data
       @NoArgsConstructor
       @AllArgsConstructor
       public static class PaymentInfo {
           private Long paymentId;
           private Double amount;
           private String paymentStatus;
           private String remarks;
       }

       @Data
       @NoArgsConstructor
       @AllArgsConstructor
       public static class ReviewInfo {
           private Long reviewId;
           private String reviewStatus;
           private String reviewerName;
           private String remarks;
       }
   }
   ```

2. Add `getApplicationSummary(Long id)` to `LpcoService`:
   ```java
   public ApplicationSummaryResponse getApplicationSummary(Long id) {
       // 1. Load the application locally
       Application application = applicationRepository.findById(id)
           .orElseThrow(() -> new EntityNotFoundException("Application", id));

       ApplicationSummaryResponse summary = new ApplicationSummaryResponse();
       summary.setApplicationId(application.getId());
       summary.setApplicantName(application.getApplicant().getName());
       summary.setProductName(application.getProductName());
       summary.setApplicationStatus(application.getStatus());

       // 2. Fetch payment info from Payment module
       summary.setPayment(fetchPaymentInfo(id));

       // 3. Fetch review info from OGA module
       summary.setReview(fetchReviewInfo(id));

       return summary;
   }

   private ApplicationSummaryResponse.PaymentInfo fetchPaymentInfo(Long applicationId) {
       try {
           String url = paymentUrl + "/api/payments?applicationId=" + applicationId;
           // Payment module returns a List — use ParameterizedTypeReference to deserialise it
           ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
               url, HttpMethod.GET, null,
               new ParameterizedTypeReference<List<Map<String, Object>>>() {}
           );
           List<Map<String, Object>> payments = response.getBody();
           if (payments == null || payments.isEmpty()) return null;

           Map<String, Object> p = payments.get(0);
           return new ApplicationSummaryResponse.PaymentInfo(
               ((Number) p.get("id")).longValue(),
               ((Number) p.get("amount")).doubleValue(),
               (String) p.get("status"),
               (String) p.get("remarks")
           );
       } catch (RestClientException e) {
           System.err.println("Payment module unreachable: " + e.getMessage());
           return null;  // partial response — caller sees payment: null
       }
   }

   private ApplicationSummaryResponse.ReviewInfo fetchReviewInfo(Long applicationId) {
       try {
           String url = ogaUrl + "/api/reviews?applicationId=" + applicationId;
           ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
               url, HttpMethod.GET, null,
               new ParameterizedTypeReference<List<Map<String, Object>>>() {}
           );
           List<Map<String, Object>> reviews = response.getBody();
           if (reviews == null || reviews.isEmpty()) return null;

           Map<String, Object> r = reviews.get(0);
           return new ApplicationSummaryResponse.ReviewInfo(
               ((Number) r.get("id")).longValue(),
               (String) r.get("status"),
               (String) r.get("reviewerName"),
               (String) r.get("remarks")
           );
       } catch (RestClientException e) {
           System.err.println("OGA module unreachable: " + e.getMessage());
           return null;
       }
   }
   ```
   > **Why `Map<String, Object>` instead of a typed DTO?**  
   > LPCO does not have Payment or OGA's entity classes on its classpath, so it cannot  
   > deserialise directly into `Payment` or `Review`. Using `Map<String, Object>` is a  
   > pragmatic choice for a small integration. In a larger system you would define shared  
   > response DTOs in a common library module and use them here instead.
   >
   > **Why `ParameterizedTypeReference`?**  
   > `restTemplate.getForObject(url, List.class)` loses generic type information at runtime  
   > (Java type erasure). `ParameterizedTypeReference<List<Map<String, Object>>>` preserves it,  
   > so Jackson can correctly deserialise the JSON array into a typed list.

3. Add to `LpcoController`:
   ```java
   @GetMapping("/{id}/summary")
   public ResponseEntity<ApplicationSummaryResponse> getApplicationSummary(@PathVariable Long id) {
       return ResponseEntity.ok(lpcoService.getApplicationSummary(id));
   }
   ```

4. **Test it** — run the full flow first so all three records exist:
   ```
   POST /api/applicants                               → creates applicant id=1
   POST /api/applications                             → creates app id=1 (triggers payment)
   PUT  /api/payments/1/complete                      → completes payment, triggers review
   PUT  /api/reviews/1/approve  {"status":"APPROVED","reviewerName":"Jane",...}

   GET  /api/applications/1/summary
   ```
   Expected response:
   ```json
   {
     "applicationId": 1,
     "applicantName": "John Doe",
     "productName": "Laptop",
     "applicationStatus": "APPROVED",
     "payment": { "paymentId": 1, "amount": 100.0, "paymentStatus": "COMPLETED", "remarks": null },
     "review":  { "reviewId": 1, "reviewStatus": "APPROVED", "reviewerName": "Jane", "remarks": null }
   }
   ```

5. **Test partial failure** — stop just the OGA module (or simulate by temporarily changing `oga.url`  
   to a wrong port in `lpco.properties` and restarting):
   ```
   GET /api/applications/1/summary
   ```
   Expected: `200 OK` with `"review": null` and a warning printed to the console.  
   The caller receives useful data rather than a `500` error just because one downstream module  
   is temporarily unavailable.

---

## Reference: Useful Spring Boot Annotations

| Annotation                        | Used For                                               |
|-----------------------------------|--------------------------------------------------------|
| `@NotBlank`                       | Field must not be null or whitespace                   |
| `@NotNull`                        | Field must not be null                                 |
| `@Size(min, max)`                 | String length or collection size constraint            |
| `@Email`                          | Must be a valid email format                           |
| `@Positive`                       | Number must be > 0                                     |
| `@Valid`                          | Triggers validation on a method parameter              |
| `@RestControllerAdvice`           | Global exception handler for REST controllers          |
| `@ExceptionHandler(X.class)`      | Method handles exceptions of type X                    |
| `@ManyToOne`                      | Many-to-one JPA relationship                           |
| `@JoinColumn(name="...")`         | Specifies the FK column name                           |
| `@Query("JPQL...")`               | Custom JPQL query on a repository method               |
| `@PageableDefault(size, sort)`    | Default pagination settings on controller parameters  |
| `@PrePersist` / `@PreUpdate`      | JPA lifecycle hooks for timestamps                     |
| `@Column(unique=true)`            | Database-level uniqueness constraint                   |

## Reference: HTTP Status Codes to Use

| Situation                             | Status Code      |
|---------------------------------------|------------------|
| Successful creation                   | `201 Created`    |
| Successful read / update              | `200 OK`         |
| Validation failure                    | `400 Bad Request`|
| Resource not found                    | `404 Not Found`  |
| Duplicate / conflict                  | `409 Conflict`   |
| Business rule violation               | `422 Unprocessable Entity` |
| Server error                          | `500 Internal Server Error` |

---

## Submission Checklist

Before marking any task complete, verify all of the following:

- [ ] The application compiles with `./gradlew build` from the root.
- [ ] The three modules start without errors.
- [ ] You have tested every new endpoint using Postman (or updated `Postman_Collection.json`).
- [ ] Error responses follow the `ErrorResponse` JSON structure from Task 2.
- [ ] No raw `500` errors are returned for expected failure cases (not found, duplicate, etc.).
- [ ] H2 console queries confirm that new columns and tables were created correctly.
