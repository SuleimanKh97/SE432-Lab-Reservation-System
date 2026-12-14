# University Laboratory, Equipment & Specialized Facilities Reservation System (SE432)

A role-based Java Enterprise (Jakarta/Java EE Servlets + JSP + JDBC + MySQL) web application for managing university laboratories, specialized computer workstations, scientific equipment, and research/seminar meeting rooms with atomic double-booking prevention, maintenance scheduling, and multi-criteria search.

---

## Core Architecture & Design Patterns

### 1. Layered MVC Architecture
- **Model (`com.campus.labreservation.model`)**: `User`, abstract `Resource` with four concrete subclasses (`LaboratoryResource`, `ComputerWorkstationResource`, `ScientificEquipmentResource`, `MeetingRoomResource`), `Reservation`, `MaintenanceSchedule`, `ReservationApprovalHistory`, `Faculty`, `Department`, `ResourceCategory`, `SystemSetting`.
- **Factory Method Pattern (`com.campus.labreservation.factory`)**: Abstract `ResourceFactory` with concrete creators `LaboratoryFactory`, `ComputerWorkstationFactory`, `ScientificEquipmentFactory`, and `MeetingRoomFactory` used both when creating/editing resources from servlet forms and when reconstructing concrete subclasses from JDBC `ResultSet` rows in `ResourceDAO`.
- **Strategy Pattern (`com.campus.labreservation.strategy`)**: `ResourceSearchStrategy` interface and `ResourceSearchContext` supporting single-strategy and multi-criteria combined searches across all 8 required strategies (plus Category), while enforcing Student role authorization boundaries (`studentAccessible == true` and status != `INACTIVE`):
  1. `SearchByNameStrategy`
  2. `SearchByTypeStrategy`
  3. `SearchByFacultyDepartmentStrategy`
  4. `SearchByLocationStrategy`
  5. `SearchByAvailabilityStrategy`
  6. `SearchByDateTimeStrategy` (operating hours + active reservations & scheduled maintenance conflict exclusion)
  7. `SearchByCapacityStrategy` (effective capacity across base capacity, seating capacity, and workstations)
  8. `SearchByEquipmentSpecsStrategy` (hardware specs, installed software, OS, equipment model, serial number, facilities, supported activities)
  9. `SearchByCategoryStrategy`
- **Data Access Layer (`com.campus.labreservation.dao`)**: `UserDAO`, `ResourceDAO`, `ReservationDAO`, `MaintenanceDAO`, `AdminConfigDAO` — 100% `PreparedStatement` queries for SQL injection prevention and full JDBC transaction management.
- **Controllers & Security (`com.campus.labreservation.controller`, `com.campus.labreservation.filter`)**: 26 `@WebServlet` endpoints + `AuthFilter` (`/*`) enforcing session authentication, live blocked-account invalidation, and strict RBAC route boundaries.
- **Frontend UI (`src/main/webapp/`)**: Responsive academic UI (`css/style.css`, `js/app.js`, shared role-adaptive `views/includes/navbar.jsp`, and 19 JSP views) with `ValidationUtil.escapeHtml(...)` XSS protection.

### 2. Concurrency Control & Transaction Integrity
- **Double-Booking Prevention**: `ReservationDAO.createReservationAtomic` and `approveReservationAtomic` combine an in-JVM per-resource `ConcurrentHashMap<Integer, Object>` lock guard with MySQL row-level locking (`SELECT ... FROM resources WHERE id = ? FOR UPDATE`) inside `conn.setAutoCommit(false)` transactions.
- **Maintenance & Operating Hours Enforcement**: Bookings outside a resource's `operating_hours`, on non-`AVAILABLE` resources, or overlapping any `SCHEDULED`/`IN_PROGRESS` maintenance window are atomically rejected.
- **Audit Trail Atomicity**: Every reservation creation and status transition (`PENDING_APPROVAL` -> `APPROVED` / `REJECTED` / `CANCELLED` / `COMPLETED`) atomically records an entry in `reservation_approval_history` within the same transaction, rolling back completely on any failure.

