# SE432 Project Interview & Defense Preparation Guide

**Project:** University Laboratory, Equipment & Specialized Facilities Reservation System  
**Course:** SE432 – Software Engineering for Web Applications  
**Package Root:** `com.campus.labreservation`  
**Database Schema:** `campus_lab_db.sql` (`campus_lab_db`)

This guide contains **60 defense-ready questions and answers** grounded directly in our codebase, SQL schema, JSP views, and JUnit 5 test suite. Every answer gives a concise **Direct Answer**, exact **Where in Our Code** references, and (where relevant) **Likely Professor Follow-Ups / "What If?" Probes**.

---

## Table of Contents

1. [Project Overview, MVC Architecture & Tech Stack (Q1–Q6)](#1-project-overview-mvc-architecture--tech-stack-q1q6)
2. [Design Pattern 1 — Factory Method Pattern (Q7–Q12)](#2-design-pattern-1--factory-method-pattern-q7q12)
3. [Design Pattern 2 — Strategy Pattern (Q13–Q19)](#3-design-pattern-2--strategy-pattern-q13q19)
4. [Concurrency, Race Conditions & Database Transactions (Q20–Q29)](#4-concurrency-race-conditions--database-transactions-q20q29)
5. [Database Design & SQL (Q30–Q36)](#5-database-design--sql-q30q36)
6. [Authentication, Sessions & Role-Based Access Control (Q37–Q43)](#6-authentication-sessions--role-based-access-control-q37q43)
7. [Security & Input Validation (Q44–Q49)](#7-security--input-validation-q44q49)
8. [Functional Workflows & Business Rules (Q50–Q54)](#8-functional-workflows--business-rules-q50q54)
9. [Frontend — JSP, CSS & JavaScript (Q55–Q57)](#9-frontend--jsp-css--javascript-q55q57)
10. [Automated Testing & Live Demo Walkthrough (Q58–Q60)](#10-automated-testing--live-demo-walkthrough-q58q60)

---

## 1. Project Overview, MVC Architecture & Tech Stack (Q1–Q6)

### Q1. Give a 30-second overview of what this system does and the problem it solves.
- **Direct Answer:** It is a role-based web application for managing and reserving shared university facilities—specifically **Laboratories**, **Computer Workstations**, **Scientific Equipment**, and **Meeting Rooms**. It replaces manual/email booking with multi-criteria search, structured approval workflows (`PENDING_APPROVAL` → `APPROVED` / `REJECTED` / `CANCELLED` / `COMPLETED`), maintenance window scheduling, full audit history, and strict transactional concurrency control so two users can never double-book the same resource slot.
- **Where in Our Code:** `campus_lab_db.sql` (13 relational tables + seed data), `src/main/java/com/campus/labreservation/` (Model, Factory, Strategy, DAO, Filter, Controller, Util packages), `src/main/webapp/views/` (18 JSP views + `includes/navbar.jsp`), and `src/test/java/com/campus/labreservation/` (6 JUnit 5 suites + `InMemoryLabJdbcDriver`).

### Q2. Why did you organize the project using Java Servlets, JSP, and JDBC in an MVC architecture instead of putting SQL directly in JSPs?
- **Direct Answer:** Separating **Model** (`model/`, `dao/`), **View** (`src/main/webapp/views/*.jsp`), and **Controller** (`controller/*Servlet.java`, `filter/AuthFilter.java`) enforces single responsibility, makes business logic unit-testable without a Servlet container, prevents SQL/security logic from leaking into presentation files, and allows the Factory Method and Strategy patterns to live cleanly in pure Java classes independent of HTTP.
- **Where in Our Code:**
  - **Model & Persistence:** `com.campus.labreservation.model.*`, `com.campus.labreservation.dao.*`
  - **Patterns & Utilities:** `com.campus.labreservation.factory.*`, `com.campus.labreservation.strategy.*`, `com.campus.labreservation.util.*`
  - **Controllers & Filter:** `com.campus.labreservation.filter.AuthFilter`, `com.campus.labreservation.controller.*` (26 `@WebServlet` classes + `ControllerHelper`)
  - **Views:** `src/main/webapp/index.jsp`, `src/main/webapp/views/*.jsp`, `src/main/webapp/views/includes/navbar.jsp`
- **Likely Professor Follow-Up:** *"If a JSP still has `<% ... %>` scriptlets, is it really MVC?"*  
  **Answer:** Yes—our JSPs only read request/session attributes prepared by Servlets and render HTML (escaping every dynamic string with `ValidationUtil.escapeHtml(...)`). Zero SQL queries, zero DAO calls, and zero state-mutating business rules exist in any JSP.

### Q3. Trace the complete lifecycle of an HTTP request in this application (for example, submitting a reservation).
- **Direct Answer:**
  1. Browser submits `POST /reservations/create` from `views/resource-detail.jsp` (first checked by `initTimeRangeValidation()` in `js/app.js`).
  2. `AuthFilter` (`@WebFilter("/*")`) intercepts the request, sets UTF-8 encoding, verifies the `HttpSession` contains `loggedUser`/`userRole`, re-checks the user's live `blocked` status in `UserDAO`, and confirms route authorization.
  3. `CreateReservationServlet.doPost` validates parameters (`resourceId`, date not in past, `startTime < endTime`, non-blank `purpose`), fetches the `Resource`, enforces `ControllerHelper.isStudentAllowedToAccess(...)`, and constructs a `Reservation`.
  4. `ReservationDAO.createReservationAtomic(reservation)` acquires the per-resource lock, opens a transaction (`setAutoCommit(false)`), locks the resource row (`FOR UPDATE`), checks status, operating hours, maintenance conflicts, and reservation overlaps, inserts the reservation + initial `reservation_approval_history` row, and commits.
  5. Servlet uses the **Post-Redirect-Get (PRG)** pattern, redirecting to `/reservations/my?success=submitted` (or back to `/resources/detail?id=...&error=...` on conflict), which triggers `MyReservationsServlet` → `/views/my-reservations.jsp`.
- **Where in Our Code:** `src/main/java/com/campus/labreservation/filter/AuthFilter.java`, `controller/CreateReservationServlet.java`, `dao/ReservationDAO.java`, `controller/MyReservationsServlet.java`, `src/main/webapp/views/resource-detail.jsp`.
- **Likely Professor Follow-Up:** *"Why redirect after `POST` instead of forwarding?"*  
  **Answer:** Post-Redirect-Get (PRG) prevents accidental duplicate form submissions if the user hits browser Refresh (`F5`).

### Q4. Why use a central `AuthFilter` (`@WebFilter("/*")`) instead of putting authentication checks inside each Servlet?
- **Direct Answer:** Centralizing authentication and route-level RBAC in a Servlet `Filter` implements the **fail-closed** principle: any newly added Servlet is protected by default unless explicitly whitelisted in `AuthFilter.isPublicPath(path)`. It eliminates duplicated session-check boilerplate across 26 servlets and guarantees that blocked-account checks and UTF-8 character encoding run consistently on every request.
- **Where in Our Code:** `src/main/java/com/campus/labreservation/filter/AuthFilter.java` (`doFilter`, `isPublicPath`, `isAuthorized`, `refreshUserIfAvailable`).
- **Likely Professor Follow-Up:** *"Do Servlets still check authorization, or do they blindly trust `AuthFilter`?"*  
  **Answer:** We use **defense in depth**: `AuthFilter` enforces coarse route-level RBAC (`/admin/*`, `/lab-admin/*`, `/resources/add`, etc.), while Servlets enforce fine-grained object-level authorization—such as `ControllerHelper.canManageResource(loggedUser, resource)` for Lab Admin department/assignment scope, `ControllerHelper.isStudentAllowedToAccess(loggedUser, resource)` for restricted resources, and owner checks in `ReservationDAO.cancelReservation`.

### Q5. What is the role of `ControllerHelper`, and why keep it separate from Servlets and DAOs?
- **Direct Answer:** `ControllerHelper` centralizes cross-cutting web-layer helpers—extracting `loggedUser`/`userRole` from `HttpSession`, enforcing fine-grained authorization (`canManageResource`, `isStudentAllowedToAccess`), resolving the image upload directory (`resolveUploadDir`), URL-encoding redirect query parameters (`encodeParam`), and trimming request parameters (`trimParam`). Keeping it separate avoids duplicating logic across 26 servlets while keeping `HttpServletRequest`/`ServletContext` dependencies completely out of the DAO and Model layers.
- **Where in Our Code:** `src/main/java/com/campus/labreservation/controller/ControllerHelper.java`.

### Q6. Explain `pom.xml` and `web.xml`—specifically why `javax.servlet-api` has `<scope>provided</scope>` and why `web.xml` is still included when using `@WebServlet`.
- **Direct Answer:**
  - Our project compiles for **Java 8** (`1.8`) and packages as a **WAR** (`<packaging>war</packaging>`).
  - `javax.servlet-api:4.0.1` has `<scope>provided</scope>` because the Servlet container (e.g., Apache Tomcat 9) supplies its own Servlet API implementation at runtime; bundling it inside `WEB-INF/lib` would cause classloader conflicts.
  - `mysql-connector-j:8.3.0` is a compile/runtime dependency bundled in the WAR; `junit-jupiter-api` and `junit-jupiter-engine` (`5.10.2`) have `<scope>test</scope>` and are executed by `maven-surefire-plugin:3.2.5`.
  - Although routes use Servlet 4.0 annotations (`@WebServlet`, `@WebFilter`, `@MultipartConfig`), `src/main/webapp/WEB-INF/web.xml` declares deployment-wide settings: welcome file (`index.jsp`) and secure session config (`<session-timeout>30</session-timeout>`, `<http-only>true</http-only>`, `<tracking-mode>COOKIE</tracking-mode>`).
- **Where in Our Code:** `pom.xml`, `src/main/webapp/WEB-INF/web.xml`.

---

## 2. Design Pattern 1 — Factory Method Pattern (Q7–Q12)

### Q7. Why did you implement the Factory Method Pattern instead of instantiating subclasses with `if/else` inside Servlets or using a Simple Factory?
- **Direct Answer:** Creating a `Resource` involves both shared fields (name, faculty, department, capacity, operating hours, image path, `studentAccessible`) and type-specific parsing/initialization for four distinct subclasses (`LaboratoryResource`, `ComputerWorkstationResource`, `ScientificEquipmentResource`, `MeetingRoomResource`). The **Factory Method Pattern** defines an abstract creator (`ResourceFactory`) with the factory method `createResource(Map<String, String> params)` and delegates concrete instantiation to dedicated subclasses (`LaboratoryFactory`, `ComputerWorkstationFactory`, `ScientificEquipmentFactory`, `MeetingRoomFactory`). Clients (`AddResourceServlet`, `EditResourceServlet`, `ResourceDAO`) program strictly to the abstract `ResourceFactory` and `Resource` types, satisfying the **Single Responsibility Principle** and **Open/Closed Principle**.
- **Where in Our Code:** `src/main/java/com/campus/labreservation/factory/ResourceFactory.java`, `LaboratoryFactory.java`, `ComputerWorkstationFactory.java`, `ScientificEquipmentFactory.java`, `MeetingRoomFactory.java`.

### Q8. Walk through the exact Factory Method class hierarchy in our codebase.
- **Direct Answer:**
  - **Abstract Product:** `Resource` (`model/Resource.java`) — holds all 15 common fields plus abstract methods `getSpecificSummary()` and `getSpecsSearchText()`, and overridable `getEffectiveCapacity()`.
  - **Concrete Products:** `LaboratoryResource`, `ComputerWorkstationResource`, `ScientificEquipmentResource`, `MeetingRoomResource`.
  - **Abstract Creator:** `ResourceFactory` (`factory/ResourceFactory.java`) — declares `public abstract Resource createResource(Map<String, String> params)`, provides shared `populateCommonFields(Resource, Map<String, String>)`, and provides static lookup helpers `getFactory(String resourceType)` and `create(String resourceType, Map<String, String>)`.
  - **Concrete Creators:** `LaboratoryFactory`, `ComputerWorkstationFactory`, `ScientificEquipmentFactory`, `MeetingRoomFactory`.
- **Where in Our Code:** `model/Resource.java` + 4 subclasses; `factory/ResourceFactory.java` + 4 concrete factories; tested in `src/test/java/com/campus/labreservation/FactoryMethodTest.java`.

### Q9. How does `ResourceFactory` avoid duplicating common-field parsing across all four concrete factories?
- **Direct Answer:** `ResourceFactory` provides `protected void populateCommonFields(Resource r, Map<String, String> params)` along with protected helpers `getTrimmed(params, key)` and `parseIntOrNull(params, key)`. Each concrete factory instantiates its concrete subclass, calls `populateCommonFields(...)`, forces the canonical `resourceType` constant, and then parses only its own type-specific attributes (e.g., `labNumber`, `labSupervisor`, `availableWorkstations`, `supportedActivities` in `LaboratoryFactory`).
- **Where in Our Code:** `factory/ResourceFactory.java` (`populateCommonFields`), `factory/LaboratoryFactory.java` (`createResource`).
- **Likely Professor Follow-Up:** *"What happens with the `studentAccessible` HTML checkbox when unchecked?"*  
  **Answer:** Unchecked HTML checkboxes are omitted from HTTP POST requests. Inside `AddResourceServlet.collectResourceParams(req)` (also reused by `EditResourceServlet`), we explicitly put `"false"` when `req.getParameter("studentAccessible") == null`, preventing `populateCommonFields` from falling back to its default `true`.

### Q10. Where is `ResourceFactory` used besides `AddResourceServlet` and `EditResourceServlet`?
- **Direct Answer:** It is ALSO used in the persistence layer! In `ResourceDAO.mapRowViaFactory(ResultSet rs)`, every `SELECT` query `LEFT JOIN`s `resources` with all four subtype tables (`laboratories`, `computer_workstations`, `scientific_equipment`, `meeting_rooms`), builds a parameter map from the `ResultSet` columns, and calls `ResourceFactory.getFactory(resourceType).createResource(params)` (then attaches `createdAt`). This guarantees that both HTTP form submissions and database reads construct concrete `Resource` subclasses through the exact same Factory Method pipeline.
- **Where in Our Code:** `dao/ResourceDAO.java` (`BASE_SELECT`, `mapRowViaFactory`), `controller/AddResourceServlet.java`, `controller/EditResourceServlet.java`.

### Q11. "What if the university adds a 5th resource type, such as `3D_PRINTER`?" Walk through every change needed.
- **Direct Answer:**
  1. **Model:** Add `TYPE_3D_PRINTER` constant to `Resource`, create `ThreeDPrinterResource extends Resource` implementing `getSpecificSummary()` and `getSpecsSearchText()`.
  2. **Factory:** Create `ThreeDPrinterFactory extends ResourceFactory` and register one `case` in `ResourceFactory.getFactory(String)`.
  3. **Database & DAO:** Add `three_d_printers` subtype table (FK `resource_id -> resources.id ON DELETE CASCADE`), update `chk_resources_type`, add a `LEFT JOIN` + subtype branch in `ResourceDAO`.
  4. **UI:** Add a `<div data-type-section="3D_PRINTER">` section in `add-resource.jsp`/`edit-resource.jsp`—`js/app.js`'s `initResourceTypeToggle()` automatically handles showing/enabling it with zero JS changes!
  5. **Search:** All 9 existing `ResourceSearchStrategy` classes—including `SearchByEquipmentSpecsStrategy` (via `getSpecsSearchText()`)—automatically support the new type with **zero changes**!
- **Where in Our Code:** `factory/ResourceFactory.java`, `strategy/SearchByEquipmentSpecsStrategy.java`, `src/main/webapp/js/app.js` (`initResourceTypeToggle`).

### Q12. How do `getSpecificSummary()`, `getSpecsSearchText()`, and `getEffectiveCapacity()` demonstrate polymorphism?
- **Direct Answer:** Every concrete `Resource` subclass overrides `getSpecificSummary()` (for human-readable cards/tables in JSPs) and `getSpecsSearchText()` (aggregating hardware, software, model, serial number, activities, or room facilities for `SearchByEquipmentSpecsStrategy`). In addition, `LaboratoryResource` overrides `getEffectiveCapacity()` to consider `Math.max(capacity, availableWorkstations)` and `MeetingRoomResource` overrides it to consider `seatingCapacity`. Callers (`SearchByCapacityStrategy`, `SearchByEquipmentSpecsStrategy`, `resources.jsp`) invoke these polymorphic methods on `Resource` without `instanceof` branching.
- **Where in Our Code:** `model/Resource.java`, `model/LaboratoryResource.java`, `model/ComputerWorkstationResource.java`, `model/ScientificEquipmentResource.java`, `model/MeetingRoomResource.java`.

---

## 3. Design Pattern 2 — Strategy Pattern (Q13–Q19)

### Q13. Why use the Strategy Pattern for resource searching and filtering instead of a single method with nested `if` blocks or dynamic SQL string building?
- **Direct Answer:** Each search criterion (name, type, faculty/department, location, availability, date/time slot, capacity, equipment specs, category) encapsulates its own independent matching algorithm behind a single interface: `ResourceSearchStrategy.filter(List<Resource> resources, ResourceSearchCriteria criteria)`. This makes each filter independently unit-testable, interchangeable at runtime, composable in any combination via `ResourceSearchContext`, and immune to fragile dynamic SQL concatenation bugs.
- **Where in Our Code:** `strategy/ResourceSearchStrategy.java`, `strategy/ResourceSearchContext.java`, `strategy/ResourceSearchCriteria.java`.

### Q14. List all concrete strategies in the project and explain what each one does.
- **Direct Answer:** We implement all **8 SE432 required strategies** plus **1 bonus category strategy** (9 total):
  1. `SearchByNameStrategy` — case-insensitive substring match on `resource.getName()`.
  2. `SearchByTypeStrategy` — case-insensitive exact match on `resource.getResourceType()`.
  3. `SearchByFacultyDepartmentStrategy` — case-insensitive match on `faculty` and/or `department` (supports either or both).
  4. `SearchByLocationStrategy` — case-insensitive substring match on `resource.getLocation()`.
  5. `SearchByAvailabilityStrategy` — case-insensitive exact match on `resource.getAvailabilityStatus()`.
  6. `SearchByDateTimeStrategy` — verifies `STATUS_AVAILABLE`, checks `isWithinOperatingHours(operatingHours, startTime, endTime)`, and excludes resources flagged unavailable by reservation/maintenance conflicts.
  7. `SearchByCapacityStrategy` — compares `resource.getEffectiveCapacity() >= minCapacity`.
  8. `SearchByEquipmentSpecsStrategy` — case-insensitive substring match across `resource.getSpecsSearchText()` + `resource.getDescription()`.
  9. `SearchByCategoryStrategy` — case-insensitive match on `resource.getCategory()`.
- **Where in Our Code:** `src/main/java/com/campus/labreservation/strategy/SearchBy*Strategy.java`; tested individually and combined in `src/test/java/com/campus/labreservation/SearchStrategyTest.java`.

### Q15. How does `ResourceSearchContext` support both single-strategy execution and multi-criteria combined searches?
- **Direct Answer:** `ResourceSearchContext` maintains an ordered `List<ResourceSearchStrategy>`. For a single strategy, callers use `new ResourceSearchContext(strategy)` or `context.setStrategy(strategy)` (which clears prior strategies and installs one). For multi-criteria searches, callers either call `context.addStrategy(...)` repeatedly or call the factory helper `ResourceSearchContext.buildDefaultCombinedContext(criteria)`, which inspects every populated field on `ResourceSearchCriteria` and registers all applicable strategies. `executeSearch(resources, criteria)` then pipes the list sequentially through every registered strategy (logical `AND`).
- **Where in Our Code:** `strategy/ResourceSearchContext.java` (`setStrategy`, `addStrategy`, `executeSearch`, `buildDefaultCombinedContext`), invoked by `controller/ResourceListServlet.java`.
- **Likely Professor Follow-Up:** *"What happens if a user submits the search form with all fields empty?"*  
  **Answer:** `buildDefaultCombinedContext` registers zero filter strategies, so `executeSearch` applies only the Student role authorization filter (if `userRole` is `STUDENT`) and returns all authorized resources.

### Q16. How does `SearchByDateTimeStrategy` check database reservation and maintenance conflicts WITHOUT coupling the `strategy` package to JDBC or DAOs?
- **Direct Answer:** **Dependency inversion via data injection!** `ResourceSearchCriteria` holds `Set<Integer> unavailableResourceIds` (and an optional `Predicate<Integer> unavailableResourcePredicate`). In `ResourceListServlet.doGet`, when `date`, `startTime`, and `endTime` are provided, the servlet calls `reservationDAO.findUnavailableResourceIdsForSlot(date, startTime, endTime)`—which queries both `reservations` (`PENDING_APPROVAL`/`APPROVED`) and `maintenance_schedules` (`SCHEDULED`/`IN_PROGRESS`) for overlapping slots—and injects that `Set<Integer>` into `criteria.setUnavailableResourceIds(...)`. `SearchByDateTimeStrategy` then stays 100% pure Java, checking:
  1. `endTime.isAfter(startTime)` (returns empty list if inverted),
  2. `Resource.STATUS_AVAILABLE`,
  3. `!criteria.isResourceUnavailable(r.getId())`,
  4. `SearchByDateTimeStrategy.isWithinOperatingHours(r.getOperatingHours(), startTime, endTime)`.
- **Where in Our Code:** `controller/ResourceListServlet.java` (lines 82–93), `dao/ReservationDAO.java` (`findUnavailableResourceIdsForSlot`), `strategy/ResourceSearchCriteria.java`, `strategy/SearchByDateTimeStrategy.java`.
- **Likely Professor Follow-Up:** *"Why is keeping Strategy decoupled from `ReservationDAO` valuable?"*  
  **Answer:** It avoids N+1 database queries inside a filter loop (only 2 lightweight `SELECT DISTINCT` queries total instead of querying per resource) and allows `SearchStrategyTest` to run fast, deterministic pure-unit tests without any database connection.

### Q17. How is Student authorization filtering enforced during search, and what if a Student bypasses search and types `/resources/detail?id=4` directly?
- **Direct Answer:** We enforce Student authorization at **three separate layers** (defense in depth):
  1. **Search Layer:** `ResourceSearchContext.executeSearch` checks `if (User.ROLE_STUDENT.equalsIgnoreCase(criteria.getUserRole()))` and filters out any resource where `!r.isStudentAccessible()` OR `Resource.STATUS_INACTIVE`. (Used by both `ResourceListServlet` and `StudentHomeServlet`.)
  2. **Detail View Layer:** `ResourceDetailServlet` checks `ControllerHelper.isStudentAllowedToAccess(loggedUser, resource)` and returns HTTP `403 Forbidden` if a student directly visits `/resources/detail?id=4` (e.g., the restricted `SEM-500` microscope).
  3. **Booking Layer:** `CreateReservationServlet` also checks `ControllerHelper.isStudentAllowedToAccess(loggedUser, resource)` and returns HTTP `403 Forbidden` if a student crafts a direct `POST /reservations/create` with `resourceId=4`.
- **Where in Our Code:** `strategy/ResourceSearchContext.java` (lines 62–69), `controller/ControllerHelper.java` (`isStudentAllowedToAccess`), `controller/ResourceDetailServlet.java`, `controller/CreateReservationServlet.java` (lines 89–93).

### Q18. How does `SearchByCapacityStrategy` work when a `MeetingRoomResource` sets `seatingCapacity` or a `LaboratoryResource` sets `availableWorkstations` instead of base `capacity`?
- **Direct Answer:** `SearchByCapacityStrategy` calls `resource.getEffectiveCapacity()` rather than reading only `getCapacity()`. `Resource.getEffectiveCapacity()` returns `capacity`, `LaboratoryResource` overrides it to return `Math.max(capacity, availableWorkstations)` (or whichever is non-null), and `MeetingRoomResource` overrides it to return `Math.max(capacity, seatingCapacity)` (or whichever is non-null).
- **Where in Our Code:** `strategy/SearchByCapacityStrategy.java`, `model/Resource.java`, `model/LaboratoryResource.java`, `model/MeetingRoomResource.java`; verified by `SearchStrategyTest.searchByCapacityStrategyChecksBaseAndSubtypeCapacities`.

### Q19. How would you add a new search strategy (for example, searching by `labSupervisor` or `requiredTraining`)?
- **Direct Answer:** Add the optional field to `ResourceSearchCriteria`, create a new class implementing `ResourceSearchStrategy`, register it conditionally inside `ResourceSearchContext.buildDefaultCombinedContext(criteria)`, and read the query parameter in `ResourceListServlet`. None of the existing 9 strategies need to be modified.
- **Where in Our Code:** `strategy/ResourceSearchStrategy.java`, `strategy/ResourceSearchCriteria.java`, `strategy/ResourceSearchContext.java`, `controller/ResourceListServlet.java`.

---

## 4. Concurrency, Race Conditions & Database Transactions (Q20–Q29)

### Q20. Explain the exact double-booking race condition (TOCTOU) that occurs if two users click "Reserve" for the same lab and time slot at the exact same instant.
- **Direct Answer:** Without locking and transactions, a classic **Time-of-Check to Time-of-Use (TOCTOU)** race condition occurs:
  - Thread A executes `SELECT COUNT(*) FROM reservations WHERE ...` → gets `0` (looks free).
  - Before Thread A executes `INSERT`, Thread B executes the same `SELECT COUNT(*)` → also gets `0`!
  - Thread A executes `INSERT` → commits.
  - Thread B executes `INSERT` → commits.
  - Result: **two overlapping active reservations** exist in the database for the same resource and time slot.
- **Where in Our Code:** Prevented in `dao/ReservationDAO.java` (`createReservationAtomic`, `approveReservationAtomic`).

### Q21. Walk step-by-step through `ReservationDAO.createReservationAtomic` and explain how it eliminates double bookings.
- **Direct Answer:**
  1. Validates non-null input, positive IDs, `startTime < endTime` (`ValidationUtil.isValidTimeRange`), and non-blank `purpose`.
  2. Acquires the in-JVM per-resource monitor: `synchronized (getResourceLock(r.getResourceId()))`.
  3. Opens a JDBC `Connection` and starts an explicit transaction (`conn.setAutoCommit(false)`).
  4. Acquires a **MySQL InnoDB exclusive row lock** on the parent resource: `SELECT id, availability_status, operating_hours FROM resources WHERE id = ? FOR UPDATE`. Any other connection/JVM attempting to book the same resource blocks here until this transaction commits or rolls back.
  5. Verifies `availability_status` is `AVAILABLE` (rejects `UNAVAILABLE`, `UNDER_MAINTENANCE`, `INACTIVE`).
  6. Verifies the requested slot falls inside `operating_hours` using `SearchByDateTimeStrategy.isWithinOperatingHours(...)`.
  7. Checks `maintenance_schedules` for overlapping `SCHEDULED` or `IN_PROGRESS` windows; if found, throws `IllegalStateException` and rolls back.
  8. Checks `reservations` for overlapping `PENDING_APPROVAL` or `APPROVED` bookings; if found, throws `IllegalStateException` and rolls back.
  9. Inserts the new reservation in `PENDING_APPROVAL` status (`Statement.RETURN_GENERATED_KEYS`).
  10. Inserts the initial audit entry in `reservation_approval_history` (`previous_status = NULL`, `new_status = 'PENDING_APPROVAL'`, `notes = 'Reservation submitted'`).
  11. Calls `conn.commit()`. If ANY exception occurs at any step, `catch` executes `conn.rollback()` and rethrows.
- **Where in Our Code:** `src/main/java/com/campus/labreservation/dao/ReservationDAO.java` (`createReservationAtomic`, lines 67–189).

### Q22. Why do we use BOTH an in-JVM `ConcurrentHashMap<Integer, Object>` lock AND database `SELECT ... FOR UPDATE`? Isn't one enough?
- **Direct Answer:** Each layer covers a case the other cannot cover alone:
  - **Database `SELECT ... FOR UPDATE` inside a transaction** protects across **multiple application servers / multiple JVMs / external DB clients** sharing the same MySQL instance, and enforces isolation at the storage engine level (InnoDB row lock).
  - **In-JVM `ConcurrentHashMap<Integer, Object>` lock** serializes competing threads on the same resource *before* they even open competing DB connections or contend on InnoDB lock-wait timeouts, reduces DB connection pool pressure during burst traffic, and provides deterministic single-JVM mutual exclusion even on lightweight/in-memory JDBC drivers.
  - Together, they guarantee 100% safety in both single-server multi-threaded deployments and horizontally scaled multi-node deployments.
- **Where in Our Code:** `dao/ReservationDAO.java` (`RESOURCE_LOCKS`, `getResourceLock(int resourceId)`, `SELECT ... FROM resources WHERE id = ? FOR UPDATE`).
- **Likely Professor Follow-Up:** *"Why lock the `resources` row with `FOR UPDATE` instead of locking rows in `reservations`?"*  
  **Answer:** Because when no overlapping reservation exists yet, `SELECT ... FROM reservations WHERE ... FOR UPDATE` has **no existing row to lock** (and under `READ COMMITTED`, MySQL does not use gap locks, allowing phantom inserts!). Locking the **existing parent row** in `resources WHERE id = ? FOR UPDATE` always locks a concrete, guaranteed-to-exist row for that resource, eliminating phantom double bookings completely.

### Q23. Why lock per-resource (`getResourceLock(resourceId)`) instead of making `createReservationAtomic` a `synchronized` method?
- **Direct Answer:** Making the whole method `synchronized` would serialize bookings across the *entire university*—a student booking the Physics SEM microscope would block another student booking the Software Engineering Lab! Using `RESOURCE_LOCKS.computeIfAbsent(resourceId, k -> new Object())` creates **fine-grained per-resource locking**, so concurrent bookings for *different* resources run in parallel while concurrent bookings for the *same* resource are strictly serialized.
- **Where in Our Code:** `dao/ReservationDAO.java` (lines 40, 52–54, 87, 206).

### Q24. Explain the exact SQL interval overlap condition `start_time < ? AND end_time > ?` and prove why adjacent slots (e.g., 10:00–12:00 and 12:00–14:00) do NOT falsely collide.
- **Direct Answer:** Two half-open time intervals $[S_1, E_1)$ and $[S_2, E_2)$ overlap if and only if $S_1 < E_2 \land E_1 > S_2$. In our `PreparedStatement`:
  ```sql
  WHERE resource_id = ? AND reservation_date = ?
    AND status IN ('PENDING_APPROVAL', 'APPROVED')
    AND start_time < ?   -- bound to requested endTime
    AND end_time   > ?   -- bound to requested startTime
  ```
  - **Case 1 — Adjacent (10:00–12:00 existing, 12:00–14:00 requested):** `10:00 < 14:00` (true) AND `12:00 > 12:00` (**false**) → **No overlap (allowed!)**.
  - **Case 2 — Partial overlap (10:00–12:00 existing, 11:00–13:00 requested):** `10:00 < 13:00` (true) AND `12:00 > 11:00` (true) → **Overlap blocked!**
  - **Case 3 — Encompassing (10:00–12:00 existing, 09:00–14:00 requested):** `10:00 < 14:00` (true) AND `12:00 > 09:00` (true) → **Overlap blocked!**
  - **Case 4 — Identical (10:00–12:00 existing, 10:00–12:00 requested):** `10:00 < 12:00` (true) AND `12:00 > 10:00` (true) → **Overlap blocked!**
  Notice this single two-inequality predicate handles ALL four overlap geometries cleanly (exact, start-overlap, end-overlap, contained/encompassing) while permitting back-to-back bookings.
- **Where in Our Code:** `dao/ReservationDAO.java` (`createReservationAtomic`, `approveReservationAtomic`, `findUnavailableResourceIdsForSlot`, `hasMaintenanceOverlap`), `dao/MaintenanceDAO.java` (`hasMaintenanceConflict`); tested in `ReservationWorkflowAndConcurrencyTest.preventsOverlappingReservationsMaintenanceConflictsAndOutOfHoursBookings`.

### Q25. What if a Lab Admin schedules maintenance AFTER a reservation was already submitted as `PENDING_APPROVAL`, or two overlapping pending rows exist in the DB? How does `approveReservationAtomic` handle that?
- **Direct Answer:** `approveReservationAtomic(reservationId, adminId, notes)` does NOT blindly flip the status to `APPROVED`. Inside the same per-resource lock + DB transaction (`FOR UPDATE` on the resource row and reservation row), it:
  1. Verifies the reservation is still `PENDING_APPROVAL`.
  2. Re-checks `reservations` for any *other* (`id <> ?`) `APPROVED` reservation overlapping that slot.
  3. Re-checks `maintenance_schedules` for any overlapping `SCHEDULED` or `IN_PROGRESS` window.
  4. Only if all checks pass does it update `status = 'APPROVED'`, set `approved_by = adminId`, insert the `reservation_approval_history` record, and commit.
- **Where in Our Code:** `dao/ReservationDAO.java` (`approveReservationAtomic`, lines 200–295); tested in `ReservationWorkflowAndConcurrencyTest.preventsApprovingOverlappingReservation` and `preventsOverlappingReservationsMaintenanceConflictsAndOutOfHoursBookings`.

### Q26. How do we prevent database deadlocks between `createReservationAtomic` and `approveReservationAtomic`?
- **Direct Answer:** By enforcing **strictly consistent lock ordering**: both methods acquire locks in the exact same order:
  1. In-JVM `getResourceLock(resourceId)`
  2. DB row lock on `resources WHERE id = ? FOR UPDATE`
  3. (In `approveReservationAtomic`) DB row lock on `reservations WHERE id = ? FOR UPDATE`
  Because no transaction ever acquires locks in the reverse order (e.g., locking `reservations` first and then `resources`) and no transaction locks two different resources simultaneously, a circular wait (deadlock) cannot occur.
- **Where in Our Code:** `dao/ReservationDAO.java` (lines 87–96 and lines 206–226).

### Q27. What happens if a database error occurs halfway through a multi-table operation (e.g., inserting a resource + subtype, or creating/approving a reservation + audit history)?
- **Direct Answer:** Every multi-statement write runs inside an explicit JDBC transaction (`conn.setAutoCommit(false)`). If any statement throws `SQLException` or `RuntimeException`, the `catch` block calls `rollbackQuietly(conn)` so **zero partial state is persisted** (no orphan row in `resources` without a subtype row; no reservation without its initial `reservation_approval_history` row; no status update without its history entry). In `ResourceDAO.createResource`, the `catch` block also resets `resource.setId(0)` so the in-memory object does not hold a rolled-back ID.
- **Where in Our Code:** `dao/ResourceDAO.java` (`createResource`, `updateResource`), `dao/ReservationDAO.java` (`createReservationAtomic`, `approveReservationAtomic`, `rejectReservation`, `cancelReservation`, `completeReservation`), `dao/MaintenanceDAO.java` (`createSchedule`), `dao/AdminConfigDAO.java` (`upsertSetting`); proven with mid-transaction SQL fault injection in `ReservationWorkflowAndConcurrencyTest.databaseTransactionIntegrityRollsBackAtomicallyOnFailure`.

### Q28. Why do we reset `conn.setAutoCommit(true)` in `finally` before closing connections?
- **Direct Answer:** While `DriverManager.getConnection(...)` opens a fresh physical connection, resetting `autoCommit` to `true` before `conn.close()` is a JDBC best practice so that if the application is later wired to a connection pool (e.g., Tomcat DBCP / HikariCP), connections are always returned to the pool in a clean default state with no lingering uncommitted transaction.
- **Where in Our Code:** `closeQuietly(Connection conn)` in `ResourceDAO.java`, `ReservationDAO.java`, `MaintenanceDAO.java`, and `finally` block in `AdminConfigDAO.upsertSetting`.

### Q29. How does our automated test suite prove simultaneous concurrent booking safety?
- **Direct Answer:** `ReservationWorkflowAndConcurrencyTest.simultaneousConcurrentReservationRequestsAllowExactlyOneWinner()` creates a fixed thread pool (`ExecutorService`, **12 threads**) and two `CountDownLatch` barriers (`readyLatch` of 12, `startGate` of 1). All 12 threads spin up, signal `readyLatch.countDown()`, and block on `startGate.await()`. Once all 12 threads are poised simultaneously, the main thread fires `startGate.countDown()`, releasing all 12 threads at the exact same instant to call `reservationDAO.createReservationAtomic(...)` for the exact same `labResourceId`, date, and `10:00–12:00` slot. The test asserts:
  - Zero unexpected exceptions,
  - `successCount == 1` (**exactly one winner**),
  - `conflictCount == 11` (all others fail cleanly with `IllegalStateException`),
  - Exactly 1 row in `reservations` (`PENDING_APPROVAL`) and 1 row in `reservation_approval_history`.
- **Where in Our Code:** `src/test/java/com/campus/labreservation/ReservationWorkflowAndConcurrencyTest.java` (lines 366–419).

---

## 5. Database Design & SQL (Q30–Q36)

### Q30. Walk through all 13 tables in `campus_lab_db.sql` and how they fit together.
- **Direct Answer:**
  - **Admin Configuration (4 tables):** `faculties`, `departments` (FK → `faculties`), `resource_categories`, `system_settings`.
  - **Users (1 table):** `users` (PK `id`, UNIQUE `email` and `university_id`, `role`, `blocked`, `password_hash`).
  - **Resources — Class Table Inheritance (5 tables):** base `resources` (FK `managed_by_lab_admin_id` → `users.id`) + 4 1:1 subtype tables: `laboratories`, `computer_workstations`, `scientific_equipment`, `meeting_rooms` (each with PK/FK `resource_id` → `resources.id`).
  - **Booking, Maintenance & Audit (3 tables):** `reservations` (FKs `user_id` → `users`, `resource_id` → `resources`, `approved_by` → `users`), `maintenance_schedules` (FKs `resource_id` → `resources`, `scheduled_by` → `users`), and `reservation_approval_history` (FKs `reservation_id` → `reservations`, `action_by` → `users`).
- **Where in Our Code:** `campus_lab_db.sql` (lines 29–279).

### Q31. Why did you choose Class Table Inheritance (1 base `resources` table + 4 subtype tables) instead of Single-Table Inheritance (putting all columns in `resources`)?
- **Direct Answer:** Single-Table Inheritance would force `resources` to carry 14+ sparse, mostly-`NULL` subtype columns (`lab_number`, `computer_specs`, `serial_number`, `seating_capacity`, etc.), violating normalization (3NF) and complicating subtype-specific constraints (like `chk_laboratories_workstations` and `chk_meeting_rooms_seating`). Class Table Inheritance keeps common metadata normalized in `resources`, keeps each subtype clean in its own 1:1 table (`PRIMARY KEY (resource_id)`), supports FK cascades (`ON DELETE CASCADE`), and mirrors our Java `Resource` class hierarchy directly. Reading requires only a single indexed primary-key `LEFT JOIN` in `ResourceDAO.BASE_SELECT`.
- **Where in Our Code:** `campus_lab_db.sql` (lines 101–196), `dao/ResourceDAO.java` (`BASE_SELECT`).
- **Likely Professor Follow-Up:** *"What if an admin changes a resource's type during Edit?"*  
  **Answer:** `ResourceDAO.updateResource` locks the row with `SELECT resource_type FROM resources WHERE id = ? FOR UPDATE`, detects if `oldType != newType`, deletes the old subtype row via `deleteSubtypeRow`, and inserts the new subtype row—all inside one atomic transaction.

### Q32. Explain why some Foreign Keys use `ON DELETE CASCADE` while others use `ON DELETE SET NULL`.
- **Direct Answer:**
  - **`ON DELETE CASCADE`** is used for strict parent–child ownership where child rows cannot meaningfully exist without the parent:
    - `departments.faculty_id` → `faculties.id`
    - All 4 subtype tables (`laboratories`, `computer_workstations`, `scientific_equipment`, `meeting_rooms`) → `resources.id`
    - `reservations.resource_id` and `maintenance_schedules.resource_id` → `resources.id`
    - `reservations.user_id` → `users.id`
    - `reservation_approval_history.reservation_id` → `reservations.id`
  - **`ON DELETE SET NULL`** is used for historical/attribution references where deleting an administrator account should **NOT** wipe out resources, reservations, maintenance logs, or audit trails:
    - `resources.managed_by_lab_admin_id` → `users.id`
    - `reservations.approved_by` → `users.id`
    - `maintenance_schedules.scheduled_by` → `users.id`
    - `reservation_approval_history.action_by` → `users.id`
- **Where in Our Code:** `campus_lab_db.sql` (`CONSTRAINT fk_*`).

### Q33. What `UNIQUE` and `CHECK` constraints are enforced in `campus_lab_db.sql`, and why keep them in SQL if Java already validates inputs?
- **Direct Answer:**
  - **UNIQUE constraints:** `users(email)` (`uq_users_email`), `users(university_id)` (`uq_users_university_id`), `faculties(name)`, `departments(faculty_id, name)`, `resource_categories(name)`.
  - **CHECK constraints:** `chk_users_role`, `chk_resources_type`, `chk_resources_status`, `chk_resources_capacity` (`>= 0`), `chk_laboratories_workstations` (`>= 0`), `chk_meeting_rooms_seating` (`>= 0`), `chk_reservations_time` (`end_time > start_time`), `chk_reservations_status`, `chk_maintenance_time` (`end_time > start_time`), `chk_maintenance_status`.
  - **Why in SQL too?** The database is the **final source of truth**—DB constraints guard against concurrent duplicate registrations (two threads registering the same email simultaneously), direct SQL scripts, or future services accessing the same database.
- **Where in Our Code:** `campus_lab_db.sql`.

### Q34. Explain the indexes in `campus_lab_db.sql` and how they optimize our most frequent queries.
- **Direct Answer:**
  - `idx_reservations_slot (resource_id, reservation_date, status, start_time, end_time)` directly accelerates our hottest critical-section overlap check in `createReservationAtomic`, `approveReservationAtomic`, and `findUnavailableResourceIdsForSlot` via index range scan rather than full-table scan.
  - `idx_maintenance_slot (resource_id, maintenance_date, status, start_time, end_time)` does the exact same for maintenance conflict detection.
  - `idx_reservations_user (user_id, reservation_date)` accelerates `findByUserId` (Student/Faculty dashboards & My Reservations).
  - `idx_history_reservation (reservation_id, action_at)` accelerates chronological audit log lookups.
  - `idx_resources_faculty_dept`, `idx_resources_type`, `idx_resources_status`, `idx_resources_lab_admin`, `idx_users_role` accelerate catalog and Lab Admin scoped queries.
- **Where in Our Code:** `campus_lab_db.sql` (`INDEX idx_*`).

### Q35. How does `reservation_approval_history` work, and why is it written inside the DAO transaction rather than by the Servlet?
- **Direct Answer:** Every single status transition—initial submission (`NULL → PENDING_APPROVAL`), approval (`PENDING_APPROVAL → APPROVED`), rejection (`PENDING_APPROVAL → REJECTED` with reason), cancellation (`PENDING_APPROVAL|APPROVED → CANCELLED`), and completion (`APPROVED → COMPLETED`)—inserts an immutable audit row recording `action_by`, `previous_status`, `new_status`, `notes`, and `action_at`. Writing it inside the **same JDBC transaction** in `ReservationDAO` guarantees atomicity: a reservation can never change state without its audit trail, and an audit entry can never exist for a rolled-back change.
- **Where in Our Code:** `campus_lab_db.sql` (lines 263–279), `dao/ReservationDAO.java` (`insertApprovalHistory`, `findApprovalHistory`).

### Q36. Why does `AdminConfigDAO.upsertSetting` run a transactional `UPDATE`-then-`INSERT` instead of `INSERT ... ON DUPLICATE KEY UPDATE`?
- **Direct Answer:** `ON DUPLICATE KEY UPDATE` is MySQL-specific syntax. Using a transactional `UPDATE system_settings ...` followed by `INSERT INTO system_settings ...` when `updated == 0` is 100% standard ANSI SQL, works identically across MySQL 8, H2, and our `InMemoryLabJdbcDriver`, and also cleanly preserves the existing `description` when a caller passes `description == null` during an update.
- **Where in Our Code:** `dao/AdminConfigDAO.java` (`upsertSetting`, lines 245–315); tested in `UserAndAdminConfigDAOTest.adminConfigManagesFacultiesDepartmentsCategoriesAndSettings`.

---

## 6. Authentication, Sessions & Role-Based Access Control (Q37–Q43)

### Q37. How does `HttpSession` work in this system, and what session security settings are configured?
- **Direct Answer:** On successful login (`LoginServlet.doPost`), the server creates an `HttpSession` and stores `loggedUser` (`User`) and `userRole` (`String`). In `WEB-INF/web.xml`:
  - `<session-timeout>30</session-timeout>` expires idle sessions after 30 minutes.
  - `<http-only>true</http-only>` sets the `HttpOnly` flag on `JSESSIONID`, preventing client-side JavaScript from reading the session cookie even if an XSS bug occurred.
  - `<tracking-mode>COOKIE</tracking-mode>` disables URL rewriting (`;jsessionid=...`) so session IDs never leak into browser history, logs, or `Referer` headers.
  - On `/logout`, `LogoutServlet` calls `session.invalidate()` and redirects to `/login?logout=true`.
- **Where in Our Code:** `src/main/webapp/WEB-INF/web.xml`, `controller/LoginServlet.java`, `controller/LogoutServlet.java`.

### Q38. How does `LoginServlet` protect against Session Fixation attacks?
- **Direct Answer:** Right after authenticating the user's credentials and verifying `!user.isBlocked()`, `LoginServlet.doPost` explicitly checks for any pre-existing session (`HttpSession oldSession = req.getSession(false)`), calls `oldSession.invalidate()`, and calls `req.getSession(true)` to issue a brand-new session ID before binding `loggedUser` and `userRole`. This prevents an attacker from pre-setting a known `JSESSIONID` before the victim logs in.
- **Where in Our Code:** `controller/LoginServlet.java` (lines 60–67).

### Q39. What happens if a System Administrator blocks a user—or changes their role—while that user is already logged in?
- **Direct Answer:** On **every protected HTTP request**, `AuthFilter.doFilter` calls `refreshUserIfAvailable(loggedUser)` which queries `userDAO.findById(sessionUser.getId())`:
  - If the user was **deleted** (`freshUser == null`) or **blocked** (`freshUser.isBlocked()`), `AuthFilter` immediately calls `session.invalidate()` and redirects to `/login?error=...`!
  - If an admin **changed the user's role** (e.g., demoted a `LAB_ADMIN` to `FACULTY`), `AuthFilter` updates `loggedUser` and `userRole` in the session immediately and evaluates `isAuthorized(path, userRole)` against the *new* role!
- **Where in Our Code:** `filter/AuthFilter.java` (lines 87–113); tested in `RoleBasedAccessControlTest.blockedUserSessionIsInvalidatedImmediatelyOnNextRequest`.

### Q40. Walk through the 4-role RBAC route matrix enforced by `AuthFilter`.
- **Direct Answer:**
  - **Public (no session required):** `/`, `/index.jsp`, `/login`, `/register`, `/css/*`, `/js/*`, `/uploads/*`.
  - **Authenticated (all 4 roles):** `/home`, `/logout`, `/profile`, `/resources`, `/resources/detail`, `/reservations/create`, `/reservations/my`, `/reservations/cancel`.
  - **`STUDENT` only:** `/student/*` (e.g., `/student/home`).
  - **`FACULTY` only:** `/faculty/*` (e.g., `/faculty/home`).
  - **`LAB_ADMIN` only:** `/lab-admin/*` (e.g., `/lab-admin/home`).
  - **`SYSTEM_ADMIN` only:** `/admin/*` (`/admin/home`, `/admin/users`, `/admin/users/edit`, `/admin/settings`).
  - **`LAB_ADMIN` or `SYSTEM_ADMIN`:** `/resources/add`, `/resources/edit`, `/resources/delete`, `/resources/status`, `/resources/history`, `/reservations/manage`, `/reservations/action`, `/maintenance`, `/maintenance/*`.
  - Any role violation returns **HTTP `403 Forbidden`** (`HttpServletResponse.SC_FORBIDDEN`).
- **Where in Our Code:** `filter/AuthFilter.java` (`ADMIN_ONLY_RESOURCE_PATHS`, `isPublicPath`, `isAuthorized`); verified in `RoleBasedAccessControlTest.roleRouteMatrixEnforcedStrictlyAcrossAllFourRoles`.

### Q41. How does `RegisterServlet` prevent privilege escalation (e.g., a student tampering with the HTTP POST body to send `role=SYSTEM_ADMIN`)?
- **Direct Answer:** `RegisterServlet.doPost` validates the submitted `role` parameter using `ValidationUtil.isValidSelfRegisterRole(role)`, which strictly permits **only** `STUDENT` or `FACULTY`. Any attempt to submit `LAB_ADMIN` or `SYSTEM_ADMIN` is rejected immediately before reaching `UserDAO`. Only an authenticated `SYSTEM_ADMIN` can promote a user via `/admin/users` (`AdminUsersServlet`) or `/admin/users/edit` (`EditUserServlet`).
- **Where in Our Code:** `controller/RegisterServlet.java` (lines 69–73), `util/ValidationUtil.java` (`isValidSelfRegisterRole`); tested in `SecurityAndValidationTest.validationUtilChecksEmailsUniversityIdsRolesTimesAndEscapesHtml`.

### Q42. How do we enforce that a Lab Admin can only manage resources assigned to them or belonging to their department, while System Admins can manage all resources?
- **Direct Answer:**
  - **Read queries:** `ResourceDAO.findByLabAdminOrDepartment(labAdminId, department)`, `ReservationDAO.findForLabAdmin(...)`, and `MaintenanceDAO.findForLabAdmin(...)` filter rows by `r.managed_by_lab_admin_id = ? OR LOWER(r.department) = LOWER(?)`.
  - **Write/action enforcement:** Every administrative servlet (`EditResourceServlet`, `DeleteResourceServlet`, `ResourceStatusServlet`, `ResourceHistoryServlet`, `ReservationActionServlet`, `MaintenanceServlet`) calls `ControllerHelper.canManageResource(loggedUser, resource)`. It returns `true` for `SYSTEM_ADMIN`, returns `true` for `LAB_ADMIN` only if `managedByLabAdminId == user.id` OR `user.department` matches `resource.department` (case-insensitive), and otherwise responds with HTTP `403 Forbidden`.
- **Where in Our Code:** `controller/ControllerHelper.java` (`canManageResource`, lines 53–72), `dao/ResourceDAO.java`, `dao/ReservationDAO.java`, `dao/MaintenanceDAO.java`; tested in `RoleBasedAccessControlTest.studentAuthorizationAndLabAdminScopeHelpersEnforceBoundaries`.

### Q43. How do we prevent a user from cancelling another user's reservation by forging `POST /reservations/cancel` with someone else's `reservationId`?
- **Direct Answer:** `CancelReservationServlet` passes `loggedUser.getId()` (from the server-side `HttpSession`, never from a form field!) and `loggedUser.isAdmin()` into `ReservationDAO.cancelReservation(reservationId, actorId, isAdmin)`. Inside the DB transaction, when `!isAdmin`, `ReservationDAO` verifies `ownerId == actorId`; if they do not match, it rolls back and throws `SecurityException`, which `CancelReservationServlet` translates into **HTTP `403 Forbidden`**.
- **Where in Our Code:** `controller/CancelReservationServlet.java` (lines 41–46), `dao/ReservationDAO.java` (`cancelReservation`, lines 395–406); tested in `ReservationWorkflowAndConcurrencyTest.fullReservationLifecycleApprovalCompletionRejectionAndCancellation`.

---

## 7. Security & Input Validation (Q44–Q49)

### Q44. Why did you use `PBKDF2WithHmacSHA256` with a random 16-byte salt and 65,536 iterations instead of plaintext, MD5, or plain SHA-256?
- **Direct Answer:**
  - **Plaintext** exposes every user's password immediately upon a DB leak.
  - **MD5 / plain SHA-256** are fast cryptographic hashes—GPUs can crack billions of unsalted hashes per second, and identical passwords produce identical hashes (vulnerable to rainbow tables).
  - **`PBKDF2WithHmacSHA256`** is a standard JDK (`javax.crypto.SecretKeyFactory`) key-stretching algorithm: a unique 16-byte `SecureRandom` salt per password defeats rainbow tables and guarantees two users with the same password get completely different hashes, while 65,536 iterations deliberately slow down brute-force attacks. The stored format `pbkdf2:65536:<base64Salt>:<base64Hash>` is self-describing so iterations can be increased in the future without breaking old hashes. `PBEKeySpec.clearPassword()` also zeroes the char array in `finally`.
- **Where in Our Code:** `src/main/java/com/campus/labreservation/util/PasswordUtil.java`, seeded hashes in `campus_lab_db.sql` (lines 314–326); tested in `SecurityAndValidationTest.passwordHashingUsesUniqueSaltsAndVerifiesCorrectly` and `seededDemoAccountHashesMatchPassword123Bang`.

### Q45. Why does `PasswordUtil.verifyPassword` compare hashes with `MessageDigest.isEqual(expectedHash, actualHash)` instead of `Arrays.equals` or `String.equals`?
- **Direct Answer:** Standard `Arrays.equals` / `String.equals` short-circuits on the first mismatching byte, leaking timing differences that can theoretically be exploited in a **timing side-channel attack**. `MessageDigest.isEqual(...)` performs a **constant-time** byte-array comparison, evaluating all bytes regardless of where a mismatch occurs.
- **Where in Our Code:** `util/PasswordUtil.java` (line 68).

### Q46. How does the system prevent SQL Injection, and how do you prove no DAO accidentally uses raw string concatenation?
- **Direct Answer:** Every single SQL query across all 5 DAOs (`UserDAO`, `ResourceDAO`, `ReservationDAO`, `MaintenanceDAO`, `AdminConfigDAO`) uses parameterized `PreparedStatement` (`?` placeholders with typed `setString`, `setInt`, `setBoolean`, `setDate`, `setTime`). User input is strictly bound as data, never interpolated into SQL syntax. Even in `ResourceDAO.deleteSubtypeRow`, the table name comes exclusively from a closed `switch` over the 4 hardcoded constant literals. Moreover, we have an automated static security test (`RoleBasedAccessControlTest.allDaoSourceFilesUsePreparedStatementExclusively`) that scans every `.java` file in `dao/` and asserts zero occurrences of `createStatement(` and presence of `prepareStatement(`.
- **Where in Our Code:** All 5 classes in `src/main/java/com/campus/labreservation/dao/`; audited by `RoleBasedAccessControlTest.allDaoSourceFilesUsePreparedStatementExclusively`.

### Q47. How does the system prevent Cross-Site Scripting (XSS) in JSP views?
- **Direct Answer:** Every user-supplied or database-sourced string rendered in JSPs (names, descriptions, locations, reservation purposes, rejection reasons, maintenance reasons, error banners) is passed through `ValidationUtil.escapeHtml(...)`, which encodes `&`, `<`, `>`, `"`, and `'` into safe HTML entities (`&amp;`, `&lt;`, `&gt;`, `&quot;`, `&#x27;`). Combined with `HttpOnly` session cookies in `web.xml`, reflected and stored XSS vectors are neutralized.
- **Where in Our Code:** `util/ValidationUtil.java` (`escapeHtml`, lines 112–140), used across `src/main/webapp/views/*.jsp` and `views/includes/navbar.jsp`; verified in `SecurityAndValidationTest.validationUtilChecksEmailsUniversityIdsRolesTimesAndEscapesHtml`.

### Q48. Walk through all security layers in `ImageUploadUtil`. Why isn't checking the filename extension or `Content-Type` header enough?
- **Direct Answer:** An attacker can trivially rename a malicious `.jsp` or HTML/script payload to `exploit.png` and spoof `Content-Type: image/png` in the HTTP request. Therefore `ImageUploadUtil` enforces **five defense layers** (plus servlet `@MultipartConfig(maxFileSize = 5242880, maxRequestSize = 6291456)`):
  1. **Size cap (5 MB):** Checked both on `part.getSize()` and while streaming via `readLimitedBytes(..., 5 * 1024 * 1024)` so a spoofed `Content-Length` cannot exhaust server memory.
  2. **Filename sanitization & extension whitelist:** Strips directory components and allows only `.jpg`, `.jpeg`, `.png`, `.gif`, `.webp`.
  3. **MIME Content-Type whitelist:** Accepts only `image/jpeg`, `image/jpg`, `image/png`, `image/gif`, `image/webp`.
  4. **Binary Magic-Byte signature verification (`matchesMagicBytes`):** Inspects raw file header bytes (`FF D8 FF` for JPEG, `89 50 4E 47 0D 0A 1A 0A` for PNG, `GIF87a`/`GIF89a` for GIF, `RIFF....WEBP` for WebP).
  5. **Safe UUID storage:** Discards the user's filename completely and saves as `UUID.randomUUID() + ext`, verifying `target.startsWith(uploadDir.normalize())`.
- **Where in Our Code:** `util/ImageUploadUtil.java`, `controller/AddResourceServlet.java`, `controller/EditResourceServlet.java`; verified by 3 tests in `SecurityAndValidationTest.java`.

### Q49. How does `UploadedImageServlet` prevent Path Traversal and MIME-sniffing attacks when serving uploaded images?
- **Direct Answer:** When serving `/uploads/<fileName>`:
  1. `UploadedImageServlet` calls `ImageUploadUtil.resolveSafeUploadPath(uploadDir, fileName)`, which rejects any filename containing `..`, `/`, or `\`, normalizes the resolved path, and asserts `resolved.startsWith(base)`.
  2. It strictly maps only allowed image extensions to their MIME type (returning `403 Forbidden` for any non-image file).
  3. It sends `X-Content-Type-Options: nosniff` so browsers cannot MIME-sniff an image response as executable HTML/JavaScript.
- **Where in Our Code:** `controller/UploadedImageServlet.java`, `util/ImageUploadUtil.java` (`resolveSafeUploadPath`); tested in `SecurityAndValidationTest.imageUploadSavesValidPartWithUuidAndPreventsPathTraversal`.

---

## 8. Functional Workflows & Business Rules (Q50–Q54)

### Q50. Explain all 5 reservation statuses and every valid state transition in our system.
- **Direct Answer:**
  - `PENDING_APPROVAL` — initial state created by `createReservationAtomic` (blocks overlapping bookings immediately so no two users fight for the same pending slot).
    - → `APPROVED` (by Lab Admin/System Admin via `approveReservationAtomic`)
    - → `REJECTED` (by Lab Admin/System Admin via `rejectReservation`, mandatory `reason` — frees slot)
    - → `CANCELLED` (by owner before start time, or by Admin anytime via `cancelReservation` — frees slot)
  - `APPROVED` — confirmed booking.
    - → `COMPLETED` (by Lab Admin/System Admin via `completeReservation`)
    - → `CANCELLED` (by owner before start time, or by Admin anytime — frees slot)
  - `REJECTED`, `CANCELLED`, `COMPLETED` — terminal states; attempting to re-approve, re-reject, or cancel them throws `IllegalStateException`.
- **Where in Our Code:** `model/Reservation.java` (`STATUS_*`), `dao/ReservationDAO.java`, `controller/ReservationActionServlet.java`, `controller/CancelReservationServlet.java`.

### Q51. Why can't a regular user cancel a reservation after its start time, why can an Admin override it, and what happens to the time slot when a reservation is cancelled or rejected?
- **Direct Answer:** Regular users (`STUDENT`, `FACULTY`) are prevented from cancelling after `LocalDateTime.of(reservationDate, startTime)` has passed so they cannot retroactively erase historical bookings or hide no-shows after using a lab. Administrators (`isAdmin == true`) can override this for administrative corrections or emergencies. Whenever a reservation moves to `CANCELLED` or `REJECTED`, the slot becomes **immediately available** because all overlap queries (`createReservationAtomic`, `findUnavailableResourceIdsForSlot`) only block statuses `IN ('PENDING_APPROVAL', 'APPROVED')`.
- **Where in Our Code:** `dao/ReservationDAO.java` (`cancelReservation`, lines 395–406; `createReservationAtomic`, lines 131–134); tested in `ReservationWorkflowAndConcurrencyTest.fullReservationLifecycleApprovalCompletionRejectionAndCancellation`.

### Q52. How is the mandatory rejection reason enforced end-to-end?
- **Direct Answer:** Enforced at three layers:
  1. **Frontend:** `views/manage-reservations.jsp` + `initRejectToggles()` in `js/app.js` reveal a required rejection-reason input field before submitting `action=REJECT`.
  2. **Controller:** `ReservationActionServlet` checks `ValidationUtil.isNotBlank(reason)` and redirects with an error if blank.
  3. **DAO:** `ReservationDAO.rejectReservation` independently checks `ValidationUtil.isNotBlank(reason)` (throwing `IllegalArgumentException`), persists it to `reservations.rejection_reason`, and writes it to `reservation_approval_history.notes`.
- **Where in Our Code:** `controller/ReservationActionServlet.java` (lines 70–77), `dao/ReservationDAO.java` (`rejectReservation`, lines 301–349), `src/main/webapp/views/manage-reservations.jsp`.

### Q53. Explain all 4 resource availability statuses and how each affects browsing and booking.
- **Direct Answer:**
  - `AVAILABLE` — visible and bookable (subject to operating hours, maintenance schedules, overlaps, and `studentAccessible`).
  - `UNAVAILABLE` — temporarily unbookable; `createReservationAtomic` rejects bookings and `SearchByDateTimeStrategy` excludes it.
  - `UNDER_MAINTENANCE` — flagged for ongoing servicing; `createReservationAtomic` rejects bookings and `SearchByDateTimeStrategy` excludes it.
  - `INACTIVE` — retired/decommissioned; completely hidden from `STUDENT` search (`ResourceSearchContext`), detail (`ResourceDetailServlet`), and booking (`CreateReservationServlet`), excluded from `FacultyHomeServlet` previews, and rejected by `createReservationAtomic`.
- **Where in Our Code:** `model/Resource.java` (`STATUS_*`), `dao/ReservationDAO.java` (lines 109–112), `strategy/SearchByDateTimeStrategy.java` (line 50), `strategy/ResourceSearchContext.java` (line 67), `controller/ResourceStatusServlet.java`.

### Q54. How does the system compute resource utilization statistics, and how do Faculty privileges differ from Student privileges?
- **Direct Answer:**
  - **Utilization Statistics:** `ResourceDAO.getResourceUtilizationStats(resourceId)` (and `getAllResourceUtilizationStats()`) aggregates counts for every reservation status (`totalReservations`, `approvedCount`, `completedCount`, `pendingCount`, `rejectedCount`, `cancelledCount`) and sums `Duration.between(start, end).toMinutes() / 60.0` (rounded to 2 decimal places) across `APPROVED` and `COMPLETED` reservations into `totalApprovedHours`—displayed on `views/resource-history.jsp`. Computing duration in Java avoids MySQL-only `TIME_TO_SEC(TIMEDIFF(...))` dialect lock-in.
  - **Faculty vs Student:** Faculty members have their own `/faculty/home` dashboard (`FacultyHomeServlet`) supporting research and teaching reservations and **can view and book specialized restricted equipment** where `studentAccessible == false` (such as the `Scanning Electron Microscope (SEM-500)` in `campus_lab_db.sql`), whereas Students are restricted to `studentAccessible == true` and non-`INACTIVE` resources.
- **Where in Our Code:** `dao/ResourceDAO.java` (`getResourceUtilizationStats`, `getAllResourceUtilizationStats`), `controller/ResourceHistoryServlet.java`, `controller/FacultyHomeServlet.java`, `controller/StudentHomeServlet.java`.

---

## 9. Frontend — JSP, CSS & JavaScript (Q55–Q57)

### Q55. How do `add-resource.jsp` and `edit-resource.jsp` show type-specific fields dynamically, and why does `app.js` set `inp.disabled = !match` on hidden sections?
- **Direct Answer:** Both JSPs wrap each of the 4 type-specific fieldsets in `<div data-type-section="LABORATORY">` (and the other 3 constants). `initResourceTypeToggle()` in `js/app.js` listens to `#resourceTypeSelect`'s `change` event (and runs on `DOMContentLoaded`), toggling `.hidden` AND setting `inp.disabled = !match` on every `<input>`, `<select>`, and `<textarea>` inside non-matching sections. Setting `disabled = true` is crucial because HTML5 validation would otherwise block form submission on hidden `required` fields, and disabled inputs are omitted from the submitted form payload so stale fields from another resource type are never sent.
- **Where in Our Code:** `src/main/webapp/js/app.js` (`initResourceTypeToggle`, lines 20–40), `src/main/webapp/views/add-resource.jsp`, `src/main/webapp/views/edit-resource.jsp`.

### Q56. If JavaScript already validates image size (5 MB), file extensions, password match, and `startTime < endTime`, why validate them again on the server?
- **Direct Answer:** Client-side JavaScript validation (`initImageValidation`, `initTimeRangeValidation`, `initPasswordMatch` in `js/app.js`) exists purely for **immediate user experience (UX)**—giving instant feedback and image previews without a round-trip. It is **never a security boundary** because any user can disable JS or send requests directly with `curl`/Postman. Therefore every rule is re-enforced server-side in Servlets (`@MultipartConfig`, `ValidationUtil`, `ImageUploadUtil`), DAOs, and MySQL `CHECK`/`UNIQUE` constraints.
- **Where in Our Code:** `src/main/webapp/js/app.js`, `util/ValidationUtil.java`, `util/ImageUploadUtil.java`, `dao/ReservationDAO.java`, `campus_lab_db.sql`.

### Q57. How does `navbar.jsp` adapt to the 4 user roles, and how does the Faculty → Department cascading dropdown work?
- **Direct Answer:**
  - `views/includes/navbar.jsp` reads `loggedUser` and `userRole` from `session`, renders a role-colored badge (`Student`, `Faculty`, `Lab Admin`, `System Admin`), shows `Dashboard`, `Browse Resources`, `My Reservations`, and `Profile` to everyone, reveals `Manage Reservations` and `Maintenance` only when `isAdmin` (`LAB_ADMIN || SYSTEM_ADMIN`), and reveals `Users` and `Settings` only when `isSysAdmin` (`SYSTEM_ADMIN`).
  - `initFacultyDepartmentFilter()` in `js/app.js` binds any `<select data-dept-target="...">` faculty dropdown to its corresponding department `<select>`, matching each department `<option data-faculty="...">` against the selected faculty and hiding/disabling mismatched departments (resetting the selection if it is no longer valid).
- **Where in Our Code:** `src/main/webapp/views/includes/navbar.jsp`, `src/main/webapp/js/app.js` (`initFacultyDepartmentFilter`, lines 134–168).

---

## 10. Automated Testing & Live Demo Walkthrough (Q58–Q60)

### Q58. Map all 8 SE432 Section 8 testing requirements to our exact JUnit 5 test classes and methods.
- **Direct Answer:** All 8 required test areas are covered across **6 JUnit 5 test suites** (plus `InMemoryLabJdbcDriver`):

| # | SE432 Testing Requirement | Exact JUnit 5 Test Class & Methods |
|---|---|---|
| 1 | User registration, login, duplicate checks, profile update, block/unblock, password hashing | `UserAndAdminConfigDAOTest`: `registrationLoginDuplicateChecksAndPasswordVerification`, `profileUpdateBlockUnblockRoleChangeAndDelete`; `SecurityAndValidationTest`: `passwordHashingUsesUniqueSaltsAndVerifiesCorrectly`, `seededDemoAccountHashesMatchPassword123Bang` |
| 2 | Role-based access control & authorization | `RoleBasedAccessControlTest`: `publicRoutesBypassAuthenticationWhileProtectedRoutesRedirectToLogin`, `roleRouteMatrixEnforcedStrictlyAcrossAllFourRoles`, `blockedUserSessionIsInvalidatedImmediatelyOnNextRequest`, `studentAuthorizationAndLabAdminScopeHelpersEnforceBoundaries` |
| 3 | Resource creation via Factory Method Pattern | `FactoryMethodTest`: `getFactoryResolvesAllFourConcreteFactories`, `getFactoryRejectsNullBlankOrUnsupportedType`, `laboratoryFactoryCreatesLaboratoryResourceWithAllFields`, `computerWorkstationFactoryCreatesWorkstationResourceWithAllFields`, `scientificEquipmentFactoryCreatesEquipmentResourceWithAllFields`, `meetingRoomFactoryCreatesMeetingRoomResourceWithAllFields`; `ReservationWorkflowAndConcurrencyTest`: `resourceDaoPersistsAndReconstructsAllFourSubtypesViaFactory` |
| 4 | Resource search & filtering via Strategy Pattern | `SearchStrategyTest`: all 8 required strategies + Category + `combinedMultiCriteriaSearchAppliesAllRelevantStrategies` + `studentRoleAuthorizationHidesRestrictedAndInactiveResources` |
| 5 | Reservation submission, approval, rejection, completion, cancellation | `ReservationWorkflowAndConcurrencyTest`: `fullReservationLifecycleApprovalCompletionRejectionAndCancellation` |
| 6 | Prevention of overlapping reservations & maintenance conflicts | `ReservationWorkflowAndConcurrencyTest`: `preventsOverlappingReservationsMaintenanceConflictsAndOutOfHoursBookings`, `preventsApprovingOverlappingReservation` |
| 7 | Simultaneous concurrent reservation requests | `ReservationWorkflowAndConcurrencyTest`: `simultaneousConcurrentReservationRequestsAllowExactlyOneWinner` (12 threads via `ExecutorService` + `CountDownLatch`) |
| 8 | Database transaction integrity, rollback, validation & security | `ReservationWorkflowAndConcurrencyTest`: `databaseTransactionIntegrityRollsBackAtomicallyOnFailure`; `SecurityAndValidationTest`: `validationUtilChecksEmailsUniversityIdsRolesTimesAndEscapesHtml`, `imageUploadRejectsOversizedFilesOver5MB`, `imageUploadRejectsInvalidExtensionContentTypeAndSpoofedMagicBytes`, `imageUploadSavesValidPartWithUuidAndPreventsPathTraversal`; `RoleBasedAccessControlTest`: `allDaoSourceFilesUsePreparedStatementExclusively` |

- **Where in Our Code:** `src/test/java/com/campus/labreservation/*.java`.

### Q59. How does `InMemoryLabJdbcDriver` enable full DAO, concurrency, and rollback tests to run completely offline without MySQL?
- **Direct Answer:** `DBConnection.configure(driver, url, user, password)` allows tests to swap the JDBC target at runtime (and restore MySQL defaults in `@AfterEach` via `DBConnection.resetDefaults()`). `InMemoryLabJdbcDriver` implements `java.sql.Driver` (`jdbc:inmem-lab:<dbName>`) in pure Java with zero external dependencies, faithfully supporting `PreparedStatement`, `setAutoCommit(false)`, `commit()`, full snapshot `rollback()`, `FOR UPDATE` locking via `ReentrantLock`, unique/FK/cascade constraints, and `injectNextFailure(dbName, sqlSubstring)` to deterministically simulate mid-transaction SQL crashes for atomicity testing.
- **Where in Our Code:** `src/test/java/com/campus/labreservation/testutil/InMemoryLabJdbcDriver.java`, `src/main/java/com/campus/labreservation/util/DBConnection.java`.
- **Likely Professor Follow-Up:** *"Does production code use `InMemoryLabJdbcDriver`?"*  
  **Answer:** Never—it lives strictly under `src/test/java/` so it is never compiled into the production WAR (`target/event-system-1.0-SNAPSHOT.war`). Production uses `mysql-connector-j:8.3.0` via `DBConnection`'s MySQL defaults (or `DB_URL`/`DB_USER`/`DB_PASSWORD` overrides).

### Q60. Give a crisp 5-minute Live Grading Demo Script using our seeded demo accounts.
- **Direct Answer:** Import `campus_lab_db.sql` into MySQL, build with `.\mvnw.cmd clean test package`, deploy the WAR to Tomcat 9, and walk the evaluator through these 6 steps (all demo accounts share password `Password123!`, with one-click autofill buttons on `/login`):
  1. **Student Experience (`student@uni.edu`):**
     - Show `/student/home` and navigate to `/resources`. Point out that `Scanning Electron Microscope (SEM-500)` (`student_accessible = 0`) is **hidden** from Students!
     - Demonstrate **multi-criteria Strategy Pattern search** (e.g., Faculty = `Faculty of Computing & IT` + Equipment Specs = `RTX 4090` + Date & Time window).
     - Open `Software Engineering & Distributed Systems Lab` (`/resources/detail?id=1`), submit a future reservation (succeeds → `PENDING_APPROVAL` on `/reservations/my`), then try submitting an overlapping slot on the same date/time (blocked cleanly with overlap message!). Also try visiting `/admin/users` → HTTP `403 Forbidden`.
  2. **Faculty Experience (`faculty@uni.edu`):**
     - Log in as `faculty@uni.edu` → `/faculty/home`.
     - Visit `/resources` and point out that `Scanning Electron Microscope (SEM-500)` **IS visible** to Faculty. Submit a research reservation for it; demonstrate trying to book during its seeded maintenance window (`2026-12-20 09:00–12:00`) → blocked by maintenance conflict!
  3. **Lab Administrator Experience (`labadmin@uni.edu`):**
     - Show `/lab-admin/home` stats and pending count.
     - Open `/resources/add`: switch the Resource Type dropdown to show dynamic Factory Method fields toggling live, upload a valid image (and optionally show a `>5MB` or `.txt` file rejected immediately), and create a new resource.
     - Open `/reservations/manage`: **Approve** the student's pending reservation, **Reject** another with a reason, and click **View History** to show the atomic `reservation_approval_history` audit trail.
     - Open `/maintenance` to schedule a maintenance window and `/resources/history?id=1` to show utilization stats (`totalApprovedHours`).
  4. **Cancellation & Slot Release (back as `student@uni.edu`):**
     - Cancel the future reservation on `/reservations/my` → status becomes `CANCELLED`, approval history updates, and the slot is immediately re-bookable.
  5. **System Administrator Experience (`admin@uni.edu`):**
     - Open `/admin/home` (system-wide KPIs), `/admin/users` (block/unblock a user, edit roles; show self-block/self-delete prevention), and `/admin/settings` (Faculties, Departments, Resource Categories, System Settings tabs).
  6. **Automated Test Suite Proof:**
     - Run `.\mvnw.cmd test` in the terminal to show all 6 JUnit 5 suites passing—highlighting the **12-thread concurrent double-booking test** and **mid-transaction rollback tests**.
- **Where in Our Code:** Seeded accounts and sample data in `campus_lab_db.sql` (lines 285–394); demo autofill in `src/main/webapp/views/login.jsp` and `js/app.js` (`window.fillDemoAccount`).
