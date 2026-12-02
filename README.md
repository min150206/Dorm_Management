# Dormitory Management System

Desktop application built with **JavaFX (Version 17)**, **PostgreSQL**, and **plain JDBC** following a strict **3-tier architecture** (no ORM, no Spring Boot).

## 1. Architecture (3-Tier)

* **Presentation / GUI Tier (`com.dorm.ui.controller`, `src/main/resources/com/dorm/*.fxml`):** JavaFX views and controllers. Calls only the Service tier.
* **Business / Controller Tier (`com.dorm.service`, `com.dorm.service.impl`, `com.dorm.util`):** Input validation, SHA-256 password hashing, role/ownership checks, and multi-step workflow orchestration. Calls only the DAO/DB tier.
* **Database Tier (`com.dorm.db`, `com.dorm.dao`, `com.dorm.dao.impl`, `com.dorm.model`, `src/main/resources/schema.sql`):** PostgreSQL schema, JDBC connection & transaction management (`TransactionManager`), domain models/enums, and SQL queries via `PreparedStatement`.

## 2. Database Setup

1. Make sure **PostgreSQL** is running locally (default port `5432`).
2. Open **pgAdmin** (or `psql`) and create an empty database named **`dorm_management`**:
   ```sql
   CREATE DATABASE dorm_management;
   ```
3. Check the connection credentials in `src/main/java/com/dorm/db/DatabaseConnection.java`:
   ```java
   private static final String URL  = "jdbc:postgresql://localhost:5432/dorm_management";
   private static final String USER = "postgres";
   private static final String PASS = "postgres";
   ```
   Update `USER` and `PASS` if your local PostgreSQL uses a different password.
4. On first launch, `DatabaseSetup.initialize()` automatically executes `schema.sql` and seeds initial accounts, room types, and pre-synced student profiles.

## 3. Build & Run

Requires **JDK 11+** and **Maven**:

```bash
mvn clean javafx:run
```

*(Or open the `Final` folder as a Maven project in IntelliJ IDEA and run the `javafx:run` Maven goal.)*

## 4. Demo Accounts & Pre-Synced Students

| Role | Username | Password | Notes |
| :--- | :--- | :--- | :--- |
| **ADMIN** | `admin` | `admin123` | Full management of rooms, contracts, payments, requests, and student accounts |
| **STAFF** | `staff` | `staff123` | Maintenance staff — views and resolves `REPAIR` requests |
| **STUDENT** | `10422001` .. `10422004` | *(Issued by Admin)* | Pre-synced university profiles (`account_id = NULL`). Log in as `admin` → **Students & Dorm Accounts**, select a student, set a password, and click **+ Create Student Account** |
