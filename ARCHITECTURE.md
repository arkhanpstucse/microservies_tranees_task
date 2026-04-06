# System Architecture & Flow

## Architecture Overview

```
┌─────────────────────────────────────────────────────────────────────┐
│                    Single JVM — Root Launcher                       │
│              MicroserviceApplication (Gradle bootRun)               │
│                                                                     │
│  ┌──────────────────┐  ┌──────────────────┐  ┌──────────────────┐  │
│  │   LPCO Module    │  │ Payment Module   │  │   OGA Module     │  │
│  │   Port: 8081     │  │   Port: 8082     │  │   Port: 8083     │  │
│  │                  │  │                  │  │                  │  │
│  │  applications    │  │    payments      │  │    reviews       │  │
│  │  ─────────────   │  │  ─────────────   │  │  ─────────────   │  │
│  │  id              │  │  id              │  │  id              │  │
│  │  applicant_name  │  │  application_id  │  │  application_id  │  │
│  │  product_name    │  │  amount          │  │  status          │  │
│  │  status          │  │  status          │  │                  │  │
│  │                  │  │                  │  │                  │  │
│  │  H2: lpco_db     │  │  H2: payment_db  │  │  H2: oga_db      │  │
│  └──────────────────┘  └──────────────────┘  └──────────────────┘  │
└─────────────────────────────────────────────────────────────────────┘
```

Each module is an independent Spring `ApplicationContext` with its own datasource,
JMX domain, and configuration file. They communicate only via HTTP (RestTemplate).

---

## Complete Flow Diagram

```
USER                  LPCO (8081)           PAYMENT (8082)        OGA (8083)
 │                        │                       │                    │
 │ POST /applications      │                       │                    │
 ├───────────────────────>│                       │                    │
 │                        │ Save Application       │                    │
 │                        │ status: PENDING        │                    │
 │                        │                       │                    │
 │                        │ POST /api/payments     │                    │
 │                        ├──────────────────────>│                    │
 │                        │                       │ Save Payment       │
 │                        │                       │ status: PENDING    │
 │                        │                       │ amount: 100.0      │
 │<───────────────────────┤                       │                    │
 │ Response: Application  │                       │                    │
 │  {status: PENDING}     │                       │                    │
 │                        │                       │                    │
 │ PUT /payments/1/complete│                       │                    │
 ├────────────────────────────────────────────── >│                    │
 │                        │                       │ Update Payment     │
 │                        │                       │ status: COMPLETED  │
 │                        │                       │                    │
 │                        │ PUT /applications/1/paid                   │
 │                        │<─────────────────────┤                    │
 │                        │ Update Application    │                    │
 │                        │ status: PAID          │                    │
 │                        │                       │                    │
 │                        │ POST /api/reviews     │                    │
 │                        ├─────────────────────────────────────────> │
 │                        │                       │       Save Review  │
 │                        │                       │    status: PENDING │
 │<───────────────────────────────────────────────┤                   │
 │ Response: Payment      │                       │                    │
 │  {status: COMPLETED}   │                       │                    │
 │                        │                       │                    │
 │ PUT /reviews/1/approve  │                       │                    │
 ├──────────────────────────────────────────────────────────────────> │
 │                        │                       │  Update Review     │
 │                        │                       │  status: APPROVED  │
 │                        │                       │                    │
 │                        │ PUT /applications/1/approved               │
 │                        │<──────────────────────────────────────────┤
 │                        │ Update Application    │                    │
 │                        │ status: APPROVED      │                    │
 │<───────────────────────┤                       │                    │
 │ Response: Review       │                       │                    │
 │  {status: APPROVED}    │                       │                    │
```

---

## Database State Changes

### After Step 1 — Application created

```
lpco_db:    APPLICATIONS  { id:1, applicant_name:"John Doe", product_name:"Laptop", status:"PENDING" }
payment_db: PAYMENTS      (empty — payment created in same request, see next)
oga_db:     REVIEWS       (empty)
```

### After Step 2 — Payment auto-created by LPCO

```
lpco_db:    APPLICATIONS  { id:1, status:"PENDING" }
payment_db: PAYMENTS      { id:1, application_id:1, amount:100.0, status:"PENDING" }
oga_db:     REVIEWS       (empty)
```

### After Step 3 — Payment completed, LPCO notified

