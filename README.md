# Java Backend Tasks Server

Implements all three tasks from `Servlet Tasks.docx` using **JDK 21** (zero external dependencies) with `doGet` and `doPost` handlers running on `http://localhost:8080`.

## Project Structure

- `src/com/backend/MainServer.java` — Starts the HTTP server on port `8080` and maps all routes.
- `src/com/backend/BaseServletHandler.java` — Base handler mirroring `HttpServlet`'s `doGet` / `doPost` lifecycle.
- `src/com/backend/JsonUtil.java` — Minimal JSON parser and serializer.
- `src/com/backend/LeaveHandler.java` — Question 1: Employee Leave Management System (`/LeaveApp/leave`).
- `src/com/backend/ShoppingCartHandler.java` — Question 2: Online Shopping Cart Management System (`/ShoppingApp/cart`).
- `src/com/backend/HospitalAppointmentHandler.java` — Question 3: Hospital Appointment Management System (`/HospitalApp/appointments`).

## Compile & Run

```powershell
& "C:\Program Files\Java\jdk-21.0.11\bin\javac.exe" -d out src\com\backend\*.java
& "C:\Program Files\Java\jdk-21.0.11\bin\java.exe" -cp out com.backend.MainServer
```

## Browser GET Routes (Pre-seeded with Sample Data)

- Home page: `http://localhost:8080/`
- **LeaveApp:** `http://localhost:8080/LeaveApp/leave`
- **ShoppingApp:** `http://localhost:8080/ShoppingApp/cart?cartId=C101`
- **HospitalApp:** `http://localhost:8080/HospitalApp/appointments?doctorId=D501&date=2026-12-20`

## Sample POST Commands (PowerShell)

### Question 1 – Submit Leave Request
```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/LeaveApp/leave" -ContentType "application/json" -Body '{"requestId":"L102","employeeId":"E502","employeeName":"Meena","leaveType":"Sick Leave","fromDate":"2026-12-25","toDate":"2026-12-26","reason":"Fever"}'
```

### Question 2 – Add / Update Product in Cart
```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/ShoppingApp/cart" -ContentType "application/json" -Body '{"cartId":"C101","customerName":"Kumar","productId":"P501","productName":"Wireless Mouse","price":"750","quantity":"1"}'
```

### Question 3 – Book Appointment
```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/HospitalApp/appointments" -ContentType "application/json" -Body '{"appointmentId":"A103","patientName":"Divya","doctorId":"D501","doctorName":"Dr. Kumar","appointmentDate":"2026-12-20","appointmentTime":"12:30","consultationFee":"500"}'
```
