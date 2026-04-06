# Testing Guide

## Step-by-Step Testing Instructions

This guide walks through every scenario in the current baseline system.

---

## Part 1 — Start the Application

### Prerequisites

```powershell
java -version    # must show 21 or higher
```

### Start all three modules (single command)

```powershell
# From the project root (e:\microservice)
./gradlew bootRun
```

Or in IntelliJ: open `MicroserviceApplication.java` and click Run.

**Expected console output (modules start ~3 seconds apart):**

```
=========================================================
 Starting all microservice modules...
   LPCO Module    -> http://localhost:8081
   Payment Module -> http://localhost:8082
   OGA Module     -> http://localhost:8083
=========================================================
...
Started LpcoApplication    (LPCO    ready on port 8081)  ✅
Started PaymentApplication (Payment ready on port 8082)  ✅
Started OgaApplication     (OGA     ready on port 8083)  ✅
```

> All three modules run in one JVM. No separate terminals are needed.

---

## Part 2 — Approval Flow (Happy Path)

### Test 1 — Create Application

**Method:** `POST`  
**URL:** `http://localhost:8081/api/applications`  
**Headers:** `Content-Type: application/json`  
**Body:**
```json
{
  "applicantName": "John Doe",
  "productName": "Laptop"
}
```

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

**Expected response (`200 OK`):**
```json
{
  "id": 1,
  "applicantName": "John Doe",
  "productName": "Laptop",
  "status": "PENDING"
}
```

**What happens behind the scenes:**
- Application saved in `lpco_db.applications` with status `PENDING`
- LPCO immediately calls `POST http://localhost:8082/api/payments` with `{ applicationId: 1, amount: 100.0 }`
- Payment saved in `payment_db.payments` with status `PENDING`

**Console log to expect in the LPCO output:**
```
Payment created for application: 1
```

---

### Test 2 — Verify Payment Was Auto-Created (H2 Console)

**URL:** `http://localhost:8082/h2-console`  
**JDBC URL:** `jdbc:h2:mem:payment_db`  
**Username:** `sa` — **Password:** *(blank)*

```sql
SELECT * FROM PAYMENTS;
```

**Expected result:**
```
ID | APPLICATION_ID | AMOUNT | STATUS
1  | 1              | 100.0  | PENDING
```

---

### Test 3 — Complete Payment

**Method:** `PUT`  
**URL:** `http://localhost:8082/api/payments/1/complete`

```powershell
Invoke-RestMethod -Uri "http://localhost:8082/api/payments/1/complete" -Method PUT
```

```bash
curl -X PUT http://localhost:8082/api/payments/1/complete
```

**Expected response (`200 OK`):**
```json
{
  "id": 1,
  "applicationId": 1,
  "amount": 100.0,
  "status": "COMPLETED"
}
```

**What happens behind the scenes:**
- Payment status updated to `COMPLETED` in `payment_db`
- Payment module calls `PUT http://localhost:8081/api/applications/1/paid`
- LPCO updates application status to `PAID`
- LPCO calls `POST http://localhost:8083/api/reviews` with `{ applicationId: 1 }`
- Review saved in `oga_db.reviews` with status `PENDING`

**Console logs to expect:**
```
(Payment) Notified LPCO module for application: 1
(LPCO)    Review created for application: 1
```

---

### Test 4 — Verify Application Is PAID

**Method:** `GET`  
**URL:** `http://localhost:8081/api/applications/1`

```powershell
Invoke-RestMethod -Uri "http://localhost:8081/api/applications/1"
```

```bash
curl http://localhost:8081/api/applications/1
```

**Expected response:**
```json
{
  "id": 1,
  "applicantName": "John Doe",
  "productName": "Laptop",
  "status": "PAID"
}
```

---

### Test 5 — Verify Review Was Auto-Created

**Method:** `GET`  
**URL:** `http://localhost:8083/api/reviews`

```powershell
Invoke-RestMethod -Uri "http://localhost:8083/api/reviews"
```

```bash
curl http://localhost:8083/api/reviews
```

**Expected response:**
```json
[
  {
    "id": 1,
    "applicationId": 1,
    "status": "PENDING"
  }
]
```

**Alternative — H2 console check:**  
URL: `http://localhost:8083/h2-console` | JDBC URL: `jdbc:h2:mem:oga_db`
```sql
SELECT * FROM REVIEWS;
```

---

### Test 6 — Approve Review

**Method:** `PUT`  
**URL:** `http://localhost:8083/api/reviews/1/approve`  
**Headers:** `Content-Type: application/json`  
**Body:**
```json
{
  "status": "APPROVED"
}
```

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

**Expected response (`200 OK`):**
```json
{
  "id": 1,
  "applicationId": 1,
  "status": "APPROVED"
}
```

**What happens behind the scenes:**
- Review status updated to `APPROVED` in `oga_db`
- OGA calls `PUT http://localhost:8081/api/applications/1/approved` with `{ status: "APPROVED" }`
- LPCO updates application status to `APPROVED`

**Console log to expect:**
```
(OGA) Notified LPCO module for application: 1 with status: APPROVED
```

---

### Test 7 — Verify Final Status (APPROVED)

```powershell
Invoke-RestMethod -Uri "http://localhost:8081/api/applications/1"
```

**Expected response:**
```json
{
  "id": 1,
  "applicantName": "John Doe",
  "productName": "Laptop",
  "status": "APPROVED"
}
```

