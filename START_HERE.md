# START HERE

## Welcome to the Three-Module Trade System!

This is a Spring Boot multi-module project that runs three independent services — LPCO, Payment,
and OGA — from a single launcher application using Gradle.

---

## Quick Start (2 Steps)

### Step 1 — Run the root launcher

All three modules start together from the project root.

**Option A — IntelliJ / IDE (recommended)**

Open `src/main/java/com/nbr/microservice/MicroserviceApplication.java` and click the green Run button.

**Option B — Gradle command line**

```powershell
# From the project root (e:\microservice)
./gradlew bootRun
```

Wait for all three ready messages to appear in the console:

```
=========================================================
 Starting all microservice modules...
   LPCO Module    -> http://localhost:8081
   Payment Module -> http://localhost:8082
   OGA Module     -> http://localhost:8083
=========================================================
```

Then watch for Spring Boot's own startup lines:
```
Started LpcoApplication    (LPCO    ready on port 8081)
Started PaymentApplication (Payment ready on port 8082)
Started OgaApplication     (OGA     ready on port 8083)
```

> The launcher starts LPCO first, waits 1.5 s, then Payment, waits 1.5 s, then OGA.
> All three run in the same JVM on separate threads — no separate terminals needed.

**Option C — Run each module independently (3 terminals)**

If you need to run a single module in isolation, each subproject has a configured `bootRun` task:

```powershell
# Terminal 1
./gradlew :lpco-module:bootRun

# Terminal 2
./gradlew :payment-module:bootRun

# Terminal 3
./gradlew :oga-module:bootRun
```

---

### Step 2 — Test the complete flow

```powershell
# 1. Create an application
Invoke-RestMethod -Uri "http://localhost:8081/api/applications" `
  -Method POST -ContentType "application/json" `
  -Body '{"applicantName":"John Doe","productName":"Laptop"}'

# 2. Complete the payment (auto-created with id=1)
Invoke-RestMethod -Uri "http://localhost:8082/api/payments/1/complete" -Method PUT

# 3. Approve the review (auto-created with id=1)
Invoke-RestMethod -Uri "http://localhost:8083/api/reviews/1/approve" `
  -Method PUT -ContentType "application/json" `
  -Body '{"status":"APPROVED"}'

# 4. Verify final status
Invoke-RestMethod -Uri "http://localhost:8081/api/applications/1"
```

**Expected final response:**
```json
{ "id": 1, "applicantName": "John Doe", "productName": "Laptop", "status": "APPROVED" }
```

---

## Project Structure

```
microservice/                        <- root launcher project
├── src/main/java/com/nbr/microservice/
│   └── MicroserviceApplication.java <- starts all three modules
├── build.gradle                     <- root Gradle build
├── settings.gradle                  <- declares lpco-module, payment-module, oga-module
│
├── lpco-module/                     <- LPCO Service (port 8081)
│   ├── src/main/java/com/nbr/lpco/
│   ├── src/main/resources/lpco.properties
│   └── build.gradle
│
├── payment-module/                  <- Payment Service (port 8082)
│   ├── src/main/java/com/nbr/payment/
│   ├── src/main/resources/payment.properties
│   └── build.gradle
│
├── oga-module/                      <- OGA Service (port 8083)
│   ├── src/main/java/com/nbr/oga/
│   ├── src/main/resources/oga.properties
│   └── build.gradle
│
├── Postman_Collection.json          <- ready-to-import API test collection
├── TRAINING_TASKS.md                <- trainee exercises (Tasks 1–14)
├── QUICK_START.md                   <- this file's companion
├── TESTING_GUIDE.md                 <- step-by-step test instructions
└── IMPLEMENTATION_SUMMARY.md        <- requirements checklist
```

---

## API Endpoints

**LPCO (8081):**
- `POST /api/applications` — Create application (auto-creates payment)
- `GET  /api/applications/{id}` — Get application by ID
- `PUT  /api/applications/{id}/paid` — Mark as PAID (called by Payment module)
- `PUT  /api/applications/{id}/approved` — Mark APPROVED/REJECTED (called by OGA module)

**Payment (8082):**
- `POST /api/payments` — Create payment (called by LPCO module)
- `PUT  /api/payments/{id}/complete` — Complete payment (notifies LPCO)

**OGA (8083):**
- `POST /api/reviews` — Create review (called by LPCO module)
- `GET  /api/reviews` — Get all reviews
- `PUT  /api/reviews/{id}/approve` — Approve or reject a review (notifies LPCO)

---

## H2 Database Consoles

| Module  | Console URL                          | JDBC URL                   |
|---------|--------------------------------------|----------------------------|
| LPCO    | http://localhost:8081/h2-console     | `jdbc:h2:mem:lpco_db`      |
| Payment | http://localhost:8082/h2-console     | `jdbc:h2:mem:payment_db`   |
| OGA     | http://localhost:8083/h2-console     | `jdbc:h2:mem:oga_db`       |

**Credentials:** Username `sa` — Password *(leave blank)*

> **Data is wiped on every restart.** H2 in-memory databases are recreated empty each time
> the application starts. Re-run your test flow after any restart.

---

## System Flow

```
POST /api/applications  (LPCO)
        └─► auto-calls POST /api/payments  (Payment)

PUT /api/payments/{id}/complete  (Payment)
        └─► auto-calls PUT /api/applications/{id}/paid  (LPCO)
                └─► auto-calls POST /api/reviews  (OGA)

PUT /api/reviews/{id}/approve  (OGA)
        └─► auto-calls PUT /api/applications/{id}/approved  (LPCO)

Final application status: PENDING → PAID → APPROVED (or REJECTED)
```

---

## Technology Stack

```
Java 21
Spring Boot 3.2.1
Spring Web (REST APIs)
Spring Data JPA
H2 In-Memory Database
Lombok
Gradle (multi-module build)
RestTemplate (inter-module HTTP calls)
```

---

## Prerequisites

```powershell
java -version   # must be 21 or higher
```

```powershell
./gradlew --version   # must be 7.x or higher (wrapper included — no separate install needed)
```

---

## Need Help?

| Problem | Fix |
|---------|-----|
| Port already in use | `netstat -ano \| findstr :8081` then `taskkill /PID <pid> /F` |
| Module won't start | Check Java version (`java -version` must show 21+) |
| Payment/review not created | Ensure all three modules are running before testing |
| H2 console shows no data | Data resets on restart — re-run the test flow |
| `NoSuchMethodError` on startup | Gradle dependency issue — run `./gradlew clean bootRun` |

---

## Documentation

| File | Purpose |
|------|---------|
| `QUICK_START.md` | Fast setup with cURL and PowerShell examples |
| `TESTING_GUIDE.md` | Step-by-step test walkthrough with expected responses |
| `IMPLEMENTATION_SUMMARY.md` | Full requirements checklist and schema reference |
| `TRAINING_TASKS.md` | 14 hands-on exercises (validation, joins, pagination, etc.) |
| `Postman_Collection.json` | Import into Postman to test all endpoints interactively |

---

**Ready? Run `./gradlew bootRun` from the project root and let's go.**