```
lpco_db:    APPLICATIONS  { id:1, status:"PAID" }
payment_db: PAYMENTS      { id:1, status:"COMPLETED" }
oga_db:     REVIEWS       { id:1, application_id:1, status:"PENDING" }
```

### Final state — Review approved, LPCO notified

```
lpco_db:    APPLICATIONS  { id:1, status:"APPROVED" }
payment_db: PAYMENTS      { id:1, status:"COMPLETED" }
oga_db:     REVIEWS       { id:1, application_id:1, status:"APPROVED" }
```

---

## Module Responsibilities

### LPCO Module — Application Management (port 8081)

| Responsibility | Detail |
|----------------|--------|
| Own the application lifecycle | Creates, stores, and updates `Application` records |
| Orchestrate downstream modules | Calls Payment on creation; calls OGA when PAID |
| Accept callbacks | Receives PAID signal from Payment; receives APPROVED/REJECTED from OGA |

**Endpoints:**

| Method | URL | Caller | Description |
|--------|-----|--------|-------------|
| POST | `/api/applications` | User | Create application → auto-triggers payment |
| GET | `/api/applications/{id}` | User | Get application by ID |
| PUT | `/api/applications/{id}/paid` | Payment module | Set status PAID → auto-triggers review |
| PUT | `/api/applications/{id}/approved` | OGA module | Set status APPROVED or REJECTED |

**Status flow:** `PENDING` → `PAID` → `APPROVED` / `REJECTED`

---

### Payment Module — Payment Processing (port 8082)

| Responsibility | Detail |
|----------------|--------|
| Record payments | Stores payment records linked to application IDs |
| Process completion | Updates status to COMPLETED and notifies LPCO |

**Endpoints:**

| Method | URL | Caller | Description |
|--------|-----|--------|-------------|
| POST | `/api/payments` | LPCO module | Create payment record |
| PUT | `/api/payments/{id}/complete` | User | Complete payment → notifies LPCO |

**Status flow:** `PENDING` → `COMPLETED`

---

### OGA Module — Review & Approval (port 8083)

| Responsibility | Detail |
|----------------|--------|
| Record reviews | Stores review records linked to application IDs |
| Handle decisions | APPROVED or REJECTED by OGA officer, notifies LPCO |

**Endpoints:**

| Method | URL | Caller | Description |
|--------|-----|--------|-------------|
| POST | `/api/reviews` | LPCO module | Create review record |
| GET | `/api/reviews` | User | Get all reviews |
| PUT | `/api/reviews/{id}/approve` | User | Approve or reject → notifies LPCO |

**Status flow:** `PENDING` → `APPROVED` / `REJECTED`

---

## Inter-Module Communication

All calls use `RestTemplate`. Target URLs are injected with `@Value` from each module's
properties file. Calls are fire-and-forget wrapped in try/catch — a failure is logged
but does not roll back the caller's operation.

### LPCO → Payment (on application creation)

```
Method: POST
URL:    http://localhost:8082/api/payments
Body:   { "applicationId": 1, "amount": 100.0 }
```

### Payment → LPCO (on payment completion)

```
Method: PUT
URL:    http://localhost:8081/api/applications/{id}/paid
Body:   (none)
```

### LPCO → OGA (when application status changes to PAID)

```
Method: POST
URL:    http://localhost:8083/api/reviews
Body:   { "applicationId": 1 }
```

### OGA → LPCO (on review approve/reject)

```
Method: PUT
URL:    http://localhost:8081/api/applications/{id}/approved
Body:   { "status": "APPROVED" }   or   { "status": "REJECTED" }
```

---

## Startup Architecture

```
./gradlew bootRun  (from project root)
        │
        └── MicroserviceApplication.main()
                │
                ├── Thread "lpco-starter"
                │       SpringApplicationBuilder(LpcoApplication)
                │       .properties("spring.config.name=lpco")   ← loads lpco.properties
                │       .run()
                │       [sleep 1500ms]
                │
                ├── Thread "payment-starter"
                │       SpringApplicationBuilder(PaymentApplication)
                │       .properties("spring.config.name=payment") ← loads payment.properties
                │       .run()
                │       [sleep 1500ms]
                │
                └── Thread "oga-starter"
                        SpringApplicationBuilder(OgaApplication)
                        .properties("spring.config.name=oga")    ← loads oga.properties
                        .run()
```

The 1500 ms delays prevent a `ConcurrentModificationException` in Logback's
`LoggerContext`, which is a JVM-wide singleton shared across all three contexts.

---

## Configuration Management