### 3. Security Highlights
- **PBKDF2WithHmacSHA256 Password Hashing**: `PasswordUtil` uses random 16-byte salts, 65,536 iterations, 256-bit keys, and constant-time comparison (`MessageDigest.isEqual`).
- **Role-Based Access Control (RBAC)**: Strict enforcement across `STUDENT`, `FACULTY`, `LAB_ADMIN`, and `SYSTEM_ADMIN` in `AuthFilter`, servlets, and DAOs. Self-registration is restricted strictly to `STUDENT` and `FACULTY`.
- **Image Upload Security**: `ImageUploadUtil` and `@MultipartConfig` enforce a 5 MB file size limit, allowed image extensions (`.jpg`, `.jpeg`, `.png`, `.gif`, `.webp`), MIME type validation, binary magic-byte header verification, safe UUID filenames, and path-traversal protection (`UploadedImageServlet`).

---

## Database Setup (MySQL 8+)

1. Start your MySQL Server (default `localhost:3306`).
2. Import the schema and seed data:
   ```bash
   mysql -u root -p < campus_lab_db.sql
   ```
3. Configure database credentials if not using defaults (`root` with empty password) via JVM system properties or environment variables:
   - `DB_URL` (default: `jdbc:mysql://localhost:3306/campus_lab_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true`)
   - `DB_USER` (default: `root`)
   - `DB_PASSWORD` (default: `""`)
   - `DB_DRIVER` (default: `com.mysql.cj.jdbc.Driver`)
   - Optional upload directory override: `LAB_UPLOAD_DIR`

---

## Seeded Demo Accounts

All seeded accounts in `campus_lab_db.sql` use the password **`Password123!`**:

| Role | Email | University ID | Capabilities |
|------|-------|---------------|--------------|
| **Student** | `student@uni.edu` | `STU-2026-001` | Browse/search student-accessible resources, submit & cancel own future reservations |
| **Faculty** | `faculty@uni.edu` | `FAC-2026-001` | Browse/search all resources (including restricted research equipment), submit & manage bookings |
| **Lab Admin** | `labadmin@uni.edu` | `LAB-2026-001` | Manage assigned/department resources, approve/reject/complete/cancel reservations, schedule maintenance, view utilization stats |
| **System Admin** | `admin@uni.edu` | `ADM-2026-001` | Full system access: manage all users (edit/block/unblock/roles/delete), all resources & reservations, faculties, departments, categories, and system settings |

---

## Building, Testing & Deployment

### Prerequisites
- **JDK 8+** (JDK 8 or JDK 11 recommended) with `JAVA_HOME` configured
- **Apache Maven 3.6+** (or included `./mvnw` / `./mvnw.cmd` Maven Wrapper)
- **Apache Tomcat 9** (Servlet 4.0 / `javax.servlet` container)
- **MySQL 8.0+** (for runtime; automated JUnit 5 tests run completely offline using the embedded transactional `InMemoryLabJdbcDriver` with zero external database setup required)

### Run Automated JUnit 5 Test Suite & Package WAR
```bash
# Windows PowerShell / CMD
.\mvnw.cmd clean test package

# macOS / Linux
./mvnw clean test package
```

The packaged WAR artifact is produced at `target/event-system-1.0-SNAPSHOT.war`. Deploy it to Apache Tomcat 9 (`webapps/`) and navigate to `http://localhost:8080/event-system-1.0-SNAPSHOT/`.

### Test Suites Included (`src/test/java/com/campus/labreservation/`)
- `FactoryMethodTest` — Verifies `ResourceFactory` and all 4 concrete factories + subtype fields.
- `SearchStrategyTest` — Verifies all 8 required search strategies + Category, multi-criteria combined searches, and Student role authorization filtering.
- `SecurityAndValidationTest` — Verifies PBKDF2 hashing/salting, seeded credential hashes, input validation, XSS HTML escaping, and 5 MB / magic-byte / path-traversal image upload security.
- `UserAndAdminConfigDAOTest` — Verifies registration, login lookup, duplicate email/University ID prevention, profile update, block/unblock, role assignment, and System Admin faculties/departments/categories/settings CRUD.
- `ReservationWorkflowAndConcurrencyTest` — Verifies transactional 4-subtype resource CRUD, full reservation lifecycle (`PENDING_APPROVAL` -> `APPROVED` -> `COMPLETED`, `REJECTED` with reason, `CANCELLED` slot release, past-start & unauthorized cancellation blocking), overlap & maintenance blocking, approval-overlap blocking, **12-thread simultaneous concurrent booking race test (asserting exactly 1 winner)**, and mid-transaction SQL fault-injection rollback atomicity.
- `RoleBasedAccessControlTest` — Verifies `AuthFilter` public/protected routing, role matrix across all 4 roles, live blocked-user session invalidation, `ControllerHelper` student & Lab Admin scope boundaries, and 100% `PreparedStatement` SQL injection safety across all DAOs.
