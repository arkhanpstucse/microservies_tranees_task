# Three-Module Trade System - Microservices Project

## 🎯 Project Overview

A simple licensing system with three Spring Boot microservices that communicate via REST APIs.

**Architecture:** Three independent Spring Boot applications with H2 in-memory databases

### Modules
- **LPCO Module** (Port 8081) - Application Management
- **Payment Module** (Port 8082) - Payment Processing
- **OGA Module** (Port 8083) - Approval/Review Management

---

## 📋 Prerequisites

- Java 17 or higher
- Maven 3.6 or higher
- Postman (for testing)
- Any IDE (IntelliJ IDEA, Eclipse, VS Code)

---

## 🚀 How to Run

### Step 1: Build All Modules

Navigate to each module folder and build:

```bash
# Build Payment Module
cd payment-module
mvn clean install

# Build OGA Module
cd ../oga-module
mvn clean install

# Build LPCO Module
cd ../lpco-module
mvn clean install
```

### Step 2: Start All Modules (In Order)

**Important:** Start in this order to avoid connection issues:

#### Terminal 1 - Payment Module
```bash
cd payment-module
mvn spring-boot:run
```
Wait until you see: `Payment Module is running on port 8082`

#### Terminal 2 - OGA Module
```bash
cd oga-module
mvn spring-boot:run
```
Wait until you see: `OGA Module is running on port 8083`

#### Terminal 3 - LPCO Module
```bash
cd lpco-module
mvn spring-boot:run
```
Wait until you see: `LPCO Module is running on port 8081`

---

## 🔄 System Flow

```
1. User creates Application (LPCO)
   ↓
2. LPCO automatically creates Payment
   ↓
3. User completes Payment
   ↓
4. Payment notifies LPCO → Status: PAID
   ↓
5. LPCO automatically creates Review (OGA)
   ↓
6. User approves/rejects Review
   ↓
7. OGA notifies LPCO → Status: APPROVED/REJECTED
```

---

## 🧪 Testing with Postman

### Test 1: Create Application
**Request:**
```http
POST http://localhost:8081/api/applications
Content-Type: application/json

{
  "applicantName": "John Doe",
  "productName": "Laptop"
}
```

**Expected Response:**
```json
{
  "id": 1,
  "applicantName": "John Doe",
  "productName": "Laptop",
  "status": "PENDING"
}
```

**What Happens:**
- Application created with status `PENDING`
- Payment automatically created in Payment Module

---

### Test 2: Verify Payment Created
**Request:**
```http
GET http://localhost:8082/h2-console
```

Or check via H2 Console:
- URL: `jdbc:h2:mem:payment_db`
- Username: `sa`
- Password: (leave empty)
- Query: `SELECT * FROM PAYMENTS`

**Expected:** Payment record with `application_id = 1`, `amount = 100.0`, `status = PENDING`

---

### Test 3: Complete Payment
**Request:**
```http
PUT http://localhost:8082/api/payments/1/complete
```

**Expected Response:**
```json
{
  "id": 1,
  "applicationId": 1,
  "amount": 100.0,
  "status": "COMPLETED"
}
```

**What Happens:**
- Payment status → `COMPLETED`
- LPCO application status → `PAID`
- Review automatically created in OGA Module

---

### Test 4: Verify Application Updated to PAID
**Request:**
```http
GET http://localhost:8081/api/applications/1
```

**Expected Response:**
```json
{
  "id": 1,
  "applicantName": "John Doe",
  "productName": "Laptop",
  "status": "PAID"
}
```

---

### Test 5: Verify Review Created
**Request:**
```http
GET http://localhost:8083/api/reviews
```

**Expected Response:**
```json
[
  {
    "id": 1,
    "applicationId": 1,
    "status": "PENDING"
  }
]
```

---

### Test 6: Approve Review
**Request:**
```http
PUT http://localhost:8083/api/reviews/1/approve
Content-Type: application/json

{
  "status": "APPROVED"
}
```

**Expected Response:**
```json
{
  "id": 1,
  "applicationId": 1,
  "status": "APPROVED"
}
```

**What Happens:**
- Review status → `APPROVED`
- LPCO application status → `APPROVED`

---

### Test 7: Verify Final Status
**Request:**
```http
GET http://localhost:8081/api/applications/1
```

**Expected Response:**
```json
{
  "id": 1,
  "applicantName": "John Doe",
  "productName": "Laptop",
  "status": "APPROVED"
}
```

---

## 🗄️ Database Access

Each module has its own H2 console:

### LPCO Database
- URL: http://localhost:8081/h2-console
- JDBC URL: `jdbc:h2:mem:lpco_db`
- Username: `sa`
- Password: (empty)

### Payment Database
- URL: http://localhost:8082/h2-console
- JDBC URL: `jdbc:h2:mem:payment_db`
- Username: `sa`
- Password: (empty)

### OGA Database
- URL: http://localhost:8083/h2-console
- JDBC URL: `jdbc:h2:mem:oga_db`
- Username: `sa`
- Password: (empty)

