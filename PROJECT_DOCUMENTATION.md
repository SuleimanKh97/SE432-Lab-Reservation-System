# Software Engineering Documentation
## University Laboratory, Equipment & Specialized Facilities Reservation System

| Metadata | Details |
| :--- | :--- |
| **Course** | SE432 – Software Engineering for Web Applications |
| **Project Title** | University Laboratory, Equipment & Specialized Facilities Reservation System |
| **Maven Coordinates** | `com.campus:event-system:1.0-SNAPSHOT` (`war`) |
| **Base Java Package** | `com.campus.labreservation` |
| **Database Schema** | `campus_lab_db` (MySQL 8 / InnoDB, 13 relational tables) |
| **Codebase Footprint** | 67 main Java files, 20 JSP views, 26 `@WebServlet` endpoints, 7 test files (38 JUnit 5 `@Test` methods) |

---

## Table of Contents

1. [Project Overview, Objective & Problem Statement](#1-project-overview-objective--problem-statement)
2. [Technical Stack & MVC Architecture](#2-technical-stack--mvc-architecture)
3. [Complete Requirements Traceability Matrix](#3-complete-requirements-traceability-matrix)
4. [Design Patterns Architecture](#4-design-patterns-architecture)
5. [Database Design & Schema Dictionary](#5-database-design--schema-dictionary)
6. [Security & Concurrency Architecture](#6-security--concurrency-architecture)
7. [Complete URL Route Reference & Role Access Matrix](#7-complete-url-route-reference--role-access-matrix)
8. [Testing Strategy, Coverage Report & Deployment Guide](#8-testing-strategy-coverage-report--deployment-guide)

---

## 1. Project Overview, Objective & Problem Statement

### 1.1 Problem Statement
Universities manage diverse high-value shared facilities—teaching laboratories, GPU/specialized computer workstations, precision scientific instruments, and seminar/defense meeting rooms—across multiple faculties and departments. Managing bookings manually (spreadsheets, email requests, or paper logs) causes:
- **Double bookings & race conditions** when multiple students or faculty members request the same facility for overlapping time slots.
- **Unauthorized access** when restricted scientific instruments or inactive facilities are visible or bookable by unprivileged users.
- **Unplanned scheduling conflicts** when bookings overlap with calibration or preventive maintenance windows.
- **Lack of auditability & utilization insight** for Lab Administrators and System Administrators who must review approvals, track rejection reasons, and monitor equipment usage hours.

### 1.2 Project Objective
The **University Laboratory, Equipment & Specialized Facilities Reservation System** is a multi-role Java EE (Jakarta/Servlet 4.0 + JSP + JDBC + MySQL) MVC web application built for **SE432 – Software Engineering for Web Applications**. It provides:
- **Strict Role-Based Access Control (RBAC)** across four distinct university roles (`STUDENT`, `FACULTY`, `LAB_ADMIN`, `SYSTEM_ADMIN`) enforced centrally via `AuthFilter` and `HttpSession`.
- **Extensible Domain Modeling** using the **Factory Method** design pattern (`ResourceFactory` and four concrete factories) to instantiate and persist four specialized resource types using Joined-Table Inheritance.
- **Composable Multi-Criteria Search** using the **Strategy** design pattern (`ResourceSearchStrategy`, nine concrete strategies, and `ResourceSearchContext`) supporting single and combined filtering plus automatic Student authorization filtering.
- **Double-Booking-Proof Concurrency Control** combining in-JVM per-resource synchronization (`ConcurrentHashMap<Integer, Object>`) with MySQL row-level locking (`SELECT ... FROM resources WHERE id = ? FOR UPDATE`) inside explicit `setAutoCommit(false)` ACID transactions.
- **Full Auditability & Maintenance Integration** with `reservation_approval_history` recording every state transition and `maintenance_schedules` blocking conflicting reservations automatically.

---

## 2. Technical Stack & MVC Architecture

### 2.1 Technology Stack

| Layer | Technology / Library | Version / Configuration |
| :--- | :--- | :--- |
| **Language** | Java (JDK) | Java 8 (`maven.compiler.source/target = 1.8`) |
| **Web Container / API** | Java Servlet API (`javax.servlet:javax.servlet-api`) | 4.0.1 (`provided`), Servlet 4.0 `web.xml`, Apache Tomcat 9.x |
| **View Layer** | JSP, HTML5, CSS3 (`css/style.css`), Vanilla JS (`js/app.js`) | 20 JSP files (`index.jsp`, `views/includes/navbar.jsp`, 18 views) |
| **Database & Driver** | MySQL 8.x (InnoDB, `utf8mb4_unicode_ci`), `com.mysql:mysql-connector-j` | 8.3.0 |
| **Build & Packaging** | Apache Maven (`mvnw.cmd` / `mvnw`), `maven-compiler-plugin` 3.11.0, `maven-war-plugin` 3.3.2 | Produces `target/event-system-1.0-SNAPSHOT.war` |
| **Testing** | JUnit Jupiter (`junit-jupiter-api` / `junit-jupiter-engine`), `maven-surefire-plugin` 3.2.5 | 5.10.2 + pure-Java `InMemoryLabJdbcDriver` |
| **Password Security** | `javax.crypto.SecretKeyFactory` (`PBKDF2WithHmacSHA256`) | 16-byte `SecureRandom` salt, 65,536 iterations, 256-bit key |

### 2.2 Package Structure (`src/main/java/com/campus/labreservation`)

| Package | File Count | Responsibility |
| :--- | :---: | :--- |
| `model` | 13 | Domain entities (`User`, abstract `Resource`, 4 concrete subclasses, `Reservation`, `MaintenanceSchedule`, `ReservationApprovalHistory`, `Faculty`, `Department`, `ResourceCategory`, `SystemSetting`) |
| `factory` | 5 | Factory Method pattern (`ResourceFactory` + 4 concrete resource factories) |
| `strategy` | 12 | Strategy pattern (`ResourceSearchStrategy`, `ResourceSearchCriteria`, `ResourceSearchContext`, 9 concrete filter strategies) |
| `util` | 4 | Cross-cutting utilities (`DBConnection`, `PasswordUtil`, `ValidationUtil`, `ImageUploadUtil`) |
| `dao` | 5 | JDBC persistence & transactions (`UserDAO`, `ResourceDAO`, `ReservationDAO`, `MaintenanceDAO`, `AdminConfigDAO`) |
| `filter` | 1 | Central authentication, live blocked-user re-check, and RBAC (`AuthFilter`) |
| `controller` | 27 | `ControllerHelper` + 26 `@WebServlet` HTTP controllers |

### 2.3 Layered MVC Architecture Diagram

```mermaid
flowchart TD
    Browser["Browser Client (HTML5 / CSS3 / JS)"] -->|HTTP GET / POST| Filter["AuthFilter (@WebFilter /*) - UTF-8, Session, Blocked Check, RBAC"]
    Filter -->|Public or Authorized| Servlets["Controllers (26 @WebServlet Classes + ControllerHelper)"]
    Filter -->|Unauthenticated| LoginRedirect["Redirect to /login"]
    Filter -->|Unauthorized Role| Forbidden["HTTP 403 Forbidden"]

    Servlets -->|Resource Creation & Hydration| Factory["Factory Method Layer - ResourceFactory + 4 Concrete Factories"]
    Servlets -->|Multi-Criteria Filtering| Strategy["Strategy Pattern Layer - ResourceSearchContext + 9 Strategies"]
    Servlets -->|Hashing, Validation, 5MB Uploads| Utils["Utilities Layer - PasswordUtil, ValidationUtil, ImageUploadUtil"]
    Servlets -->|CRUD & Atomic Workflows| DAOs["Data Access Layer (100% PreparedStatement) - 5 DAOs"]

    DAOs -->|Reconstruct Concrete Subtypes| Factory
    DAOs -->|Operating Hours Validation| Strategy
    DAOs -->|JDBC Connection| DBConn["DBConnection"]
    DBConn -->|ACID Transactions & FOR UPDATE Locks| MySQL[("MySQL Database - campus_lab_db (13 InnoDB Tables)")]

    Servlets -->|Request Attributes & Forward| JSP["View Layer (20 JSP Views + navbar.jsp) - XSS-Safe"]
    JSP -->|Rendered HTML| Browser
```

---

## 3. Complete Requirements Traceability Matrix

Every functional, architectural, security, database, and testing requirement in the SE432 specification maps directly to concrete artifacts in this codebase:

| SE432 Requirement Area | Specific Requirement | Java Classes & Methods | URLs & JSP Views | Database Tables | Verification Tests (`src/test/`) |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **1. User Management & Roles** | 4 roles (`STUDENT`, `FACULTY`, `LAB_ADMIN`, `SYSTEM_ADMIN`), self-registration limited to `STUDENT`/`FACULTY`, duplicate email & university ID prevention | `User` (`ROLE_*`), `RegisterServlet`, `LoginServlet`, `LogoutServlet`, `HomeServlet`, `UserDAO.createUser`, `existsByEmail`, `existsByUniversityId`, `ValidationUtil.isValidSelfRegisterRole` | `/register` (`register.jsp`), `/login` (`login.jsp`), `/logout`, `/home`, `/student/home`, `/faculty/home`, `/lab-admin/home`, `/admin/home` | `users` (`uq_users_email`, `uq_users_university_id`, `chk_users_role`) | `UserAndAdminConfigDAOTest.registrationLoginDuplicateChecksAndPasswordVerification`, `SecurityAndValidationTest.validationUtilChecksEmailsUniversityIdsRolesTimesAndEscapesHtml` |
| **1. Session Management** | `HttpSession` tracking (`loggedUser`, `userRole`), 30-min timeout, HTTP-only cookie, logout invalidation, live blocked-account invalidation | `LoginServlet`, `LogoutServlet`, `AuthFilter.doFilter`, `web.xml` (`<session-timeout>30</session-timeout>`, `<http-only>true</http-only>`) | All protected routes (`/*`) | `users` (`blocked`) | `RoleBasedAccessControlTest.publicRoutesBypassAuthenticationWhileProtectedRoutesRedirectToLogin`, `blockedUserSessionIsInvalidatedImmediatelyOnNextRequest` |
| **1. User Profiles** | View/update full name, faculty, department, university ID, optional password change with current password verification | `ProfileServlet`, `UserDAO.updateProfile`, `PasswordUtil.verifyPassword`, `hashPassword` | `/profile` (`profile.jsp`) | `users`, `faculties`, `departments` | `UserAndAdminConfigDAOTest.profileUpdateBlockUnblockRoleChangeAndDelete` |
| **2. Factory Method & 4 Resource Types** | Abstract `Resource` + 4 subclasses (`LaboratoryResource`, `ComputerWorkstationResource`, `ScientificEquipmentResource`, `MeetingRoomResource`) with all common & type-specific fields, 4 statuses (`AVAILABLE`, `UNAVAILABLE`, `UNDER_MAINTENANCE`, `INACTIVE`), created via Factory Method | `Resource`, `LaboratoryResource`, `ComputerWorkstationResource`, `ScientificEquipmentResource`, `MeetingRoomResource`, `ResourceFactory`, `LaboratoryFactory`, `ComputerWorkstationFactory`, `ScientificEquipmentFactory`, `MeetingRoomFactory`, `ResourceDAO` | `/resources/add` (`add-resource.jsp`), `/resources/edit` (`edit-resource.jsp`), `/resources/detail` (`resource-detail.jsp`), `/resources/status`, `/resources/delete` | `resources`, `laboratories`, `computer_workstations`, `scientific_equipment`, `meeting_rooms` | `FactoryMethodTest` (all 6 `@Test` methods), `ReservationWorkflowAndConcurrencyTest.resourceDaoPersistsAndReconstructsAllFourSubtypesViaFactory` |
| **2. Image Upload (5MB Limit)** | Optional resource image upload validated for <= 5MB, extension, MIME, and magic bytes; safe UUID storage and path-traversal-safe serving | `ImageUploadUtil` (`MAX_IMAGE_SIZE_BYTES`, `validateImageBytes`, `validateAndSave`, `resolveSafeUploadPath`), `AddResourceServlet`, `EditResourceServlet` (`@MultipartConfig`), `UploadedImageServlet` | `/resources/add`, `/resources/edit`, `/uploads/*` | `resources.image_path` | `SecurityAndValidationTest.imageUploadRejectsOversizedFilesOver5MB`, `imageUploadRejectsInvalidExtensionContentTypeAndSpoofedMagicBytes`, `imageUploadSavesValidPartWithUuidAndPreventsPathTraversal` |
| **3. Reservation Workflow (5 Statuses)** | Lifecycle: `PENDING_APPROVAL`, `APPROVED`, `REJECTED` (mandatory reason), `CANCELLED`, `COMPLETED`; Faculty research/teaching purpose support; audit trail | `Reservation` (`STATUS_*`), `ReservationApprovalHistory`, `ReservationDAO` (`createReservationAtomic`, `approveReservationAtomic`, `rejectReservation`, `cancelReservation`, `completeReservation`, `findApprovalHistory`), `CreateReservationServlet`, `MyReservationsServlet`, `CancelReservationServlet`, `ManageReservationsServlet`, `ReservationActionServlet` | `/reservations/create`, `/reservations/my` (`my-reservations.jsp`), `/reservations/cancel`, `/reservations/manage` (`manage-reservations.jsp`), `/reservations/action` | `reservations`, `reservation_approval_history` | `ReservationWorkflowAndConcurrencyTest.fullReservationLifecycleApprovalCompletionRejectionAndCancellation` |
| **3. Cancellation & Authorization Rules** | Users cancel only their own `PENDING_APPROVAL`/`APPROVED` reservations strictly before start time; admins can cancel; slot immediately freed | `ReservationDAO.cancelReservation(int, int, boolean)`, `CancelReservationServlet` (HTTP 403 on `SecurityException`), `ReservationActionServlet` | `/reservations/cancel`, `/reservations/action` | `reservations`, `reservation_approval_history` | `ReservationWorkflowAndConcurrencyTest.fullReservationLifecycleApprovalCompletionRejectionAndCancellation` |
| **4. Concurrency & Double-Booking Prevention** | Prevent overlapping reservations, maintenance conflicts, out-of-hours bookings, and overlapping approvals under concurrent load with ACID rollback | `ReservationDAO` (`RESOURCE_LOCKS` `ConcurrentHashMap`, `SELECT ... FROM resources WHERE id = ? FOR UPDATE`, `conn.setAutoCommit(false)`, `conn.rollback()`) | `/reservations/create`, `/reservations/action` | `resources`, `reservations`, `maintenance_schedules`, `reservation_approval_history` | `ReservationWorkflowAndConcurrencyTest.preventsOverlappingReservationsMaintenanceConflictsAndOutOfHoursBookings`, `preventsApprovingOverlappingReservation`, `simultaneousConcurrentReservationRequestsAllowExactlyOneWinner`, `databaseTransactionIntegrityRollsBackAtomicallyOnFailure` |
| **5. Strategy Pattern Search (8+ Strategies)** | Search by Name, Type, Faculty/Department, Location, Availability, Date & Time, Capacity, Equipment Specs, + Category; multi-criteria combining; Student authorization filtering | `ResourceSearchStrategy`, `ResourceSearchCriteria`, `ResourceSearchContext` (`setStrategy`, `addStrategy`, `buildDefaultCombinedContext`), `SearchByNameStrategy`, `SearchByTypeStrategy`, `SearchByFacultyDepartmentStrategy`, `SearchByLocationStrategy`, `SearchByAvailabilityStrategy`, `SearchByDateTimeStrategy`, `SearchByCapacityStrategy`, `SearchByEquipmentSpecsStrategy`, `SearchByCategoryStrategy`, `ResourceListServlet`, `ReservationDAO.findUnavailableResourceIdsForSlot` | `/resources` (`resources.jsp`) | `resources` + 4 subtype tables, `reservations`, `maintenance_schedules` | `SearchStrategyTest` (all 12 `@Test` methods) |
| **6. Lab Admin Panel & Maintenance** | Manage assigned/department resources, approve/reject/complete/cancel reservations within scope, schedule/update/delete maintenance, view utilization statistics & history | `LabAdminHomeServlet`, `MaintenanceServlet`, `ResourceHistoryServlet`, `ManageReservationsServlet`, `ReservationActionServlet`, `ControllerHelper.canManageResource`, `MaintenanceDAO`, `ResourceDAO.getResourceUtilizationStats` | `/lab-admin/home` (`lab-admin-home.jsp`), `/maintenance` (`maintenance.jsp`), `/resources/history` (`resource-history.jsp`), `/reservations/manage` | `resources`, `reservations`, `maintenance_schedules`, `reservation_approval_history` | `RoleBasedAccessControlTest.studentAuthorizationAndLabAdminScopeHelpersEnforceBoundaries`, `ReservationWorkflowAndConcurrencyTest.preventsOverlappingReservationsMaintenanceConflictsAndOutOfHoursBookings` |
| **6. System Admin Panel** | Full user management (edit, block/unblock, role update, delete with self-protection), faculties, departments, resource categories, system settings, global stats | `SystemAdminHomeServlet`, `AdminUsersServlet`, `EditUserServlet`, `AdminSettingsServlet`, `UserDAO`, `AdminConfigDAO` | `/admin/home` (`admin-home.jsp`), `/admin/users` (`admin-users.jsp`), `/admin/users/edit` (`edit-user.jsp`), `/admin/settings` (`admin-settings.jsp`) | `users`, `faculties`, `departments`, `resource_categories`, `system_settings` | `UserAndAdminConfigDAOTest.profileUpdateBlockUnblockRoleChangeAndDelete`, `adminConfigManagesFacultiesDepartmentsCategoriesAndSettings`, `RoleBasedAccessControlTest.roleRouteMatrixEnforcedStrictlyAcrossAllFourRoles` |
| **7. Database Integrity & Security** | Normalized schema, PKs/FKs/UNIQUE/CHECK/indexes, PBKDF2-SHA256 salting, 100% `PreparedStatement` (SQLi prevention), HTML escaping (XSS prevention) | `PasswordUtil`, `ValidationUtil.escapeHtml`, all 5 DAOs, `campus_lab_db.sql` | All views (`ValidationUtil.escapeHtml(...)`) | All 13 tables in `campus_lab_db.sql` | `SecurityAndValidationTest` (all 6 `@Test` methods), `RoleBasedAccessControlTest.allDaoSourceFilesUsePreparedStatementExclusively` |
| **8. Automated Testing** | JUnit 5 tests covering all 8 SE432 Section 8 categories including multi-threaded concurrency and SQL rollback atomicity | `FactoryMethodTest`, `SearchStrategyTest`, `SecurityAndValidationTest`, `UserAndAdminConfigDAOTest`, `ReservationWorkflowAndConcurrencyTest`, `RoleBasedAccessControlTest`, `InMemoryLabJdbcDriver` | N/A (`mvnw.cmd clean test package`) | Mirrors all 13 schema tables in-memory | 38 `@Test` methods across 6 test suites |

---

## 4. Design Patterns Architecture

### 4.1 Factory Method Pattern (`com.campus.labreservation.factory`)

**Purpose & Design Rationale:**
The system manages four specialized resource categories, each with distinct domain attributes, display summaries (`getSpecificSummary()`), search text (`getSpecsSearchText()`), and capacity semantics (`getEffectiveCapacity()`). The **Factory Method** pattern decouples callers—both HTTP controllers (`AddResourceServlet`, `EditResourceServlet`) and persistence hydration (`ResourceDAO`)—from concrete resource constructors. Adding a new resource type (e.g., `3D_PRINTER`) requires adding one `Resource` subclass, one `ResourceFactory` subclass, and one dispatch branch in `ResourceFactory.getFactory(...)` without altering servlet orchestration or search logic.

```mermaid
classDiagram
    class Resource {
        <<abstract>>
        +String TYPE_LABORATORY
        +String TYPE_COMPUTER_WORKSTATION
        +String TYPE_SCIENTIFIC_EQUIPMENT
        +String TYPE_MEETING_ROOM
        +String STATUS_AVAILABLE
        +String STATUS_UNAVAILABLE
        +String STATUS_UNDER_MAINTENANCE
        +String STATUS_INACTIVE
        -int id
        -String name
        -String description
        -String resourceType
        -String category
        -String faculty
        -String department
        -String location
        -Integer capacity
        -String availabilityStatus
        -String operatingHours
        -String imagePath
        -boolean studentAccessible
        -Integer managedByLabAdminId
        +getSpecificSummary()* String
        +getSpecsSearchText()* String
        +getEffectiveCapacity() Integer
        +getResourceTypeDisplayName() String
    }

    class LaboratoryResource {
        -String labNumber
        -String labSupervisor
        -Integer availableWorkstations
        -String supportedActivities
        +getEffectiveCapacity() Integer
        +getSpecificSummary() String
        +getSpecsSearchText() String
    }

    class ComputerWorkstationResource {
        -String computerSpecs
        -String installedSoftware
        -String operatingSystem
        +getSpecificSummary() String
        +getSpecsSearchText() String
    }

    class ScientificEquipmentResource {
        -String equipmentModel
        -String serialNumber
        -String usageInstructions
        -String requiredTraining
        +getSpecificSummary() String
        +getSpecsSearchText() String
    }

    class MeetingRoomResource {
        -String roomNumber
        -Integer seatingCapacity
        -String availableFacilities
        +getEffectiveCapacity() Integer
        +getSpecificSummary() String
        +getSpecsSearchText() String
    }

    class ResourceFactory {
        <<abstract>>
        +createResource(Map~String, String~ params)* Resource
        #populateCommonFields(Resource r, Map~String, String~ params) void
        +getFactory(String resourceType)$ ResourceFactory
        +create(String resourceType, Map~String, String~ params)$ Resource
    }

    class LaboratoryFactory {
        +createResource(Map~String, String~ params) Resource
    }

    class ComputerWorkstationFactory {
        +createResource(Map~String, String~ params) Resource
    }

    class ScientificEquipmentFactory {
        +createResource(Map~String, String~ params) Resource
    }

    class MeetingRoomFactory {
        +createResource(Map~String, String~ params) Resource
    }

    Resource <|-- LaboratoryResource
    Resource <|-- ComputerWorkstationResource
    Resource <|-- ScientificEquipmentResource
    Resource <|-- MeetingRoomResource

    ResourceFactory <|-- LaboratoryFactory
    ResourceFactory <|-- ComputerWorkstationFactory
    ResourceFactory <|-- ScientificEquipmentFactory
    ResourceFactory <|-- MeetingRoomFactory

    LaboratoryFactory ..> LaboratoryResource : creates
    ComputerWorkstationFactory ..> ComputerWorkstationResource : creates
    ScientificEquipmentFactory ..> ScientificEquipmentResource : creates
    MeetingRoomFactory ..> MeetingRoomResource : creates
```

### 4.2 Strategy Pattern (`com.campus.labreservation.strategy`)

**Purpose & Design Rationale:**
Resource discovery requires eight distinct filter behaviors (plus category filtering) that must work both independently and in arbitrary multi-criteria combinations, while enforcing Student role visibility boundaries (`studentAccessible == true` and `availabilityStatus != INACTIVE`). The **Strategy** pattern encapsulates each filtering algorithm behind `ResourceSearchStrategy`. `ResourceSearchContext` supports single-strategy execution (`setStrategy`) and composable chaining (`addStrategy` / `buildDefaultCombinedContext`). Critically, `SearchByDateTimeStrategy` stays 100% decoupled from JDBC by receiving conflicting resource IDs via `ResourceSearchCriteria.setUnavailableResourceIds(Set<Integer>)` (populated by `ResourceListServlet` using `ReservationDAO.findUnavailableResourceIdsForSlot(...)`) and checking operating hours via `SearchByDateTimeStrategy.isWithinOperatingHours(...)`.

```mermaid
classDiagram
    class ResourceSearchStrategy {
        <<interface>>
        +filter(List~Resource~ resources, ResourceSearchCriteria criteria) List~Resource~
    }

    class ResourceSearchContext {
        -List~ResourceSearchStrategy~ strategies
        +setStrategy(ResourceSearchStrategy strategy) void
        +addStrategy(ResourceSearchStrategy strategy) void
        +clearStrategies() void
        +getStrategies() List~ResourceSearchStrategy~
        +executeSearch(List~Resource~ resources, ResourceSearchCriteria criteria) List~Resource~
        +buildDefaultCombinedContext(ResourceSearchCriteria criteria)$ ResourceSearchContext
    }

    class ResourceSearchCriteria {
        -String name
        -String resourceType
        -String faculty
        -String department
        -String location
        -String availabilityStatus
        -LocalDate date
        -LocalTime startTime
        -LocalTime endTime
        -Integer minCapacity
        -String equipmentSpecs
        -String category
        -String userRole
        -Set~Integer~ unavailableResourceIds
        -Predicate~Integer~ unavailableResourcePredicate
        +isResourceUnavailable(int resourceId) boolean
        +hasUnavailableConstraints() boolean
    }

    class SearchByNameStrategy {
        +filter(List~Resource~, ResourceSearchCriteria) List~Resource~
    }
    class SearchByTypeStrategy {
        +filter(List~Resource~, ResourceSearchCriteria) List~Resource~
    }
    class SearchByFacultyDepartmentStrategy {
        +filter(List~Resource~, ResourceSearchCriteria) List~Resource~
    }
    class SearchByLocationStrategy {
        +filter(List~Resource~, ResourceSearchCriteria) List~Resource~
    }
    class SearchByAvailabilityStrategy {
        +filter(List~Resource~, ResourceSearchCriteria) List~Resource~
    }
    class SearchByDateTimeStrategy {
        +filter(List~Resource~, ResourceSearchCriteria) List~Resource~
        +isWithinOperatingHours(String, LocalTime, LocalTime)$ boolean
    }
    class SearchByCapacityStrategy {
        +filter(List~Resource~, ResourceSearchCriteria) List~Resource~
    }
    class SearchByEquipmentSpecsStrategy {
        +filter(List~Resource~, ResourceSearchCriteria) List~Resource~
    }
    class SearchByCategoryStrategy {
        +filter(List~Resource~, ResourceSearchCriteria) List~Resource~
    }

    ResourceSearchContext o-- ResourceSearchStrategy
    ResourceSearchContext ..> ResourceSearchCriteria : evaluates
    ResourceSearchStrategy ..> ResourceSearchCriteria : reads

    ResourceSearchStrategy <|.. SearchByNameStrategy
    ResourceSearchStrategy <|.. SearchByTypeStrategy
    ResourceSearchStrategy <|.. SearchByFacultyDepartmentStrategy
    ResourceSearchStrategy <|.. SearchByLocationStrategy
    ResourceSearchStrategy <|.. SearchByAvailabilityStrategy
    ResourceSearchStrategy <|.. SearchByDateTimeStrategy
    ResourceSearchStrategy <|.. SearchByCapacityStrategy
    ResourceSearchStrategy <|.. SearchByEquipmentSpecsStrategy
    ResourceSearchStrategy <|.. SearchByCategoryStrategy
```

---

## 5. Database Design & Schema Dictionary

The relational schema is defined in `campus_lab_db.sql` using **InnoDB** (`utf8mb4_unicode_ci`) across **13 normalized tables**.

### 5.1 Entity-Relationship Diagram

```mermaid
erDiagram
    FACULTIES ||--o{ DEPARTMENTS : "contains (CASCADE)"
    USERS ||--o{ RESOURCES : "manages as lab admin (SET NULL)"
    RESOURCES ||--o| LABORATORIES : "is a (1:1 CASCADE)"
    RESOURCES ||--o| COMPUTER_WORKSTATIONS : "is a (1:1 CASCADE)"
    RESOURCES ||--o| SCIENTIFIC_EQUIPMENT : "is a (1:1 CASCADE)"
    RESOURCES ||--o| MEETING_ROOMS : "is a (1:1 CASCADE)"
    USERS ||--o{ RESERVATIONS : "requests (CASCADE)"
    USERS ||--o{ RESERVATIONS : "approves (SET NULL)"
    RESOURCES ||--o{ RESERVATIONS : "booked by (CASCADE)"
    RESOURCES ||--o{ MAINTENANCE_SCHEDULES : "undergoes (CASCADE)"
    USERS ||--o{ MAINTENANCE_SCHEDULES : "schedules (SET NULL)"
    RESERVATIONS ||--o{ RESERVATION_APPROVAL_HISTORY : "audited by (CASCADE)"
    USERS ||--o{ RESERVATION_APPROVAL_HISTORY : "acted by (SET NULL)"

    FACULTIES {
        int id PK
        varchar name UK
    }
    DEPARTMENTS {
        int id PK
        int faculty_id FK
        varchar name
    }
    RESOURCE_CATEGORIES {
        int id PK
        varchar name UK
        varchar description
    }
    SYSTEM_SETTINGS {
        varchar setting_key PK
        varchar setting_value
        varchar description
    }
    USERS {
        int id PK
        varchar full_name
        varchar email UK
        varchar password_hash
        varchar role
        varchar faculty
        varchar department
        varchar university_id UK
        tinyint blocked
        timestamp created_at
    }
    RESOURCES {
        int id PK
        varchar name
        text description
        varchar resource_type
        varchar category
        varchar faculty
        varchar department
        varchar location
        int capacity
        varchar availability_status
        varchar operating_hours
        varchar image_path
        tinyint student_accessible
        int managed_by_lab_admin_id FK
        timestamp created_at
    }
    LABORATORIES {
        int resource_id PK,FK
        varchar lab_number
        varchar lab_supervisor
        int available_workstations
        text supported_activities
    }
    COMPUTER_WORKSTATIONS {
        int resource_id PK,FK
        text computer_specs
        text installed_software
        varchar operating_system
    }
    SCIENTIFIC_EQUIPMENT {
        int resource_id PK,FK
        varchar equipment_model
        varchar serial_number
        text usage_instructions
        varchar required_training
    }
    MEETING_ROOMS {
        int resource_id PK,FK
        varchar room_number
        int seating_capacity
        text available_facilities
    }
    RESERVATIONS {
        int id PK
        int user_id FK
        int resource_id FK
        date reservation_date
        time start_time
        time end_time
        varchar purpose
        varchar status
        varchar rejection_reason
        int approved_by FK
        timestamp created_at
        timestamp updated_at
    }
    MAINTENANCE_SCHEDULES {
        int id PK
        int resource_id FK
        int scheduled_by FK
        date maintenance_date
        time start_time
        time end_time
        varchar reason
        varchar status
        timestamp created_at
    }
    RESERVATION_APPROVAL_HISTORY {
        int id PK
        int reservation_id FK
        int action_by FK
        varchar previous_status
        varchar new_status
        varchar notes
        timestamp action_at
    }
```

### 5.2 Rationale for Joined-Table (Class Table) Inheritance
Rather than storing all four resource subtypes in one sparse table with dozens of nullable columns (Single Table Inheritance) or duplicating common columns across four separate tables (Concrete Table Inheritance), `campus_lab_db.sql` uses **Joined-Table Inheritance**:
- `resources` stores all common fields and serves as the single foreign-key target for `reservations` and `maintenance_schedules` (enabling clean referential integrity and unified `SELECT ... FOR UPDATE` locking).
- Each subtype (`laboratories`, `computer_workstations`, `scientific_equipment`, `meeting_rooms`) shares `resource_id` as both its `PRIMARY KEY` and `FOREIGN KEY` referencing `resources(id) ON DELETE CASCADE`, enforcing strict 1:1 relationships and 3NF normalization without null bloat.

### 5.3 Complete Table Dictionary (`campus_lab_db.sql`)

| # | Table | Primary Key | Foreign Keys & Cascade Rules | Unique / Check Constraints | Indexes |
| :---: | :--- | :--- | :--- | :--- | :--- |
| 1 | `faculties` | `id` (`AUTO_INCREMENT`) | — | `uq_faculties_name (name)` | Primary + Unique |
| 2 | `departments` | `id` (`AUTO_INCREMENT`) | `fk_departments_faculty`: `faculty_id` -> `faculties(id)` (`ON DELETE CASCADE ON UPDATE CASCADE`) | `uq_departments_faculty_name (faculty_id, name)` | `idx_departments_faculty_id` |
| 3 | `resource_categories` | `id` (`AUTO_INCREMENT`) | — | `uq_resource_categories_name (name)` | Primary + Unique |
| 4 | `system_settings` | `setting_key` (`VARCHAR(100)`) | — | — | Primary |
| 5 | `users` | `id` (`AUTO_INCREMENT`) | — | `uq_users_email (email)`, `uq_users_university_id (university_id)`, `chk_users_role` (`STUDENT`, `FACULTY`, `LAB_ADMIN`, `SYSTEM_ADMIN`) | `idx_users_role`, `idx_users_department` |
| 6 | `resources` | `id` (`AUTO_INCREMENT`) | `fk_resources_lab_admin`: `managed_by_lab_admin_id` -> `users(id)` (`ON DELETE SET NULL ON UPDATE CASCADE`) | `chk_resources_type` (4 types), `chk_resources_status` (4 statuses), `chk_resources_capacity` (`capacity IS NULL OR capacity >= 0`) | `idx_resources_name`, `idx_resources_type`, `idx_resources_faculty_dept`, `idx_resources_location`, `idx_resources_status`, `idx_resources_category`, `idx_resources_lab_admin` |
| 7 | `laboratories` | `resource_id` | `fk_laboratories_resource`: `resource_id` -> `resources(id)` (`ON DELETE CASCADE ON UPDATE CASCADE`) | `chk_laboratories_workstations` (`available_workstations IS NULL OR available_workstations >= 0`) | Primary |
| 8 | `computer_workstations` | `resource_id` | `fk_workstations_resource`: `resource_id` -> `resources(id)` (`ON DELETE CASCADE ON UPDATE CASCADE`) | — | Primary |
| 9 | `scientific_equipment` | `resource_id` | `fk_equipment_resource`: `resource_id` -> `resources(id)` (`ON DELETE CASCADE ON UPDATE CASCADE`) | — | Primary |
| 10 | `meeting_rooms` | `resource_id` | `fk_meeting_rooms_resource`: `resource_id` -> `resources(id)` (`ON DELETE CASCADE ON UPDATE CASCADE`) | `chk_meeting_rooms_seating` (`seating_capacity IS NULL OR seating_capacity >= 0`) | Primary |
| 11 | `reservations` | `id` (`AUTO_INCREMENT`) | `fk_reservations_user` (`user_id` -> `users(id)` `CASCADE`), `fk_reservations_resource` (`resource_id` -> `resources(id)` `CASCADE`), `fk_reservations_approved_by` (`approved_by` -> `users(id)` `SET NULL`) | `chk_reservations_time` (`end_time > start_time`), `chk_reservations_status` (5 statuses) | `idx_reservations_slot (resource_id, reservation_date, status, start_time, end_time)`, `idx_reservations_user (user_id, reservation_date)`, `idx_reservations_status` |
| 12 | `maintenance_schedules` | `id` (`AUTO_INCREMENT`) | `fk_maintenance_resource` (`resource_id` -> `resources(id)` `CASCADE`), `fk_maintenance_scheduled_by` (`scheduled_by` -> `users(id)` `SET NULL`) | `chk_maintenance_time` (`end_time > start_time`), `chk_maintenance_status` (`SCHEDULED`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`) | `idx_maintenance_slot (resource_id, maintenance_date, status, start_time, end_time)` |
| 13 | `reservation_approval_history` | `id` (`AUTO_INCREMENT`) | `fk_history_reservation` (`reservation_id` -> `reservations(id)` `CASCADE`), `fk_history_action_by` (`action_by` -> `users(id)` `SET NULL`) | — | `idx_history_reservation (reservation_id, action_at)` |

---

## 6. Security & Concurrency Architecture

### 6.1 Authentication, Sessions & RBAC (`AuthFilter`)
- **Session Configuration (`WEB-INF/web.xml`)**: 30-minute idle timeout (`<session-timeout>30</session-timeout>`), cookie-only session tracking (`<tracking-mode>COOKIE</tracking-mode>`), and `<http-only>true</http-only>` to block JavaScript `document.cookie` theft.
- **Session Attributes**: On successful login (`LoginServlet`), `HttpSession` stores `loggedUser` (`User`) and `userRole` (`String`). `LogoutServlet` invalidates the session and redirects to `/login?logout=true`.
- **Central Filter (`AuthFilter` on `/*`)**:
  1. Forces `UTF-8` request/response encoding.
  2. Allows public paths (`isPublicPath`): `/`, `/index.jsp`, `/login`, `/register`, `/css/*`, `/js/*`, `/uploads/*`.
  3. Redirects unauthenticated requests to `/login`.
  4. **Live DB Re-verification**: Re-loads the user via `UserDAO.findById(...)` on each protected request. If deleted or marked `blocked = 1`, immediately invalidates the session and redirects to `/login?error=...`. If an admin updated the user's role/profile, synchronizes `loggedUser` and `userRole` in session.
  5. **Strict Role Enforcement (`isAuthorized`)**: Returns HTTP `403 Forbidden` whenever a user attempts to reach a route outside their role permissions.
- **Privilege Escalation Prevention**: `RegisterServlet` validates self-registration roles strictly with `ValidationUtil.isValidSelfRegisterRole(role)`, permitting only `STUDENT` and `FACULTY`. `AdminUsersServlet` blocks a System Admin from deleting, blocking, or demoting their own account.
- **Fine-Grained Ownership & Scope Checks (`ControllerHelper`)**:
  - `isStudentAllowedToAccess(user, resource)` ensures `STUDENT` users cannot view or book resources where `!studentAccessible` or `availabilityStatus == INACTIVE`.
  - `canManageResource(user, resource)` ensures `LAB_ADMIN` users can only edit, delete, change status, view history, manage maintenance, or approve/reject reservations for resources assigned to `managedByLabAdminId == user.id` or matching their `department`, whereas `SYSTEM_ADMIN` has global access.

### 6.2 Cryptographic, Injection, XSS & Upload Controls

| Threat Vector | Mitigation Implemented | Exact Implementation |
| :--- | :--- | :--- |
| **Password Exposure / Rainbow Tables** | `PBKDF2WithHmacSHA256`, 16-byte random salt per user, 65,536 iterations, 256-bit derived key, constant-time `MessageDigest.isEqual` | `PasswordUtil.hashPassword`, `PasswordUtil.verifyPassword` (`pbkdf2:65536:<base64Salt>:<base64Hash>`) |
| **SQL Injection** | 100% parameterized JDBC `PreparedStatement` queries across every DAO (zero `Statement.execute*` string concatenation) | `UserDAO`, `ResourceDAO`, `ReservationDAO`, `MaintenanceDAO`, `AdminConfigDAO` (enforced by `RoleBasedAccessControlTest.allDaoSourceFilesUsePreparedStatementExclusively`) |
| **Cross-Site Scripting (XSS)** | Escapes `&`, `<`, `>`, `"`, `'` on all user-controlled values rendered in JSP views | `ValidationUtil.escapeHtml(String)` across all 20 JSPs |
| **Malicious / Oversized File Uploads** | `@MultipartConfig(maxFileSize = 5242880, maxRequestSize = 6291456)` + server-side size check (`MAX_IMAGE_SIZE_BYTES = 5MB`), whitelist extensions (`.jpg`, `.jpeg`, `.png`, `.gif`, `.webp`), MIME check, binary magic-byte header verification (JPEG/PNG/GIF/WebP), safe `UUID` renaming | `ImageUploadUtil.validateImageBytes`, `ImageUploadUtil.validateAndSave`, `AddResourceServlet`, `EditResourceServlet` |
| **Path Traversal on Uploaded Images** | Rejects `..`, `/`, `\` and enforces `resolved.startsWith(baseUploadDir)` | `ImageUploadUtil.resolveSafeUploadPath`, `UploadedImageServlet` |

### 6.3 Reservation State Machine

```mermaid
stateDiagram-v2
    [*] --> PENDING_APPROVAL : User submits (createReservationAtomic)
    PENDING_APPROVAL --> APPROVED : Lab/System Admin approves (approveReservationAtomic)
    PENDING_APPROVAL --> REJECTED : Lab/System Admin rejects with mandatory reason
    PENDING_APPROVAL --> CANCELLED : Owner (before start) or Admin cancels
    APPROVED --> COMPLETED : Lab/System Admin marks completed
    APPROVED --> CANCELLED : Owner (before start) or Admin cancels (slot freed)
    REJECTED --> [*]
    CANCELLED --> [*]
    COMPLETED --> [*]
```

### 6.4 Two-Layer Concurrency & Transaction Integrity (`ReservationDAO`)

To prevent double bookings under simultaneous multi-user requests, `ReservationDAO.createReservationAtomic` and `approveReservationAtomic` combine **two complementary locking layers** inside an explicit ACID transaction:

1. **In-JVM Per-Resource Lock (`RESOURCE_LOCKS`)**: A static `ConcurrentHashMap<Integer, Object>` keyed by `resourceId` serializes competing threads targeting the same resource inside the servlet container without blocking unrelated resources.
2. **Database Row-Level Lock (`FOR UPDATE`)**: Inside `conn.setAutoCommit(false)`, executing `SELECT id, availability_status, operating_hours FROM resources WHERE id = ? FOR UPDATE` locks the parent resource row in InnoDB, serializing competing connections even across multiple Tomcat nodes or external DB clients.
3. **Interval Overlap Formula**: Two intervals `[startA, endA)` and `[startB, endB)` overlap if and only if `start_time < new_end AND end_time > new_start`. Adjacent back-to-back slots (e.g., `10:00–11:00` and `11:00–12:00`) do **not** overlap and are allowed cleanly.
4. **Atomic Audit & Rollback**: Both the `reservations` insert/update and the `reservation_approval_history` insert execute within the same transaction. Any validation error, conflict, or `SQLException` triggers `conn.rollback()` before restoring `autoCommit` and closing the connection.

```mermaid
sequenceDiagram
    participant T1 as Thread A (Student 1)
    participant T2 as Thread B (Student 2)
    participant DAO as ReservationDAO
    participant DB as MySQL InnoDB (campus_lab_db)

    par Simultaneous requests for Resource #1 (10:00-12:00)
        T1->>DAO: createReservationAtomic(resA)
        T2->>DAO: createReservationAtomic(resB)
    end

    DAO->>DAO: Acquire RESOURCE_LOCKS[1] (T1 wins, T2 blocks)
    DAO->>DB: setAutoCommit(false)
    DAO->>DB: SELECT id, availability_status, operating_hours FROM resources WHERE id=1 FOR UPDATE
    DB-->>DAO: AVAILABLE, 08:00-20:00 (row locked)
    DAO->>DB: Check maintenance_schedules overlap (SCHEDULED/IN_PROGRESS)
    DB-->>DAO: 0 conflicts
    DAO->>DB: Check reservations overlap (PENDING_APPROVAL/APPROVED, start_time < 12:00 AND end_time > 10:00)
    DB-->>DAO: 0 conflicts
    DAO->>DB: INSERT INTO reservations (status='PENDING_APPROVAL')
    DAO->>DB: INSERT INTO reservation_approval_history (new_status='PENDING_APPROVAL')
    DAO->>DB: COMMIT
    DAO-->>T1: Returns generated reservation ID (Success)
    DAO->>DAO: Release RESOURCE_LOCKS[1]

    DAO->>DAO: T2 acquires RESOURCE_LOCKS[1]
    DAO->>DB: setAutoCommit(false) + SELECT ... FROM resources WHERE id=1 FOR UPDATE
    DAO->>DB: Check reservations overlap (finds T1's committed row!)
    DB-->>DAO: count = 1 (CONFLICT)
    DAO->>DB: ROLLBACK
    DAO-->>T2: Throws IllegalStateException("Time slot overlaps with an existing reservation.")
```

---

## 7. Complete URL Route Reference & Role Access Matrix

All **26 `@WebServlet` controllers** and static/public routes enforced by `AuthFilter`:

| URL Pattern | Servlet Class | HTTP Methods | Allowed Roles | View / Redirect Target |
| :--- | :--- | :--- | :--- | :--- |
| `/`, `/index.jsp` | Welcome file | `GET` | Public | `index.jsp` (redirects to `/home` if logged in) |
| `/login` | `LoginServlet` | `GET`, `POST` | Public | `/views/login.jsp` -> redirect `/home` |
| `/register` | `RegisterServlet` | `GET`, `POST` | Public | `/views/register.jsp` -> redirect `/login?registered=true` |
| `/uploads/*` | `UploadedImageServlet` | `GET` | Public | Streams validated image bytes (400/404 on invalid/missing) |
| `/logout` | `LogoutServlet` | `GET`, `POST` | Any authenticated | Invalidates session -> redirect `/login?logout=true` |
| `/home` | `HomeServlet` | `GET` | Any authenticated | Redirects by role to `/student/home`, `/faculty/home`, `/lab-admin/home`, or `/admin/home` |
| `/profile` | `ProfileServlet` | `GET`, `POST` | Any authenticated | `/views/profile.jsp` |
| `/student/home` | `StudentHomeServlet` | `GET` | `STUDENT` | `/views/student-home.jsp` |
| `/faculty/home` | `FacultyHomeServlet` | `GET` | `FACULTY` | `/views/faculty-home.jsp` |
| `/lab-admin/home` | `LabAdminHomeServlet` | `GET` | `LAB_ADMIN` | `/views/lab-admin-home.jsp` |
| `/admin/home` | `SystemAdminHomeServlet` | `GET` | `SYSTEM_ADMIN` | `/views/admin-home.jsp` |
| `/resources` | `ResourceListServlet` | `GET` | Any authenticated | `/views/resources.jsp` (Student auth auto-applied) |
| `/resources/detail` | `ResourceDetailServlet` | `GET` | Any authenticated | `/views/resource-detail.jsp` (403 if student accesses restricted/inactive) |
| `/resources/add` | `AddResourceServlet` | `GET`, `POST` | `LAB_ADMIN`, `SYSTEM_ADMIN` | `/views/add-resource.jsp` -> redirect `/resources` |
| `/resources/edit` | `EditResourceServlet` | `GET`, `POST` | `LAB_ADMIN` (scope), `SYSTEM_ADMIN` | `/views/edit-resource.jsp` -> redirect `/resources` |
| `/resources/delete` | `DeleteResourceServlet` | `POST` | `LAB_ADMIN` (scope), `SYSTEM_ADMIN` | Redirect `/resources` |
| `/resources/status` | `ResourceStatusServlet` | `POST` | `LAB_ADMIN` (scope), `SYSTEM_ADMIN` | Redirect `/resources` |
| `/resources/history` | `ResourceHistoryServlet` | `GET` | `LAB_ADMIN` (scope), `SYSTEM_ADMIN` | `/views/resource-history.jsp` |
| `/reservations/create` | `CreateReservationServlet` | `POST` | Any authenticated | Redirect `/reservations/my?success=submitted` or `/resources/detail?id=...&error=...` |
| `/reservations/my` | `MyReservationsServlet` | `GET` | Any authenticated | `/views/my-reservations.jsp` |
| `/reservations/cancel` | `CancelReservationServlet` | `POST` | Owner (pre-start) or Admin | Redirect `/reservations/my` (403 on non-owner) |
| `/reservations/manage` | `ManageReservationsServlet` | `GET` | `LAB_ADMIN` (scope), `SYSTEM_ADMIN` | `/views/manage-reservations.jsp` |
| `/reservations/action` | `ReservationActionServlet` | `POST` | `LAB_ADMIN` (scope), `SYSTEM_ADMIN` | Redirect `/reservations/manage` |
| `/maintenance` | `MaintenanceServlet` | `GET`, `POST` | `LAB_ADMIN` (scope), `SYSTEM_ADMIN` | `/views/maintenance.jsp` |
| `/admin/users` | `AdminUsersServlet` | `GET`, `POST` | `SYSTEM_ADMIN` | `/views/admin-users.jsp` |
| `/admin/users/edit` | `EditUserServlet` | `GET`, `POST` | `SYSTEM_ADMIN` | `/views/edit-user.jsp` -> redirect `/admin/users` |
| `/admin/settings` | `AdminSettingsServlet` | `GET`, `POST` | `SYSTEM_ADMIN` | `/views/admin-settings.jsp` |

---

## 8. Testing Strategy, Coverage Report & Deployment Guide

### 8.1 Offline Transactional Test Infrastructure (`InMemoryLabJdbcDriver`)
To ensure all DAO, concurrency, and rollback tests execute deterministically without requiring an external MySQL daemon or downloaded H2 JAR, `src/test/java/com/campus/labreservation/testutil/InMemoryLabJdbcDriver.java` implements a thread-safe, transactional in-memory JDBC Driver (`jdbc:inmem-lab:`). Combined with `DBConnection.configure(...)`, it supports:
- Full schema tables mirroring `campus_lab_db.sql` (including unique constraints and cascading deletes).
- `conn.setAutoCommit(false)`, `commit()`, and full snapshot `rollback()`.
- Row-level locking semantics (`FOR UPDATE`) for multi-threaded concurrency tests.
- Deterministic one-shot SQL fault injection to prove atomic rollback when a failure occurs mid-transaction.

### 8.2 JUnit 5 Test Suite Coverage (6 Suites, 38 `@Test` Methods)

| Test Suite (`com.campus.labreservation`) | `@Test` Count | Test Methods & Verified SE432 Requirements |
| :--- | :---: | :--- |
| `FactoryMethodTest` | 6 | `getFactoryResolvesAllFourConcreteFactories`, `getFactoryRejectsNullBlankOrUnsupportedType`, `laboratoryFactoryCreatesLaboratoryResourceWithAllFields`, `computerWorkstationFactoryCreatesWorkstationResourceWithAllFields`, `scientificEquipmentFactoryCreatesEquipmentResourceWithAllFields`, `meetingRoomFactoryCreatesMeetingRoomResourceWithAllFields` |
| `SearchStrategyTest` | 12 | `searchByNameStrategyMatchesCaseInsensitively`, `searchByTypeStrategyFiltersExactType`, `searchByFacultyAndDepartmentStrategyFiltersBothOrEither`, `searchByLocationStrategyMatchesSubstring`, `searchByAvailabilityStrategyFiltersByStatus`, `searchByDateTimeStrategyRespectsOperatingHoursStatusAndConflicts`, `searchByDateTimeStrategyReturnsEmptyWhenEndNotAfterStart`, `searchByCapacityStrategyChecksBaseAndSubtypeCapacities`, `searchByEquipmentSpecsStrategySearchesSubtypeSpecsAndDescription`, `searchByCategoryStrategyFiltersByCategory`, `combinedMultiCriteriaSearchAppliesAllRelevantStrategies`, `studentRoleAuthorizationHidesRestrictedAndInactiveResources` |
| `SecurityAndValidationTest` | 6 | `passwordHashingUsesUniqueSaltsAndVerifiesCorrectly`, `seededDemoAccountHashesMatchPassword123Bang`, `validationUtilChecksEmailsUniversityIdsRolesTimesAndEscapesHtml`, `imageUploadRejectsOversizedFilesOver5MB`, `imageUploadRejectsInvalidExtensionContentTypeAndSpoofedMagicBytes`, `imageUploadSavesValidPartWithUuidAndPreventsPathTraversal` |
| `UserAndAdminConfigDAOTest` | 3 | `registrationLoginDuplicateChecksAndPasswordVerification`, `profileUpdateBlockUnblockRoleChangeAndDelete`, `adminConfigManagesFacultiesDepartmentsCategoriesAndSettings` |
| `ReservationWorkflowAndConcurrencyTest` | 6 | `resourceDaoPersistsAndReconstructsAllFourSubtypesViaFactory`, `fullReservationLifecycleApprovalCompletionRejectionAndCancellation`, `preventsOverlappingReservationsMaintenanceConflictsAndOutOfHoursBookings`, `preventsApprovingOverlappingReservation`, `simultaneousConcurrentReservationRequestsAllowExactlyOneWinner` *(12 threads via `ExecutorService` + `CountDownLatch` asserting exactly 1 winner & 11 conflicts)*, `databaseTransactionIntegrityRollsBackAtomicallyOnFailure` |
| `RoleBasedAccessControlTest` | 5 | `publicRoutesBypassAuthenticationWhileProtectedRoutesRedirectToLogin`, `roleRouteMatrixEnforcedStrictlyAcrossAllFourRoles`, `blockedUserSessionIsInvalidatedImmediatelyOnNextRequest`, `studentAuthorizationAndLabAdminScopeHelpersEnforceBoundaries`, `allDaoSourceFilesUsePreparedStatementExclusively` |

### 8.3 Setup, Build & Deployment Guide

#### Prerequisites
- **JDK 8** (or JDK 11+ targeting Java 8) with `JAVA_HOME` configured
- **MySQL 8.x** (or MariaDB 10.4+)
- **Apache Tomcat 9.x** (Servlet 4.0 / `javax.servlet` namespace)

#### Step 1: Import the Database Schema & Seed Data
```bash
mysql -u root -p < campus_lab_db.sql
```
This creates database `campus_lab_db`, all 13 tables with constraints/indexes, sample faculties/departments/categories/settings, 6 resources spanning all 4 types, sample maintenance schedules, sample reservations, approval history, and 4 seeded demo accounts.

#### Step 2: Configure Database Credentials (Optional)
Defaults in `DBConnection.java`:
- **URL**: `jdbc:mysql://localhost:3306/campus_lab_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true`
- **User**: `root`
- **Password**: *(empty string)*

Override without editing code via JVM system properties or environment variables: `DB_URL`, `DB_USER`, `DB_PASSWORD`, `DB_DRIVER`. Upload directory defaults to `<webapp-or-temp>/uploads` and can be overridden via `LAB_UPLOAD_DIR`.

#### Step 3: Compile, Run All 38 JUnit 5 Tests & Package WAR
```powershell
.\mvnw.cmd clean test package
```
Output artifact: `target/event-system-1.0-SNAPSHOT.war`.

#### Step 4: Deploy to Apache Tomcat 9
1. Copy `target/event-system-1.0-SNAPSHOT.war` into `<TOMCAT_HOME>/webapps/` (optionally rename to `lab-reservation.war` or `ROOT.war`).
2. Start Tomcat (`bin/startup.bat` or `bin/startup.sh`).
3. Open `http://localhost:8080/event-system-1.0-SNAPSHOT/` (or `http://localhost:8080/` if deployed as `ROOT.war`).

#### Seeded Demo Accounts (All use Password: `Password123!`)

| Role | Email | University ID | Password | Seeded Scope |
| :--- | :--- | :--- | :--- | :--- |
| **Student** | `student@uni.edu` | `STU-2026-001` | `Password123!` | Faculty of Computing & IT / Software Engineering |
| **Faculty** | `faculty@uni.edu` | `FAC-2026-001` | `Password123!` | Faculty of Engineering / Electrical Engineering |
| **Lab Admin** | `labadmin@uni.edu` | `LAB-2026-001` | `Password123!` | Faculty of Computing & IT / Software Engineering (manages seeded resources #1–#6) |
| **System Admin** | `admin@uni.edu` | `ADM-2026-001` | `Password123!` | Full system-wide access |
