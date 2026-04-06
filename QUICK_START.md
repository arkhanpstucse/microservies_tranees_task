# Quick Start Guide

## Prerequisites

```powershell
java -version     # must be 21 or higher
./gradlew --version   # Gradle wrapper is included — no separate install needed
```

---

## Start All Modules

### Option 1 — Single command from the root (recommended)

The root `MicroserviceApplication` launches all three Spring Boot contexts in one JVM.

**IntelliJ / IDE:**
Open `src/main/java/com/nbr/microservice/MicroserviceApplication.java` and click Run.

**Command line (PowerShell):**
```powershell
# From the project root (e:\microservice)
./gradlew bootRun
```

**Command line (Linux / Mac):**
```bash
./gradlew bootRun
```

Wait for all three started messages:
```
Started LpcoApplication    on port 8081
Started PaymentApplication on port 8082
Started OgaApplication     on port 8083
```

---

### Option 2 — Three separate terminals (for isolated module development)

Each subproject has its own `bootRun` task pre-configured with the correct config file name.

**Terminal 1:**
```powershell
./gradlew :payment-module:bootRun
```

**Terminal 2:**
```powershell
./gradlew :oga-module:bootRun
```

**Terminal 3:**
```powershell
./gradlew :lpco-module:bootRun
```

> Start Payment and OGA **before** LPCO so that when LPCO starts and attempts
> inter-module calls they are already reachable.

---

## Quick Test

### 1. Create Application

**PowerShell:**
```powershell
Invoke-RestMethod -Uri "http://localhost:8081/api/applications" `
  -Method POST -ContentType "application/json" `
  -Body '{"applicantName":"John Doe","productName":"Laptop"}'
```

**cURL:**
```bash
curl -X POST http://localhost:8081/api/applications \
  -H "Content-Type: application/json" \
  -d '{"applicantName":"John Doe","productName":"Laptop"}'
```

**Expected response:**
```json
{ "id": 1, "applicantName": "John Doe", "productName": "Laptop", "status": "PENDING" }
```

---

### 2. Complete Payment

```powershell
Invoke-RestMethod -Uri "http://localhost:8082/api/payments/1/complete" -Method PUT
```

```bash
curl -X PUT http://localhost:8082/api/payments/1/complete
```

**Expected response:**
```json
{ "id": 1, "applicationId": 1, "amount": 100.0, "status": "COMPLETED" }
```

---

### 3. Check Application Status (should be PAID)

```powershell
Invoke-RestMethod -Uri "http://localhost:8081/api/applications/1"
```

```bash
curl http://localhost:8081/api/applications/1
```

**Expected response:**
```json
{ "id": 1, "applicantName": "John Doe", "productName": "Laptop", "status": "PAID" }
```

---

### 4. Approve Review

```powershell
Invoke-RestMethod -Uri "http://localhost:8083/api/reviews/1/approve" `
  -Method PUT -ContentType "application/json" `
  -Body '{"status":"APPROVED"}'
```

```bash
curl -X PUT http://localhost:8083/api/reviews/1/approve \
  -H "Content-Type: application/json" \
  -d '{"status":"APPROVED"}'
```

**Expected response:**
```json
{ "id": 1, "applicationId": 1, "status": "APPROVED" }
```

---

### 5. Verify Final Status (should be APPROVED)

```powershell
Invoke-RestMethod -Uri "http://localhost:8081/api/applications/1"
```

```bash
curl http://localhost:8081/api/applications/1
```

**Expected response:**
```json
{ "id": 1, "applicantName": "John Doe", "productName": "Laptop", "status": "APPROVED" }
```

---

## Verify via H2 Consoles

Open these URLs in your browser while the app is running:

| Module  | Console URL                        | JDBC URL                  |
|---------|------------------------------------|---------------------------|
| LPCO    | http://localhost:8081/h2-console   | `jdbc:h2:mem:lpco_db`     |
| Payment | http://localhost:8082/h2-console   | `jdbc:h2:mem:payment_db`  |
| OGA     | http://localhost:8083/h2-console   | `jdbc:h2:mem:oga_db`      |

**Username:** `sa` — **Password:** *(leave blank)*

Run these queries to confirm data:
```sql
-- LPCO
SELECT * FROM APPLICATIONS;

-- Payment
SELECT * FROM PAYMENTS;

-- OGA
SELECT * FROM REVIEWS;
```

> **H2 in-memory data is wiped on every restart.** Re-run the test steps after each restart.

---

## Stop the Application

In the terminal running `./gradlew bootRun`, press `Ctrl+C`.

If running via separate terminals, press `Ctrl+C` in each terminal, or:

```powershell
# Windows — kills all Java processes
taskkill /F /IM java.exe

# Linux / Mac
pkill -f java
```

---

## Next Steps

- Import `Postman_Collection.json` into Postman for interactive testing
- Read `TESTING_GUIDE.md` for a detailed step-by-step walkthrough
- Read `TRAINING_TASKS.md` for hands-on exercises

---

**Done! All three modules running in one JVM. Happy coding.**