---

## 📊 API Documentation

### LPCO Module (Port 8081)

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/applications` | Create new application |
| GET | `/api/applications/{id}` | Get application by ID |
| PUT | `/api/applications/{id}/paid` | Update to PAID (called by Payment) |
| PUT | `/api/applications/{id}/approved` | Update to APPROVED/REJECTED (called by OGA) |

### Payment Module (Port 8082)

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/payments` | Create payment (called by LPCO) |
| PUT | `/api/payments/{id}/complete` | Complete payment |

### OGA Module (Port 8083)

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/reviews` | Create review (called by LPCO) |
| GET | `/api/reviews` | Get all reviews |
| PUT | `/api/reviews/{id}/approve` | Approve/reject review |

---

## 🏗️ Project Structure

```
microservice/
├── lpco-module/
│   ├── src/main/java/com/nbr/lpco/
│   │   ├── controller/
│   │   │   └── LpcoController.java
│   │   ├── service/
│   │   │   └── LpcoService.java
│   │   ├── entity/
│   │   │   └── Application.java
│   │   ├── repository/
│   │   │   └── ApplicationRepository.java
│   │   ├── dto/
│   │   │   ├── ApplicationRequest.java
│   │   │   ├── PaymentRequest.java
│   │   │   └── ReviewRequest.java
│   │   └── LpcoApplication.java
│   ├── src/main/resources/
│   │   └── application.properties
│   └── pom.xml
│
├── payment-module/
│   ├── src/main/java/com/nbr/payment/
│   │   ├── controller/
│   │   │   └── PaymentController.java
│   │   ├── service/
│   │   │   └── PaymentService.java
│   │   ├── entity/
│   │   │   └── Payment.java
│   │   ├── repository/
│   │   │   └── PaymentRepository.java
│   │   ├── dto/
│   │   │   └── PaymentRequest.java
│   │   └── PaymentApplication.java
│   ├── src/main/resources/
│   │   └── application.properties
│   └── pom.xml
│
└── oga-module/
    ├── src/main/java/com/nbr/oga/
    │   ├── controller/
    │   │   └── OgaController.java
    │   ├── service/
    │   │   └── OgaService.java
    │   ├── entity/
    │   │   └── Review.java
    │   ├── repository/
    │   │   └── ReviewRepository.java
    │   ├── dto/
    │   │   ├── ReviewRequest.java
    │   │   └── ApprovalRequest.java
    │   └── OgaApplication.java
    ├── src/main/resources/
    │   └── application.properties
    └── pom.xml
```

---

## ✅ Success Checklist

- [ ] All 3 modules start on correct ports
- [ ] Can create application in LPCO
- [ ] Payment automatically created
- [ ] Can complete payment
- [ ] LPCO status updates to PAID
- [ ] Review automatically created in OGA
- [ ] Can approve in OGA
- [ ] LPCO status updates to APPROVED

---

## 🔍 Key Features

### Constructor-Based Dependency Injection
All services use constructor-based dependency injection with `@Autowired`:

```java
@Service
public class LpcoService {
    private final ApplicationRepository applicationRepository;
    private final RestTemplate restTemplate;
    
    @Autowired
    public LpcoService(ApplicationRepository applicationRepository, 
                       RestTemplate restTemplate) {
        this.applicationRepository = applicationRepository;
        this.restTemplate = restTemplate;
    }
}
```

### Inter-Module Communication
Modules communicate using `RestTemplate`:

```java
// LPCO → Payment
restTemplate.postForObject(paymentUrl + "/api/payments", request, Object.class);

// Payment → LPCO
restTemplate.put(lpcoUrl + "/api/applications/" + id + "/paid", null);
```

### Status Management
- **PENDING** → Initial application state
- **PAID** → After payment completion
- **APPROVED/REJECTED** → Final state after review

---

## 🐛 Troubleshooting

### Module won't start
- Ensure port is not in use
- Check Java version (must be 17+)
- Verify Maven installation

### Module communication fails
- Ensure all modules are running
- Check URLs in `application.properties`
- Verify no firewall blocking

### Database issues
- H2 is in-memory, data resets on restart
- Access H2 console to verify data
- Check `spring.jpa.show-sql=true` logs

---

## 📝 Notes

- **No authentication required** (beginner-friendly)
- **No complex validation** (focus on microservices)
- **In-memory database** (no setup required)
- **Standard Spring Boot practices** (constructor injection, service layer)

---

## 👨‍💻 Development Standards

✅ Constructor-based dependency injection with @Autowired  
✅ Service layer pattern  
✅ Repository pattern with JPA  
✅ DTO pattern for requests  
✅ RESTful API design  
✅ Clean separation of concerns  
✅ Lombok for boilerplate reduction  

---

## 📧 Support

For issues or questions, review the:
- Application logs in terminal
- H2 console for database state
- Postman responses for API errors

---

**Happy Coding! 🚀**