**Approval flow complete.** ✅

---

## Part 3 — Rejection Flow

### Test 8 — Create a Second Application

```powershell
Invoke-RestMethod -Uri "http://localhost:8081/api/applications" `
  -Method POST -ContentType "application/json" `
  -Body '{"applicantName":"Jane Smith","productName":"Smartphone"}'
```

**Expected:** `id: 2`, `status: PENDING`

> A new payment is auto-created. Since payment id=1 was used in Part 2,
> this payment gets id=2 (and `applicationId: 2`).

---

### Test 9 — Complete Payment for Application 2

```powershell
Invoke-RestMethod -Uri "http://localhost:8082/api/payments/2/complete" -Method PUT
```

**Expected:** `status: COMPLETED` | Application 2 status → `PAID` | Review 2 auto-created

---

### Test 10 — Reject Review 2

```powershell
Invoke-RestMethod -Uri "http://localhost:8083/api/reviews/2/approve" `
  -Method PUT -ContentType "application/json" `
  -Body '{"status":"REJECTED"}'
```

**Expected response:**
```json
{
  "id": 2,
  "applicationId": 2,
  "status": "REJECTED"
}
```

---

### Test 11 — Verify Application 2 Is REJECTED

```powershell
Invoke-RestMethod -Uri "http://localhost:8081/api/applications/2"
```

**Expected response:**
```json
{
  "id": 2,
  "applicantName": "Jane Smith",
  "productName": "Smartphone",
  "status": "REJECTED"
}
```

**Rejection flow complete.** ✅

---

## Part 4 — Database State Verification

Run these after completing Parts 2 and 3.

### LPCO — `http://localhost:8081/h2-console` (`jdbc:h2:mem:lpco_db`)

```sql
SELECT * FROM APPLICATIONS;
```

**Expected:**
```
ID | APPLICANT_NAME | PRODUCT_NAME | STATUS
1  | John Doe       | Laptop       | APPROVED
2  | Jane Smith     | Smartphone   | REJECTED
```

---

### Payment — `http://localhost:8082/h2-console` (`jdbc:h2:mem:payment_db`)

```sql
SELECT * FROM PAYMENTS;
```

**Expected:**
```
ID | APPLICATION_ID | AMOUNT | STATUS
1  | 1              | 100.0  | COMPLETED
2  | 2              | 100.0  | COMPLETED
```

---

### OGA — `http://localhost:8083/h2-console` (`jdbc:h2:mem:oga_db`)

```sql
SELECT * FROM REVIEWS;
```

**Expected:**
```
ID | APPLICATION_ID | STATUS
1  | 1              | APPROVED
2  | 2              | REJECTED
```

---

## Part 5 — Using Postman

### Import the collection

1. Open Postman
2. Click **Import**
3. Select `Postman_Collection.json` from the project root
4. The collection **"Three-Module Trade System"** appears with four folders

### Run the complete flow

Open the **"Complete Flow Test"** folder and run in order:

| Step | Request | Expected status |
|------|---------|----------------|
| 1 | Create Application | `PENDING` |
| 2 | Complete Payment | `COMPLETED` |
| 3 | Check Application Status | `PAID` |
| 4 | Approve Review | `APPROVED` |
| 5 | Check Final Status | `APPROVED` |

---

## Success Checklist

- [ ] All three modules start without errors
- [ ] `POST /api/applications` returns `status: PENDING`
- [ ] Payment is auto-created in `payment_db`
- [ ] `PUT /api/payments/1/complete` returns `status: COMPLETED`
- [ ] Application status changes to `PAID`
- [ ] Review is auto-created in `oga_db`
- [ ] `PUT /api/reviews/1/approve` (APPROVED) updates application to `APPROVED`
- [ ] `PUT /api/reviews/2/approve` (REJECTED) updates application to `REJECTED`
- [ ] All three H2 consoles show correct data
- [ ] **Data is wiped after restart** — re-run flow after each restart ✅ (expected behaviour)

---

## Troubleshooting

### Port already in use

```powershell
# Find the PID holding port 8081
netstat -ano | findstr :8081

# Kill it
taskkill /PID <PID> /F
```

Repeat for ports 8082 and 8083 if needed.

---

### Module starts but inter-module calls fail (payment or review not created)

Check:
1. All three modules are running (verify ports 8081, 8082, 8083 in the console output)
2. The URLs in each `.properties` file are correct:
   - `lpco-module/src/main/resources/lpco.properties` → `payment.url=http://localhost:8082` and `oga.url=http://localhost:8083`
   - `payment-module/src/main/resources/payment.properties` → `lpco.url=http://localhost:8081`
   - `oga-module/src/main/resources/oga.properties` → `lpco.url=http://localhost:8081`
3. Check the console for `Failed to create payment:` or `Failed to notify LPCO module:` error messages

---

### H2 console shows no data

The H2 in-memory databases are empty after every restart — this is expected.
Re-run the test flow from Test 1 each time you restart the application.

---

### `NoSuchMethodError` or `NoSuchBeanDefinitionError` on startup

Run a clean build:
```powershell
./gradlew clean bootRun
```

---

### `java.lang.UnsupportedClassVersionError`

Your JDK is too old. The project requires **Java 21**.

```powershell
java -version   # must show 21.x.x
```

Download Amazon Corretto 21 or Eclipse Temurin 21 and set it as your active JDK.