Each module loads its own named `.properties` file — not `application.properties` —
to prevent classpath conflicts when all three contexts share the same classpath.

### `lpco-module/src/main/resources/lpco.properties`

```properties
server.port=8081
spring.datasource.hikari.pool-name=lpco-pool
spring.datasource.url=jdbc:h2:mem:lpco_db
spring.datasource.driverClassName=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=
spring.h2.console.enabled=true
spring.jpa.database-platform=org.hibernate.dialect.H2Dialect
spring.jpa.hibernate.ddl-auto=update

payment.url=http://localhost:8082
oga.url=http://localhost:8083

spring.application.name=lpco-module
spring.jmx.default-domain=lpco
spring.application.admin.jmx-name=org.springframework.boot:type=Admin,name=LpcoApplication
```

### `payment-module/src/main/resources/payment.properties`

```properties
server.port=8082
spring.datasource.hikari.pool-name=payment-pool
spring.datasource.url=jdbc:h2:mem:payment_db
...
lpco.url=http://localhost:8081
spring.jmx.default-domain=payment
```

### `oga-module/src/main/resources/oga.properties`

```properties
server.port=8083
spring.datasource.hikari.pool-name=oga-pool
spring.datasource.url=jdbc:h2:mem:oga_db
...
lpco.url=http://localhost:8081
spring.jmx.default-domain=oga
```

> Each module also has a unique `spring.jmx.default-domain` to prevent
> `InstanceAlreadyExistsException` in the shared JVM MBeanServer.

---

## Technology Stack

| Technology | Version | Role |
|------------|---------|------|
| Java | 21 | Language |
| Spring Boot | 3.2.1 | Framework |
| Spring Web | (Boot-managed) | REST API layer |
| Spring Data JPA | (Boot-managed) | Repository abstraction + Hibernate ORM |
| H2 Database | (Boot-managed) | In-memory database (one per module) |
| Lombok | (Boot-managed) | `@Data`, `@NoArgsConstructor`, `@AllArgsConstructor` |
| Gradle | 8.x (wrapper) | Multi-module build system |
| RestTemplate | (Spring Web) | Synchronous HTTP client for inter-module calls |

---

## Design Patterns

### 1 — Layered Architecture

```
Controller  (@RestController)   ← handles HTTP request/response
    ↓
Service     (@Service)          ← business logic, inter-module calls
    ↓
Repository  (@Repository)       ← JPA data access
    ↓
Database    (H2 in-memory)
```

### 2 — Constructor-based Dependency Injection

```java
@Service
public class LpcoService {

    private final ApplicationRepository applicationRepository;
    private final RestTemplate restTemplate;
    private final String paymentUrl;
    private final String ogaUrl;

    @Autowired
    public LpcoService(ApplicationRepository applicationRepository,
                       RestTemplate restTemplate,
                       @Value("${payment.url}") String paymentUrl,
                       @Value("${oga.url}") String ogaUrl) {
        this.applicationRepository = applicationRepository;
        this.restTemplate = restTemplate;
        this.paymentUrl = paymentUrl;
        this.ogaUrl = ogaUrl;
    }
}
```

### 3 — Repository Pattern

```java
public interface ApplicationRepository extends JpaRepository<Application, Long> {
    // derived query methods added by trainees in TRAINING_TASKS.md
}
```

### 4 — DTO Pattern

```java
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApplicationRequest {
    private String applicantName;
    private String productName;
}
```

### 5 — Externalized Configuration

All inter-module URLs and server ports live in `.properties` files and are injected
at runtime via `@Value`. No hardcoded hostnames or port numbers appear in Java code.

---

## Gradle Multi-Module Build

```
microservice/          ← root project
├── build.gradle       ← implementation project(':lpco-module'), etc.
├── settings.gradle    ← include 'lpco-module', 'payment-module', 'oga-module'
│
├── lpco-module/
│   └── build.gradle   ← jar { enabled = true }; bootRun { args '--spring.config.name=lpco' }
├── payment-module/
│   └── build.gradle   ← jar { enabled = true }; bootRun { args '--spring.config.name=payment' }
└── oga-module/
    └── build.gradle   ← jar { enabled = true }; bootRun { args '--spring.config.name=oga' }
```

Each submodule produces a plain JAR (`jar { enabled = true }`) alongside its Spring Boot fat JAR
so the root project can declare `implementation project(':lpco-module')` as a compile-time dependency.
