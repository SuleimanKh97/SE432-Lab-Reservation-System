# Code & Features Explanation — SE432 University Laboratory, Equipment & Specialized Facilities Reservation System

This guide explains **how every feature works end-to-end** (Part A) and **what every package and file in the repository does** (Part B). Every file path, class name, method signature, HTTP route, form parameter, SQL table/column, and JUnit 5 test cited here corresponds directly to the implementation in this repository.

---

## Table of Contents

- **Part A — Feature-by-Feature End-to-End Flows**
  1. [User Registration, Login, Session Management & Logout](#1-user-registration-login-session-management--logout)
  2. [Role-Based Access Control (RBAC) & User Profiles](#2-role-based-access-control-rbac--user-profiles)
  3. [Resource Management via Factory Method Pattern](#3-resource-management-via-factory-method-pattern)
  4. [Multi-Criteria Resource Search & Filtering via Strategy Pattern](#4-multi-criteria-resource-search--filtering-via-strategy-pattern)
  5. [Reservation Submission, Concurrency Control & Double-Booking Prevention](#5-reservation-submission-concurrency-control--double-booking-prevention)
  6. [Reservation Approval Workflow, Rejection, Completion & Cancellation](#6-reservation-approval-workflow-rejection-completion--cancellation)
  7. [Maintenance Scheduling & Availability Impact](#7-maintenance-scheduling--availability-impact)
  8. [System Admin Panel & Lab Admin Panel](#8-system-admin-panel--lab-admin-panel)
  9. [Automated Offline Testing Architecture](#9-automated-offline-testing-architecture)
- **Part B — Package-by-Package & File-by-File Code Guide**
  1. [`com.campus.labreservation.model` (13 classes)](#1-comcampuslabreservationmodel-13-classes)
  2. [`com.campus.labreservation.factory` (5 classes)](#2-comcampuslabreservationfactory-5-classes)
  3. [`com.campus.labreservation.strategy` (12 classes)](#3-comcampuslabreservationstrategy-12-classes)
  4. [`com.campus.labreservation.util` (4 classes)](#4-comcampuslabreservationutil-4-classes)
  5. [`com.campus.labreservation.dao` (5 classes)](#5-comcampuslabreservationdao-5-classes)
  6. [`com.campus.labreservation.filter` (1 class) & `com.campus.labreservation.controller` (27 classes)](#6-comcampuslabreservationfilter-1-class--comcampuslabreservationcontroller-27-classes)
  7. [`src/main/webapp/` (Config, Styles, JS, Navbar & 19 JSPs)](#7-srcmainwebapp-config-styles-js-navbar--19-jsps)
  8. [`campus_lab_db.sql` & `pom.xml`](#8-campus_lab_dbsql--pomxml)
  9. [`src/test/java/com/campus/labreservation/` (7 test files)](#9-srctestjavacomcampuslabreservation-7-test-files)

---

# Part A — Feature-by-Feature End-to-End Flows

Every HTTP request follows a consistent MVC pipeline:

```mermaid
flowchart LR
    Browser["Browser (JSP / HTML / app.js)"] --> Filter["AuthFilter (/*)"]
    Filter --> Servlet["Controller Servlet (@WebServlet)"]
    Servlet --> Patterns["Factory / Strategy / Util"]
    Servlet --> DAO["DAO Layer (PreparedStatement)"]
    DAO --> DB[("MySQL campus_lab_db")]
    Servlet --> View["JSP View (ValidationUtil.escapeHtml)"]
    View --> Browser
```

---

## 1. User Registration, Login, Session Management & Logout

### 1.1 Self-Registration Flow (`GET/POST /register`)
1. **View (`src/main/webapp/views/register.jsp`)**:
   - `GET /register` is whitelisted in `AuthFilter.isPublicPath("/register")`.
   - `RegisterServlet.doGet` loads `faculties` (`AdminConfigDAO.findAllFaculties()`) and `departments` (`AdminConfigDAO.findAllDepartments()`) and forwards to `/views/register.jsp`.
   - `app.js` runs `initFacultyDepartmentFilter()` (filters the department `<select>` by `data-faculty`) and `initPasswordMatch()` (checks minimum 6 characters and `password === confirmPassword` before submit).
2. **Controller (`RegisterServlet.doPost`)**:
   - Reads `fullName`, `email`, `password`, `confirmPassword`, `faculty`, `department`, `universityId`, and `role`.
   - Validates all inputs using `ValidationUtil.isNotBlank`, `isValidEmail`, `isValidUniversityId` (regex `^[A-Za-z0-9_-]{3,50}$`), and password length >= 6 matching `confirmPassword`.
   - **Privilege-escalation protection**: Calls `ValidationUtil.isValidSelfRegisterRole(role)`, which strictly permits only `STUDENT` or `FACULTY`. Crafted POST requests attempting to register as `LAB_ADMIN` or `SYSTEM_ADMIN` are rejected.
   - Checks uniqueness via `UserDAO.existsByEmail(email)` and `UserDAO.existsByUniversityId(universityId)` (also enforced in MySQL by `uq_users_email` and `uq_users_university_id`).
3. **Password Hashing (`PasswordUtil.hashPassword`)**:
   - Generates a cryptographically random 16-byte salt via `SecureRandom` and derives a 256-bit key using `PBKDF2WithHmacSHA256` with **65,536 iterations**.
   - Encodes the stored string as `pbkdf2:65536:<base64Salt>:<base64Hash>`.
4. **Persistence & Redirect**:
   - `UserDAO.createUser(user)` inserts the row into `users` with `PreparedStatement` (storing lowercase email and `blocked = 0`) and returns the generated ID.
   - Redirects via PRG (Post-Redirect-Get) to `/login?registered=true`.

### 1.2 Login & Session Creation Flow (`GET/POST /login`)
1. **View (`src/main/webapp/views/login.jsp`)**:
   - If a valid `loggedUser` already exists in session, redirects to `/home`.
   - Renders the sign-in form (`email`, `password`) plus 4 quick-fill demo account buttons (`student@uni.edu`, `faculty@uni.edu`, `labadmin@uni.edu`, `admin@uni.edu`, all with `Password123!`) powered by `window.fillDemoAccount(...)` in `app.js`.
2. **Controller (`LoginServlet.doPost`)**:
   - Validates email format and non-blank password.
   - Looks up the account via `UserDAO.findByEmail(email)` (`WHERE LOWER(email) = LOWER(?)`).
   - Verifies password via `PasswordUtil.verifyPassword(password, user.getPasswordHash())`, which decodes the stored salt/iterations, re-derives the PBKDF2 key, and compares bytes in **constant time** via `MessageDigest.isEqual(...)` to prevent timing attacks.
   - **Blocked account rejection**: Checks `user.isBlocked()` and rejects login with a clear error message.
   - **Session fixation mitigation**: Invalidates any existing `HttpSession` before creating a fresh `req.getSession(true)` and storing `loggedUser` (`User`) and `userRole` (`String`).
   - Redirects to `/home`, where `HomeServlet` dispatches by `userRole` to `/student/home`, `/faculty/home`, `/lab-admin/home`, or `/admin/home`.

### 1.3 Live Session Protection & Logout (`AuthFilter`, `LogoutServlet`, `web.xml`)
- `WEB-INF/web.xml` sets `<session-timeout>30</session-timeout>`, `<http-only>true</http-only>`, and `<tracking-mode>COOKIE</tracking-mode>`.
- On every protected request, `AuthFilter.doFilter` checks the session AND refreshes the user from the database (`userDAO.findById(loggedUser.getId())`):
  - If the user was deleted or `freshUser.isBlocked()` is `true`, `AuthFilter` immediately calls `session.invalidate()` and redirects to `/login?error=...`.
  - If a System Admin changed the user's role or department while logged in, `AuthFilter` updates `loggedUser` and `userRole` in the session automatically.
- `LogoutServlet` (`/logout`) supports GET/POST, calls `session.invalidate()`, and redirects to `/login?logout=true`.

---

## 2. Role-Based Access Control (RBAC) & User Profiles

### 2.1 Four-Role Route Matrix (`AuthFilter.isAuthorized`)
`AuthFilter` (`@WebFilter("/*")`) intercepts every request before any servlet runs:

| Route Pattern | Public? | Allowed Roles | Unauthorized Behavior |
| :--- | :---: | :--- | :--- |
| `/`, `/index.jsp`, `/login`, `/register`, `/css/*`, `/js/*`, `/uploads/*` | Yes | Anyone | Passed through `chain.doFilter` |
| `/home`, `/profile`, `/logout`, `/resources`, `/resources/detail`, `/reservations/create`, `/reservations/my`, `/reservations/cancel` | No | All 4 authenticated roles | Redirect `/login` if unauthenticated (plus per-servlet Student/owner checks) |
| `/student/*` | No | `STUDENT` | HTTP `403 Forbidden` |
| `/faculty/*` | No | `FACULTY` | HTTP `403 Forbidden` |
| `/lab-admin/*` | No | `LAB_ADMIN` | HTTP `403 Forbidden` |
| `/admin/*` | No | `SYSTEM_ADMIN` | HTTP `403 Forbidden` |
| `/resources/add`, `/resources/edit`, `/resources/delete`, `/resources/status`, `/resources/history`, `/reservations/manage`, `/reservations/action`, `/maintenance` | No | `LAB_ADMIN`, `SYSTEM_ADMIN` | HTTP `403 Forbidden` |

Beyond URL-level filtering, servlets enforce **object-level authorization** via `ControllerHelper`:
- `ControllerHelper.isStudentAllowedToAccess(user, resource)`: Blocks `STUDENT` users (HTTP `403`) from viewing (`/resources/detail`) or booking (`/reservations/create`) any resource with `studentAccessible == false` or `availabilityStatus == INACTIVE`.
- `ControllerHelper.canManageResource(user, resource)`: Allows `SYSTEM_ADMIN` to manage any resource, while `LAB_ADMIN` may only manage resources where `managedByLabAdminId == user.getId()` **or** `user.getDepartment()` matches `resource.getDepartment()` (case-insensitive).

### 2.2 User Profile Management (`GET/POST /profile`)
1. `ProfileServlet.doGet` loads `faculties` and `departments` and forwards to `/views/profile.jsp` (email and role are displayed read-only).
2. `ProfileServlet.doPost` validates `fullName`, `universityId`, and checks duplicate University ID excluding the current user (`UserDAO.existsByUniversityIdExcludingUser(universityId, loggedUser.getId())`).
3. If `newPassword` is supplied, the servlet fetches the fresh DB record, verifies `currentPassword` via `PasswordUtil.verifyPassword`, checks `newPassword.length() >= 6`, and hashes it via `PasswordUtil.hashPassword`.
4. `UserDAO.updateProfile(toUpdate)` updates `full_name`, `faculty`, `department`, `university_id` (and `password_hash` only if non-blank).
5. Refreshes `loggedUser` and `userRole` in `HttpSession` and renders `/views/profile.jsp` with a `success` message.

---

## 3. Resource Management via Factory Method Pattern

### 3.1 Factory Method Creation & Editing (`AddResourceServlet`, `EditResourceServlet`)
1. **Dynamic Form UI (`views/add-resource.jsp` & `views/edit-resource.jsp`)**:
   - Both forms use `enctype="multipart/form-data"` and include `<select id="resourceTypeSelect" name="resourceType">` (`LABORATORY`, `COMPUTER_WORKSTATION`, `SCIENTIFIC_EQUIPMENT`, `MEETING_ROOM`).
   - `app.js` (`initResourceTypeToggle()`) toggles visibility of the four `[data-type-section]` panels and disables inputs in hidden panels so only relevant subtype fields are submitted.
   - `initImageValidation()` checks image extension (`.jpg`, `.jpeg`, `.png`, `.gif`, `.webp`), MIME prefix `image/`, and size <= 5 MB on the client, and displays a live `FileReader` preview.
2. **Server-Side Multipart Handling & Security**:
   - Both `AddResourceServlet` (`/resources/add`) and `EditResourceServlet` (`/resources/edit`) declare `@MultipartConfig(maxFileSize = 5242880, maxRequestSize = 6291456)`.
   - `AddResourceServlet.collectResourceParams(req)` gathers all common + type-specific fields into a `Map<String, String>`. Because HTML checkboxes are omitted when unchecked, it explicitly writes `"studentAccessible"` as `"true"` or `"false"` so `ResourceFactory` never mistakenly defaults an unchecked box to `true`.
   - If `imageFile` part is non-empty, `ImageUploadUtil.validateAndSave(imagePart, uploadDir)` enforces:
     1. Byte stream cap `<= 5 MB` (`MAX_IMAGE_SIZE_BYTES = 5L * 1024 * 1024`).
     2. Filename sanitization and extension whitelist (`.jpg`, `.jpeg`, `.png`, `.gif`, `.webp`).
     3. Content-Type whitelist (`image/jpeg`, `image/jpg`, `image/png`, `image/gif`, `image/webp`).
     4. **Binary magic-byte verification** (`FF D8 FF` for JPEG, `89 50 4E 47 0D 0A 1A 0A` for PNG, `GIF87a`/`GIF89a` for GIF, `RIFF....WEBP` for WebP) so renamed scripts/HTML files are rejected.
     5. Saves under a random `UUID.randomUUID() + ext` filename inside `ControllerHelper.resolveUploadDir(getServletContext())`.
   - In `EditResourceServlet`, if no new file is uploaded, `existing.getImagePath()` is preserved.
   - Both servlets catch `IllegalStateException` (container-level >5MB upload rejection) and `IllegalArgumentException` and show a clean inline error on the form.
3. **Factory Method Instantiation (`ResourceFactory`)**:
   - Servlets call `ResourceFactory.getFactory(resourceType).createResource(params)` — they never write `new LaboratoryResource()` or `if/else` subtype construction.
   - Each concrete factory (`LaboratoryFactory`, `ComputerWorkstationFactory`, `ScientificEquipmentFactory`, `MeetingRoomFactory`) instantiates its concrete `Resource` subclass, calls `populateCommonFields(...)`, and maps its subtype fields.
   - For `LAB_ADMIN`, `AddResourceServlet` sets `managedByLabAdminId` to `loggedUser.getId()`.
4. **Transactional Class Table Inheritance Persistence (`ResourceDAO`)**:
   - `ResourceDAO.createResource(resource)` opens a transaction (`setAutoCommit(false)`), inserts into `resources`, captures `RETURN_GENERATED_KEYS`, inserts the matching row into `laboratories`, `computer_workstations`, `scientific_equipment`, or `meeting_rooms`, and commits. On any failure, it resets `resource.setId(0)` and rolls back so no orphan base row is ever left behind.
   - `ResourceDAO.updateResource(resource)` updates `resources`, cleans up any old subtype row if the resource type changed, and upserts the current subtype row transactionally.
   - On reads (`findById`, `findAll`, `findByLabAdminOrDepartment`), `ResourceDAO` executes a 4-way `LEFT JOIN` across all subtype tables and reconstructs the concrete subclass using `ResourceFactory.getFactory(type).createResource(params)`.

### 3.2 Safe Image Serving (`GET /uploads/*`)
- `UploadedImageServlet` extracts `fileName` from `req.getPathInfo()` and passes it to `ImageUploadUtil.resolveSafeUploadPath(uploadDir, fileName)`, which rejects `..`, `/`, and `\` and verifies `resolved.startsWith(base)`.
- Validates the extension maps to an allowed image MIME type, sets `X-Content-Type-Options: nosniff` and `Cache-Control: public, max-age=86400`, and streams the file bytes.

### 3.3 Status Updates, Deletion & Utilization History
- `ResourceStatusServlet` (`POST /resources/status`): Validates `availabilityStatus` (`AVAILABLE`, `UNAVAILABLE`, `UNDER_MAINTENANCE`, `INACTIVE`), enforces `ControllerHelper.canManageResource`, and calls `ResourceDAO.updateAvailabilityStatus(id, status)`.
- `DeleteResourceServlet` (`POST /resources/delete`): Enforces `ControllerHelper.canManageResource` and deletes via `ResourceDAO.deleteResource(id)` (database `ON DELETE CASCADE` removes subtype, reservation, history, and maintenance rows).
- `ResourceHistoryServlet` (`GET /resources/history?id=`): Enforces `ControllerHelper.canManageResource`, loads utilization metrics (`ResourceDAO.getResourceUtilizationStats(id)` returning `totalReservations`, `approvedCount`, `completedCount`, `pendingCount`, `rejectedCount`, `cancelledCount`, and `totalApprovedHours` summed over `APPROVED` + `COMPLETED` reservations), full reservation history, and maintenance history, then forwards to `/views/resource-history.jsp`.

---

## 4. Multi-Criteria Resource Search & Filtering via Strategy Pattern

### End-to-End Search Trace (`GET /resources`)
1. **View (`views/resources.jsp`)**:
   - Renders a 12-field search form targeting `GET /resources`: `name`, `resourceType`, `faculty`, `department`, `location`, `availabilityStatus`, `minCapacity`, `category`, `equipmentSpecs`, `date`, `startTime`, `endTime`.
   - `app.js` validates `startTime < endTime` on the client (`data-validate-time`) and links the Faculty and Department dropdowns (`data-dept-target="sDept"`).
2. **Controller (`ResourceListServlet.doGet`)**:
   - Populates a `ResourceSearchCriteria` object with all query parameters plus `userRole` from session.
   - **Decoupled Date/Time Conflict Lookup**: If `date`, `startTime`, and `endTime` are all provided and `ValidationUtil.isValidTimeRange(startTime, endTime)` passes, the servlet queries `ReservationDAO.findUnavailableResourceIdsForSlot(date, startTime, endTime)` — returning the `Set<Integer>` of resource IDs that have either an overlapping active reservation (`PENDING_APPROVAL`/`APPROVED`) OR an overlapping active maintenance window (`SCHEDULED`/`IN_PROGRESS`) — and injects that set into `criteria.setUnavailableResourceIds(...)`. This keeps the Strategy package 100% decoupled from JDBC and easily unit-testable!
   - Fetches all resources via `ResourceDAO.findAll()`.
   - Calls `ResourceSearchContext.buildDefaultCombinedContext(criteria)` to dynamically register every applicable strategy, then runs `searchContext.executeSearch(allResources, criteria)`.
3. **Strategy Execution (`ResourceSearchContext.executeSearch`)**:
   - **Step 1 — Mandatory Student Authorization Gate**: If `User.ROLE_STUDENT.equalsIgnoreCase(criteria.getUserRole())`, automatically filters out any resource where `!r.isStudentAccessible()` or `STATUS_INACTIVE`.
   - **Step 2 — Chained Strategy Pipeline**: Runs each registered `ResourceSearchStrategy.filter(current, criteria)` sequentially:
     1. `SearchByNameStrategy` — case-insensitive substring match on `name`.
     2. `SearchByTypeStrategy` — case-insensitive exact match on `resourceType`.
     3. `SearchByFacultyDepartmentStrategy` — case-insensitive match on `faculty` and/or `department`.
     4. `SearchByLocationStrategy` — case-insensitive substring match on `location`.
     5. `SearchByAvailabilityStrategy` — case-insensitive exact match on `availabilityStatus`.
     6. `SearchByDateTimeStrategy` — requires `STATUS_AVAILABLE`, checks `!criteria.isResourceUnavailable(r.getId())`, and verifies `isWithinOperatingHours(r.getOperatingHours(), startTime, endTime)` (parsing `HH:mm-HH:mm`).
     7. `SearchByCapacityStrategy` — compares `r.getEffectiveCapacity() >= minCapacity` (polymorphically considering `availableWorkstations` for Labs and `seatingCapacity` for Meeting Rooms).
     8. `SearchByEquipmentSpecsStrategy` — case-insensitive substring match against polymorphic `r.getSpecsSearchText()` (CPU/GPU/software/OS, model/serial/training, lab activities, room AV facilities) OR `r.getDescription()`.
     9. `SearchByCategoryStrategy` — case-insensitive substring match on `category`.
4. **Response**:
   - Sets `resources`, `criteria`, `faculties`, `departments`, and `categories` on the request and forwards to `/views/resources.jsp`.

---

## 5. Reservation Submission, Concurrency Control & Double-Booking Prevention

This is the core data-integrity engine of the application.

```mermaid
sequenceDiagram
    participant User as Browser (resource-detail.jsp)
    participant Servlet as CreateReservationServlet
    participant DAO as ReservationDAO
    participant Lock as In-JVM RESOURCE_LOCKS
    participant DB as MySQL (InnoDB TX)

    User->>Servlet: POST /reservations/create (resourceId, date, start, end, purpose)
    Servlet->>Servlet: Validate inputs, date >= today, start < end, Student auth
    Servlet->>DAO: createReservationAtomic(reservation)
    DAO->>Lock: synchronized(RESOURCE_LOCKS.computeIfAbsent(resourceId))
    DAO->>DB: setAutoCommit(false)
    DAO->>DB: SELECT id, availability_status, operating_hours FROM resources WHERE id=? FOR UPDATE
    DAO->>DAO: Check AVAILABLE & isWithinOperatingHours(...)
    DAO->>DB: SELECT COUNT(*) FROM maintenance_schedules (SCHEDULED/IN_PROGRESS overlap)
    DAO->>DB: SELECT COUNT(*) FROM reservations (PENDING_APPROVAL/APPROVED overlap)
    alt Any conflict or failure
        DAO->>DB: ROLLBACK
        DAO-->>Servlet: throw IllegalStateException
        Servlet-->>User: Redirect /resources/detail?id=...&error=...
    else Slot is free
        DAO->>DB: INSERT INTO reservations (status='PENDING_APPROVAL')
        DAO->>DB: INSERT INTO reservation_approval_history (NULL -> PENDING_APPROVAL)
        DAO->>DB: COMMIT
        DAO-->>Servlet: generated reservation ID
        Servlet-->>User: Redirect /reservations/my?success=submitted
    end
```

### Step-by-Step Breakdown
1. **Controller Validation (`CreateReservationServlet.doPost`)**:
   - Validates `resourceId`, parses `LocalDate` / `LocalTime`, rejects dates before `LocalDate.now()`, checks `ValidationUtil.isValidTimeRange(startTime, endTime)`, and enforces `ControllerHelper.isStudentAllowedToAccess(loggedUser, resource)` (returns HTTP `403` if a student attempts to book a restricted or inactive resource).
2. **Two-Layer Locking (`ReservationDAO.createReservationAtomic`)**:
   - **Layer 1 (In-JVM Lock)**: Acquires `synchronized (getResourceLock(r.getResourceId()))` using a static `ConcurrentHashMap<Integer, Object> RESOURCE_LOCKS`. Two requests for *different* resources run in parallel without blocking each other; concurrent threads targeting the *same* resource serialize cleanly.
   - **Layer 2 (Database Row Lock + Explicit Transaction)**: Opens a connection with `conn.setAutoCommit(false)` and executes:
     ```sql
     SELECT id, availability_status, operating_hours FROM resources WHERE id = ? FOR UPDATE
     ```
     This protects against double bookings even across multiple JVM/Tomcat nodes or external DB clients.
3. **Atomic Conflict Verification Inside the Transaction**:
   - **Resource Availability Check**: Must be `AVAILABLE` (rejects `UNAVAILABLE`, `UNDER_MAINTENANCE`, `INACTIVE`).
   - **Operating Hours Check**: Calls `SearchByDateTimeStrategy.isWithinOperatingHours(operatingHours, startTime, endTime)`.
   - **Maintenance Conflict Check**:
     ```sql
     SELECT COUNT(*) FROM maintenance_schedules
     WHERE resource_id = ? AND maintenance_date = ?
       AND status IN ('SCHEDULED', 'IN_PROGRESS')
       AND start_time < ? AND end_time > ?
     ```
   - **Reservation Overlap Check**:
     ```sql
     SELECT COUNT(*) FROM reservations
     WHERE resource_id = ? AND reservation_date = ?
       AND status IN ('PENDING_APPROVAL', 'APPROVED')
       AND start_time < ? AND end_time > ?
     ```
     Using strict inequalities (`existing.start_time < new.end_time AND existing.end_time > new.start_time`) catches exact, partial, and encompassing overlaps while cleanly allowing **back-to-back** slots (e.g., `10:00–12:00` and `12:00–14:00`).
4. **Atomic Persistence & Audit Trail**:
   - Inserts into `reservations` with `status = 'PENDING_APPROVAL'`.
   - Inserts the initial row into `reservation_approval_history` (`previous_status = NULL`, `new_status = 'PENDING_APPROVAL'`, `action_by = userId`, `notes = 'Reservation submitted'`).
   - Calls `conn.commit()`. Any `SQLException` or `RuntimeException` triggers `rollbackQuietly(conn)` so neither row is persisted partially.

---

## 6. Reservation Approval Workflow, Rejection, Completion & Cancellation

### Reservation Lifecycle State Machine

```mermaid
stateDiagram-v2
    [*] --> PENDING_APPROVAL : User submits (/reservations/create)
    PENDING_APPROVAL --> APPROVED : Admin APPROVE (approveReservationAtomic)
    PENDING_APPROVAL --> REJECTED : Admin REJECT (requires reason)
    PENDING_APPROVAL --> CANCELLED : Owner (before start) or Admin CANCEL
    APPROVED --> COMPLETED : Admin COMPLETE
    APPROVED --> CANCELLED : Owner (before start) or Admin CANCEL
    REJECTED --> [*]
    CANCELLED --> [*]
    COMPLETED --> [*]
```

Every transition atomically inserts a row into `reservation_approval_history` within the same database transaction.

### Key Workflows
1. **Viewing Own Bookings (`GET /reservations/my`)**:
   - `MyReservationsServlet` loads `ReservationDAO.findByUserId(loggedUser.getId())` and populates `historyMap` (`Map<Integer, List<ReservationApprovalHistory>>`).
   - `views/my-reservations.jsp` renders status badges, rejection reasons (if `REJECTED`), collapsible audit logs (`data-history-toggle`), and a Cancel button shown only when status is `PENDING_APPROVAL`/`APPROVED` and `LocalDateTime.of(date, startTime).isAfter(now)`.
2. **User Cancellation (`POST /reservations/cancel`)**:
   - `CancelReservationServlet` calls `ReservationDAO.cancelReservation(reservationId, loggedUser.getId(), loggedUser.isAdmin())`.
   - Inside a `FOR UPDATE` transaction, `ReservationDAO`:
     - Verifies current status is `PENDING_APPROVAL` or `APPROVED`.
     - If `!isAdmin`: verifies `ownerId == actorId` (throws `SecurityException` -> servlet sends HTTP `403`) AND `slotStart.isAfter(LocalDateTime.now())` (throws `IllegalStateException` if already started/past).
     - Updates status to `CANCELLED`, records history, and commits. Because overlap queries only check `PENDING_APPROVAL` and `APPROVED`, the cancelled slot is **immediately available** for re-booking.
3. **Admin Approval Queue (`GET /reservations/manage`, `POST /reservations/action`)**:
   - `ManageReservationsServlet` loads `resources` and `reservations` scoped to `LAB_ADMIN` (`findForLabAdmin`) or all records for `SYSTEM_ADMIN` (`findAll`), applies optional `status` and `resourceId` query filters, builds `historyMap`, and forwards to `/views/manage-reservations.jsp`.
   - `ReservationActionServlet` reads `reservationId`, `action` (`APPROVE`, `REJECT`, `COMPLETE`, `CANCEL`), and `reason`/`notes`.
   - Verifies `ControllerHelper.canManageResource(loggedUser, resource)` (HTTP `403` if a Lab Admin attempts to act on another department's unassigned resource).
   - **APPROVE (`approveReservationAtomic`)**: Acquires the same per-resource `RESOURCE_LOCKS` monitor and locks `resources WHERE id = ? FOR UPDATE` **before** `reservations WHERE id = ? FOR UPDATE` (consistent lock ordering prevents deadlocks with `createReservationAtomic`!). Re-verifies `PENDING_APPROVAL`, re-checks no other `APPROVED` reservation overlaps, re-checks no active maintenance overlaps, sets `status = 'APPROVED'` and `approved_by = adminId`, logs history, and commits.
   - **REJECT (`rejectReservation`)**: Requires non-blank `reason` (`IllegalArgumentException` if blank), updates `status = 'REJECTED'` and `rejection_reason`, logs history.
   - **COMPLETE (`completeReservation`)**: Requires `APPROVED` status, transitions to `COMPLETED`, logs history.
   - **CANCEL (`cancelReservation(..., true)`)**: Admin override can cancel any `PENDING_APPROVAL`/`APPROVED` reservation regardless of owner or start time.

---

## 7. Maintenance Scheduling & Availability Impact

1. **View & Queue (`GET /maintenance`)**:
   - `MaintenanceServlet.doGet` loads managed `resources` and `maintenanceList` (`findForLabAdmin` for `LAB_ADMIN`, `findAll` for `SYSTEM_ADMIN`) and forwards to `/views/maintenance.jsp`.
2. **CRUD Operations (`POST /maintenance`)**:
   - `action=create`: Validates `resourceId`, `maintenanceDate`, `startTime < endTime`, `reason`, checks `ControllerHelper.canManageResource(loggedUser, resource)`, and inserts via `MaintenanceDAO.createSchedule(schedule)` with status `SCHEDULED` and `scheduledBy = loggedUser.getId()`.
   - `action=status`: Validates status (`SCHEDULED`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`), checks resource scope, calls `MaintenanceDAO.updateStatus(id, status)`.
   - `action=delete`: Checks resource scope, calls `MaintenanceDAO.deleteSchedule(id)`.
3. **Automatic Availability Impact**:
   - Any maintenance window in `SCHEDULED` or `IN_PROGRESS` status automatically:
     - Blocks new bookings in `ReservationDAO.createReservationAtomic`.
     - Blocks approving an overlapping pending booking in `ReservationDAO.approveReservationAtomic`.
     - Excludes the resource from `SearchByDateTimeStrategy` results via `ReservationDAO.findUnavailableResourceIdsForSlot`.
     - Appears on `/resources/detail` and `/resources/history` so users and admins see upcoming downtime.

---

## 8. System Admin Panel & Lab Admin Panel

### Lab Admin Panel (`/lab-admin/home` + scoped admin routes)
- `LabAdminHomeServlet` loads managed resources (`ResourceDAO.findByLabAdminOrDepartment`), filters pending reservation requests (`pendingReservations`), loads upcoming maintenance (`MaintenanceDAO.findForLabAdmin`), and loads scoped reservation summary stats (`ReservationDAO.getReservationSummaryStats(user.getId(), user.getDepartment())`).
- Lab Admins can add/edit/delete/change status/view history for their own or department's resources, approve/reject/complete/cancel reservations for those resources, and manage maintenance schedules for those resources. They receive HTTP `403` on `/admin/*` or on resources outside their scope.

### System Admin Panel (`/admin/home`, `/admin/users`, `/admin/users/edit`, `/admin/settings`)
- **Dashboard (`SystemAdminHomeServlet` -> `/admin/home`)**: Aggregates `totalUsers`, `blockedUsers`, `totalResources`, `facultiesCount`, `departmentsCount`, and system-wide reservation counts by status (`stats` / `reservationStats`).
- **User Management (`AdminUsersServlet` -> `/admin/users`)**: Lists all users; POST handles `action=block`, `unblock`, `delete`, and `role`. Strictly blocks self-modification (`targetUserId == loggedUser.getId()`).
- **Edit User (`EditUserServlet` -> `/admin/users/edit`)**: Full edit form for `fullName`, `email`, `universityId`, `role`, `faculty`, `department`, and `blocked`. Checks uniqueness (`existsByEmailExcludingUser`, `existsByUniversityIdExcludingUser`), prevents self-blocking or self-demotion from `SYSTEM_ADMIN`, persists via `UserDAO.updateUserByAdmin`, and refreshes session if editing self.
- **System Configuration (`AdminSettingsServlet` -> `/admin/settings`)**: Four tabbed sections in `views/admin-settings.jsp` (tabs driven by `initTabs()` in `app.js` with URL hash persistence):
  - Faculties (`addFaculty`, `deleteFaculty`)
  - Departments (`addDepartment`, `deleteDepartment`)
  - Resource Categories (`addCategory`, `deleteCategory`)
  - System Settings (`saveSetting` -> transactional `AdminConfigDAO.upsertSetting(key, value, description)`)

---

## 9. Automated Offline Testing Architecture

To guarantee every SE432 Section 8 test requirement can execute offline without requiring a live MySQL instance or external Maven downloads:
- `DBConnection.configure(driver, url, user, password)` redirects all production DAOs to a test JDBC driver; `DBConnection.resetDefaults()` restores MySQL defaults in `@AfterEach`.
- `InMemoryLabJdbcDriver` (`src/test/java/com/campus/labreservation/testutil/InMemoryLabJdbcDriver.java`) implements `java.sql.Driver` for `jdbc:inmem-lab:<dbName>`:
  - Stores all 13 tables in memory with auto-increment sequences, unique constraints (`email`, `university_id`, `faculty.name`, etc.), and cascade deletes.
  - Uses a fair `ReentrantLock(true)` and full deep-copy snapshots on `setAutoCommit(false)` so `commit()` publishes changes and `rollback()` restores the exact pre-transaction state.
  - Provides `InMemoryLabJdbcDriver.injectNextFailure(dbName, sqlSubstring)` to throw a one-shot `SQLException` mid-transaction (e.g., on `INSERT INTO laboratories` or `INSERT INTO reservation_approval_history`) to prove true atomic rollback in `ResourceDAO` and `ReservationDAO`.
- **Six JUnit 5 suites** cover Factory Method, all 8+1 Strategy classes + Student authorization, Security/PBKDF2/Validation/Image Upload, User & AdminConfig DAOs, Reservation workflow + 12-thread concurrent booking race (`ExecutorService` + `CountDownLatch`) + rollback atomicity, and `AuthFilter` RBAC + live blocked-user session invalidation + static `PreparedStatement`-only audit.

---

# Part B — Package-by-Package & File-by-File Code Guide

Total codebase inventory: **67 main Java files**, **19 JSP pages + 1 shared JSP include (`navbar.jsp`)**, **1 CSS stylesheet**, **1 JS script**, **`web.xml`**, **`pom.xml`**, **`campus_lab_db.sql`**, and **7 test Java files**.

---

## 1. `com.campus.labreservation.model` (13 classes)

Path: `src/main/java/com/campus/labreservation/model/`

| File | Purpose & Key Members | Design Rationale |
| :--- | :--- | :--- |
| `User.java` | Constants `ROLE_STUDENT`, `ROLE_FACULTY`, `ROLE_LAB_ADMIN`, `ROLE_SYSTEM_ADMIN`. Fields: `id`, `fullName`, `email`, `passwordHash`, `role`, `faculty`, `department`, `universityId`, `blocked`, `createdAt`. Helpers: `isStudent()`, `isFaculty()`, `isLabAdmin()`, `isSystemAdmin()`, `isAdmin()`. | Centralizes role constants and boolean helpers so filters, servlets, and JSPs avoid scattered string comparisons. |
| `Resource.java` | Abstract base class. Type constants (`TYPE_LABORATORY`, `TYPE_COMPUTER_WORKSTATION`, `TYPE_SCIENTIFIC_EQUIPMENT`, `TYPE_MEETING_ROOM`) and status constants (`STATUS_AVAILABLE`, `STATUS_UNAVAILABLE`, `STATUS_UNDER_MAINTENANCE`, `STATUS_INACTIVE`). Common fields: `id`, `name`, `description`, `resourceType`, `category`, `faculty`, `department`, `location`, `capacity`, `availabilityStatus`, `operatingHours`, `imagePath`, `studentAccessible`, `managedByLabAdminId`, `createdAt`. Abstract methods `getSpecificSummary()` and `getSpecsSearchText()`, plus overridable `getEffectiveCapacity()` and helper `getResourceTypeDisplayName()`. | Enables polymorphic display summaries, specification searching, and capacity filtering across all 4 resource types without `instanceof` branching in search strategies. |
| `LaboratoryResource.java` | Extends `Resource` (`TYPE_LABORATORY`). Fields: `labNumber`, `labSupervisor`, `availableWorkstations`, `supportedActivities`. Overrides `getEffectiveCapacity()` (max of `capacity` and `availableWorkstations`), `getSpecificSummary()`, and `getSpecsSearchText()`. | Encapsulates laboratory-specific attributes cleanly in its own subtype model. |
| `ComputerWorkstationResource.java` | Extends `Resource` (`TYPE_COMPUTER_WORKSTATION`). Fields: `computerSpecs`, `installedSoftware`, `operatingSystem`. Overrides `getSpecificSummary()` and `getSpecsSearchText()`. | Makes GPU/RAM/OS/installed software searchable through `SearchByEquipmentSpecsStrategy`. |
| `ScientificEquipmentResource.java` | Extends `Resource` (`TYPE_SCIENTIFIC_EQUIPMENT`). Fields: `equipmentModel`, `serialNumber`, `usageInstructions`, `requiredTraining`. Overrides `getSpecificSummary()` and `getSpecsSearchText()`. | Captures safety training prerequisites and model/serial metadata for specialized lab instruments. |
| `MeetingRoomResource.java` | Extends `Resource` (`TYPE_MEETING_ROOM`). Fields: `roomNumber`, `seatingCapacity`, `availableFacilities`. Overrides `getEffectiveCapacity()` (max of `capacity` and `seatingCapacity`), `getSpecificSummary()`, and `getSpecsSearchText()`. | Supports seating capacity queries even when only `seatingCapacity` is entered. |
| `Reservation.java` | Status constants: `STATUS_PENDING_APPROVAL`, `STATUS_APPROVED`, `STATUS_REJECTED`, `STATUS_CANCELLED`, `STATUS_COMPLETED`. Core fields: `id`, `userId`, `resourceId`, `reservationDate` (`LocalDate`), `startTime` (`LocalTime`), `endTime` (`LocalTime`), `purpose`, `status`, `rejectionReason`, `approvedBy`, `createdAt`, `updatedAt`. Joined display fields: `userName`, `userEmail`, `userRole`, `resourceName`, `resourceType`, `resourceLocation`, `faculty`, `department`. | Carries both normalized persistence fields and joined view attributes to avoid N+1 queries in JSP tables. |
| `MaintenanceSchedule.java` | Status constants: `STATUS_SCHEDULED`, `STATUS_IN_PROGRESS`, `STATUS_COMPLETED`, `STATUS_CANCELLED`. Fields: `id`, `resourceId`, `scheduledBy`, `maintenanceDate`, `startTime`, `endTime`, `reason`, `status`, `createdAt`, plus joined `resourceName` and `scheduledByName`. | Models resource downtime windows enforced during booking and approval. |
| `ReservationApprovalHistory.java` | Fields: `id`, `reservationId`, `actionBy`, `previousStatus`, `newStatus`, `notes`, `actionAt`, plus joined `actionByName`. | Provides an immutable audit trail of every reservation status transition. |
| `Faculty.java` | Fields: `id`, `name`. | Represents configurable university faculties managed by System Admin. |
| `Department.java` | Fields: `id`, `facultyId`, `name`, `facultyName`. | Represents departments linked to a parent faculty (`faculty_id` FK). |
| `ResourceCategory.java` | Fields: `id`, `name`, `description`. | Represents configurable resource categories for classification and filtering. |
| `SystemSetting.java` | Fields: `settingKey`, `settingValue`, `description`. | Represents institutional policy key-value pairs stored in `system_settings`. |

---

## 2. `com.campus.labreservation.factory` (5 classes)

Path: `src/main/java/com/campus/labreservation/factory/`

| File | Key Methods & Responsibilities | Design Rationale |
| :--- | :--- | :--- |
| `ResourceFactory.java` | Abstract creator declaring `public abstract Resource createResource(Map<String, String> params)`. Provides protected `populateCommonFields(Resource, Map)`, `getTrimmed(Map, String)`, `parseIntOrNull(Map, String)`, and static dispatchers `getFactory(String resourceType)` and `create(String resourceType, Map<String, String>)`. | Eliminates repeated common-field mapping and centralizes factory resolution for both Servlets (`AddResourceServlet`, `EditResourceServlet`) and `ResourceDAO` row hydration. |
| `LaboratoryFactory.java` | Extends `ResourceFactory`. Instantiates `LaboratoryResource` and maps `labNumber`, `labSupervisor`, `availableWorkstations`, `supportedActivities`. | Concrete creator for `LABORATORY`. |
| `ComputerWorkstationFactory.java` | Extends `ResourceFactory`. Instantiates `ComputerWorkstationResource` and maps `computerSpecs`, `installedSoftware`, `operatingSystem`. | Concrete creator for `COMPUTER_WORKSTATION`. |
| `ScientificEquipmentFactory.java` | Extends `ResourceFactory`. Instantiates `ScientificEquipmentResource` and maps `equipmentModel`, `serialNumber`, `usageInstructions`, `requiredTraining`. | Concrete creator for `SCIENTIFIC_EQUIPMENT`. |
| `MeetingRoomFactory.java` | Extends `ResourceFactory`. Instantiates `MeetingRoomResource` and maps `roomNumber`, `seatingCapacity`, `availableFacilities`. | Concrete creator for `MEETING_ROOM`. |

---

## 3. `com.campus.labreservation.strategy` (12 classes)

Path: `src/main/java/com/campus/labreservation/strategy/`

| File | Key Methods & Behavior |
| :--- | :--- |
| `ResourceSearchStrategy.java` | Functional interface declaring `List<Resource> filter(List<Resource> resources, ResourceSearchCriteria criteria)`. |
| `ResourceSearchCriteria.java` | Value object holding all filter parameters (`name`, `resourceType`, `faculty`, `department`, `location`, `availabilityStatus`, `date`, `startTime`, `endTime`, `minCapacity`, `equipmentSpecs`, `category`, `userRole`) plus `unavailableResourceIds` (`Set<Integer>`) and optional `unavailableResourcePredicate` (`Predicate<Integer>`), queried via `isResourceUnavailable(int)` and `hasUnavailableConstraints()`. |
| `ResourceSearchContext.java` | Context supporting single strategy (`setStrategy`), multi-criteria chaining (`addStrategy`, `clearStrategies`, `getStrategies`), `executeSearch(List<Resource>, ResourceSearchCriteria)` (which always applies Student role authorization first), and static `buildDefaultCombinedContext(criteria)` to auto-register every active strategy. |
| `SearchByNameStrategy.java` | Case-insensitive partial match on `resource.getName()`. |
| `SearchByTypeStrategy.java` | Case-insensitive exact match on `resource.getResourceType()`. |
| `SearchByFacultyDepartmentStrategy.java` | Case-insensitive substring match on `faculty`, `department`, or both simultaneously. |
| `SearchByLocationStrategy.java` | Case-insensitive partial match on `resource.getLocation()`. |
| `SearchByAvailabilityStrategy.java` | Case-insensitive exact match on `resource.getAvailabilityStatus()`. |
| `SearchByDateTimeStrategy.java` | Filters out non-`AVAILABLE` resources, excludes IDs in `criteria.isResourceUnavailable(id)`, and exposes static `isWithinOperatingHours(String operatingHours, LocalTime start, LocalTime end)` (reused by `ReservationDAO.createReservationAtomic` so search and booking obey the exact same hours logic). Returns empty if `endTime <= startTime`. |
| `SearchByCapacityStrategy.java` | Checks `resource.getEffectiveCapacity() >= criteria.getMinCapacity()`. |
| `SearchByEquipmentSpecsStrategy.java` | Case-insensitive substring match against `resource.getSpecsSearchText()` OR `resource.getDescription()`. |
| `SearchByCategoryStrategy.java` | Case-insensitive substring match on `resource.getCategory()`. |

---

## 4. `com.campus.labreservation.util` (4 classes)

Path: `src/main/java/com/campus/labreservation/util/`

| File | Key Methods & Implementation Details |
| :--- | :--- |
| `DBConnection.java` | Default MySQL 8 JDBC URL (`jdbc:mysql://localhost:3306/campus_lab_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true`, driver `com.mysql.cj.jdbc.Driver`, user `root`, password `""`). Resolves overrides via system properties or environment variables (`DB_DRIVER`, `DB_URL`, `DB_USER`, `DB_PASSWORD`) AND supports programmatic `configure(...)` / `resetDefaults()` for automated tests. `getConnection() throws SQLException`. |
| `PasswordUtil.java` | `hashPassword(String)` generates a 16-byte `SecureRandom` salt + 65,536-iteration `PBKDF2WithHmacSHA256` 256-bit key (`pbkdf2:65536:<b64Salt>:<b64Hash>`). `verifyPassword(String plain, String stored)` re-derives using stored iterations/salt and compares with constant-time `MessageDigest.isEqual(...)`. Clears `PBEKeySpec` password char array in `finally`. |
| `ValidationUtil.java` | Static validators: `isNotBlank`, `isValidEmail` (RFC-style regex, <=150 chars), `isValidUniversityId` (`^[A-Za-z0-9_-]{3,50}$`), `isValidTimeRange(start, end)`, `isValidRole`, `isValidSelfRegisterRole` (`STUDENT` or `FACULTY` only), `isValidResourceType`, `isValidResourceStatus`, `isValidMaintenanceStatus`, `parseIntOrNull`, and `escapeHtml` (encodes `&`, `<`, `>`, `"`, `'` to prevent XSS in JSPs). |
| `ImageUploadUtil.java` | Enforces `MAX_IMAGE_SIZE_BYTES = 5L * 1024 * 1024`. `validateImageBytes(fileName, contentType, bytes)` checks non-empty, <=5MB, allowed extension (`.jpg/.jpeg/.png/.gif/.webp`), allowed MIME type, and file header magic bytes. `validateAndSave(Part, Path)` streams at most 5MB (`readLimitedBytes`), validates, creates target directory, and writes to a UUID filename. `resolveSafeUploadPath(Path, String)` blocks `..`, `/`, `\` and enforces `resolved.startsWith(base)`. |

---

## 5. `com.campus.labreservation.dao` (5 classes)

Path: `src/main/java/com/campus/labreservation/dao/` — **100% `PreparedStatement`** (zero raw `Statement` calls; verified by automated test).

| File | Key Methods & Transaction / Query Behavior |
| :--- | :--- |
| `UserDAO.java` | `createUser(User)`, `existsByEmail(String)`, `existsByEmailExcludingUser(String, int)`, `existsByUniversityId(String)`, `existsByUniversityIdExcludingUser(String, int)`, `findById(int)`, `findByEmail(String)` (case-insensitive), `findAll()`, `findByRole(String)`, `updateProfile(User)` (updates password only if non-blank), `updateUserByAdmin(User)`, `updatePassword(int, String)`, `setBlocked(int, boolean)`, `updateRole(int, String)`, `deleteUser(int)`, `countAll()`, `countBlocked()`. |
| `ResourceDAO.java` | `createResource(Resource)` (atomic insert into `resources` + subtype table; resets ID & rolls back on error), `updateResource(Resource)` (atomic update + subtype switch cleanup), `deleteResource(int)`, `findById(int)`, `findAll()`, `findByLabAdminOrDepartment(int, String)` (all 3 use 4-table `LEFT JOIN` and reconstruct concrete subclasses via `ResourceFactory`), `updateAvailabilityStatus(int, String)`, `getResourceUtilizationStats(int)`, `getAllResourceUtilizationStats()`, `countAll()`. |
| `ReservationDAO.java` | Concurrency-hardened DAO (`RESOURCE_LOCKS` `ConcurrentHashMap<Integer, Object>` + `SELECT ... FOR UPDATE` + `setAutoCommit(false)`): `createReservationAtomic(Reservation)`, `approveReservationAtomic(int, int, String)`, `rejectReservation(int, int, String)`, `cancelReservation(int, int, boolean)`, `completeReservation(int, int)`, `findById(int)`, `findByUserId(int)`, `findByResourceId(int)`, `findAll()`, `findForLabAdmin(int, String)`, `findApprovalHistory(int)`, `findUnavailableResourceIdsForSlot(LocalDate, LocalTime, LocalTime)`, `getReservationSummaryStats(Integer, String)`. |
| `MaintenanceDAO.java` | `createSchedule(MaintenanceSchedule)` (transactional, validates `start < end` & reason), `findById(int)`, `findByResourceId(int)`, `findAll()`, `findForLabAdmin(int, String)`, `hasMaintenanceConflict(int, LocalDate, LocalTime, LocalTime)`, `updateStatus(int, String)`, `deleteSchedule(int)`. |
| `AdminConfigDAO.java` | Faculties (`findAllFaculties`, `addFaculty`, `deleteFaculty`), Departments (`findAllDepartments`, `findDepartmentsByFaculty`, `addDepartment`, `deleteDepartment`), Resource Categories (`findAllCategories`, `addCategory`, `deleteCategory`), and System Settings (`findAllSettings`, `getSetting`, transactional `upsertSetting`). |

---

## 6. `com.campus.labreservation.filter` (1 class) & `com.campus.labreservation.controller` (27 classes)

### Filter (`src/main/java/com/campus/labreservation/filter/`)
- **`AuthFilter.java`** (`@WebFilter("/*")`): Sets UTF-8 encoding, allows public paths (`isPublicPath`), validates `HttpSession` (`loggedUser`, `userRole`), refreshes user from `UserDAO` to immediately invalidate sessions of blocked/deleted users and sync role updates, and enforces role rules (`isAuthorized`, returning HTTP `403` on violation). Supports constructor injection `AuthFilter(UserDAO)` for unit testing.

### Shared Helper (`src/main/java/com/campus/labreservation/controller/`)
- **`ControllerHelper.java`**: Provides `getLoggedUser(req)`, `getUserRole(req)`, `canManageResource(user, resource)` (SYSTEM_ADMIN full access; LAB_ADMIN assigned ID or matching department), `isStudentAllowedToAccess(user, resource)` (`studentAccessible && !INACTIVE`), `resolveUploadDir(ServletContext)` (supports `LAB_UPLOAD_DIR` system property / env var override, `ServletContext.getRealPath("/uploads")`, or temp fallback), `encodeParam(String)`, and `trimParam(req, name)`.

### All 26 Servlets (`src/main/java/com/campus/labreservation/controller/`)

| Servlet Class | `@WebServlet` Route | Methods | Responsibilities & Target View / Redirect |
| :--- | :--- | :--- | :--- |
| `LoginServlet` | `/login` | GET, POST | Renders `/views/login.jsp`; verifies PBKDF2 password, rejects blocked users, creates fresh `HttpSession`, redirects `/home`. |
| `RegisterServlet` | `/register` | GET, POST | Loads faculties/departments to `/views/register.jsp`; validates inputs, restricts role to `STUDENT`/`FACULTY`, checks duplicates, hashes password, redirects `/login?registered=true`. |
| `LogoutServlet` | `/logout` | GET, POST | Invalidates `HttpSession`, redirects `/login?logout=true`. |
| `HomeServlet` | `/home` | GET | Dispatches user by `userRole` to `/student/home`, `/faculty/home`, `/lab-admin/home`, or `/admin/home`. |
| `ProfileServlet` | `/profile` | GET, POST | Loads/updates own profile (`fullName`, `faculty`, `department`, `universityId`, optional password change requiring `currentPassword`), refreshes session, forwards `/views/profile.jsp`. |
| `StudentHomeServlet` | `/student/home` | GET | Loads student's `reservations` and `ResourceSearchContext`-filtered `resources` -> `/views/student-home.jsp`. |
| `FacultyHomeServlet` | `/faculty/home` | GET | Loads faculty's `reservations` and non-inactive `resources` -> `/views/faculty-home.jsp`. |
| `LabAdminHomeServlet` | `/lab-admin/home` | GET | Loads scoped `resources`, `pendingReservations`, `maintenanceList`, `stats` -> `/views/lab-admin-home.jsp`. |
| `SystemAdminHomeServlet` | `/admin/home` | GET | Loads `totalUsers`, `blockedUsers`, `totalResources`, `facultiesCount`, `departmentsCount`, `stats`/`reservationStats` -> `/views/admin-home.jsp`. |
| `ResourceListServlet` | `/resources` | GET | Multi-criteria Strategy Pattern search (`ResourceSearchContext.buildDefaultCombinedContext` + `findUnavailableResourceIdsForSlot`), forwards `/views/resources.jsp`. |
| `ResourceDetailServlet` | `/resources/detail` | GET | Loads `resource`, `resourceReservations`, `maintenanceSchedules`; enforces Student authorization (HTTP 403 if restricted/inactive) -> `/views/resource-detail.jsp`. |
| `AddResourceServlet` | `/resources/add` | GET, POST | `@MultipartConfig` (5MB max). Uses `ResourceFactory` + `ImageUploadUtil.validateAndSave`, sets `managedByLabAdminId` for `LAB_ADMIN`, persists via `ResourceDAO` -> redirect `/resources`. |
| `EditResourceServlet` | `/resources/edit` | GET, POST | `@MultipartConfig` (5MB max). Enforces `canManageResource` (403 otherwise), uses `ResourceFactory`, preserves existing `imagePath` if no new image uploaded -> `/views/edit-resource.jsp` or redirect `/resources`. |
| `DeleteResourceServlet` | `/resources/delete` | POST | Enforces `canManageResource`, deletes via `ResourceDAO.deleteResource(id)` -> redirect `/resources`. |
| `ResourceStatusServlet` | `/resources/status` | POST | Validates `availabilityStatus`, enforces `canManageResource`, updates via `ResourceDAO.updateAvailabilityStatus` -> redirect `/resources`. |
| `ResourceHistoryServlet` | `/resources/history` | GET | Enforces `canManageResource`, loads `resource`, `stats`, `reservations`, `maintenanceSchedules` -> `/views/resource-history.jsp`. |
| `UploadedImageServlet` | `/uploads/*` | GET | Streams uploaded images safely using `ImageUploadUtil.resolveSafeUploadPath` with `X-Content-Type-Options: nosniff` (returns 404/403 on traversal or non-image). |
| `CreateReservationServlet` | `/reservations/create` | POST | Validates date/time/purpose + Student auth, calls `ReservationDAO.createReservationAtomic`; on success redirects `/reservations/my?success=submitted`, on conflict redirects `/resources/detail?id=...&error=...`. |
| `MyReservationsServlet` | `/reservations/my` | GET | Loads current user's `reservations` and `historyMap` -> `/views/my-reservations.jsp`. |
| `CancelReservationServlet` | `/reservations/cancel` | POST | Calls `ReservationDAO.cancelReservation(reservationId, userId, isAdmin)` (403 on `SecurityException`) -> redirect `/reservations/my?success=cancelled`. |
| `ManageReservationsServlet` | `/reservations/manage` | GET | Loads scoped `resources`, filtered `reservations` (`status`, `resourceId`), and `historyMap` -> `/views/manage-reservations.jsp`. |
| `ReservationActionServlet` | `/reservations/action` | POST | Enforces `canManageResource`, executes `APPROVE` (`approveReservationAtomic`), `REJECT` (requires `reason`), `COMPLETE`, or `CANCEL` -> redirect `/reservations/manage`. |
| `MaintenanceServlet` | `/maintenance` | GET, POST | GET loads scoped `resources` & `maintenanceList` -> `/views/maintenance.jsp`; POST handles `create`, `status`, and `delete` with `canManageResource` checks. |
| `AdminUsersServlet` | `/admin/users` | GET, POST | GET lists all `users` -> `/views/admin-users.jsp`; POST handles `block`, `unblock`, `delete`, `role` while preventing self-modification. |
| `EditUserServlet` | `/admin/users/edit` | GET, POST | Loads/updates user profile, role, faculty, department, and `blocked` flag with duplicate email/ID checks and self-protection -> `/views/edit-user.jsp` or redirect `/admin/users`. |
| `AdminSettingsServlet` | `/admin/settings` | GET, POST | GET loads `faculties`, `departments`, `categories`, `settings` -> `/views/admin-settings.jsp`; POST handles `addFaculty`, `deleteFaculty`, `addDepartment`, `deleteDepartment`, `addCategory`, `deleteCategory`, `saveSetting`. |

---

## 7. `src/main/webapp/` (Config, Styles, JS, Navbar & 19 JSPs)

- **`WEB-INF/web.xml`**: Servlet 4.0 deployment descriptor configuring `index.jsp` as welcome file and 30-minute HTTP-only cookie sessions.
- **`index.jsp`**: Public landing page highlighting the 4 resource categories with Sign In / Register CTAs (automatically redirects authenticated users to `/home`).
- **`css/style.css`**: Academic deep-navy/slate and teal design system with CSS custom properties, responsive grids, status badges (`badge-available`, `badge-maintenance`, `badge-pending`, `badge-approved`, `badge-rejected`, `badge-blocked`, etc.), role badges, tabbed panels, and mobile navbar breakpoints.
- **`js/app.js`**: Self-contained IIFE initializing 9 progressive-enhancement modules on `DOMContentLoaded`: `initNavbarToggle`, `initResourceTypeToggle`, `initImageValidation` (5MB + format + `FileReader` preview), `initTimeRangeValidation`, `initFacultyDepartmentFilter`, `initRejectToggles`, `initHistoryToggles`, `initTabs`, `initPasswordMatch`, plus global `fillDemoAccount(email, password)`.
- **`views/includes/navbar.jsp`**: Reusable role-adaptive navigation bar highlighting `activeNav` and showing role badge, Dashboard, Browse Resources, My Reservations, Admin-only Manage Reservations & Maintenance, System-Admin-only Users & Settings, Profile, and Logout.
- **18 JSP Views in `src/main/webapp/views/`** (all escaping user-supplied text via `ValidationUtil.escapeHtml(...)`):
  - **Auth & Profile**: `login.jsp`, `register.jsp`, `profile.jsp`.
  - **Dashboards**: `student-home.jsp`, `faculty-home.jsp`, `lab-admin-home.jsp`, `admin-home.jsp`.
  - **Resources**: `resources.jsp` (12-field multi-criteria Strategy filter + resource cards + inline status/delete controls for admins), `resource-detail.jsp` (concrete subclass specs, busy slots, maintenance windows, booking form with Faculty Teaching/Research shortcuts), `add-resource.jsp`, `edit-resource.jsp`, `resource-history.jsp` (utilization KPIs + reservation & maintenance history).
  - **Reservations & Maintenance**: `my-reservations.jsp`, `manage-reservations.jsp`, `maintenance.jsp`.
  - **System Admin**: `admin-users.jsp`, `edit-user.jsp`, `admin-settings.jsp`.

---

## 8. `campus_lab_db.sql` & `pom.xml`

### `campus_lab_db.sql` (MySQL 8, `InnoDB`, `utf8mb4_unicode_ci`)
Defines **13 normalized relational tables**:
1. `faculties` (`id`, UNIQUE `name`)
2. `departments` (`id`, `faculty_id` FK -> `faculties` `ON DELETE CASCADE`, UNIQUE `(faculty_id, name)`)
3. `resource_categories` (`id`, UNIQUE `name`, `description`)
4. `system_settings` (PK `setting_key`, `setting_value`, `description`)
5. `users` (`id`, UNIQUE `email`, UNIQUE `university_id`, `role` CHECK in 4 roles, `blocked`, indexes on `role` & `department`)
6. `resources` (base table for Class Table Inheritance; `resource_type` CHECK, `availability_status` CHECK, `capacity >= 0` CHECK, `managed_by_lab_admin_id` FK -> `users` `ON DELETE SET NULL`, 7 search indexes)
7. `laboratories` (PK/FK `resource_id` -> `resources` `ON DELETE CASCADE`, `lab_number`, `lab_supervisor`, `available_workstations >= 0`, `supported_activities`)
8. `computer_workstations` (PK/FK `resource_id` -> `resources` `ON DELETE CASCADE`, `computer_specs`, `installed_software`, `operating_system`)
9. `scientific_equipment` (PK/FK `resource_id` -> `resources` `ON DELETE CASCADE`, `equipment_model`, `serial_number`, `usage_instructions`, `required_training`)
10. `meeting_rooms` (PK/FK `resource_id` -> `resources` `ON DELETE CASCADE`, `room_number`, `seating_capacity >= 0`, `available_facilities`)
11. `reservations` (composite slot index `(resource_id, reservation_date, status, start_time, end_time)`, `CHECK (end_time > start_time)`, status CHECK, FKs to `users` & `resources`)
12. `maintenance_schedules` (composite slot index `(resource_id, maintenance_date, status, start_time, end_time)`, `CHECK (end_time > start_time)`, status CHECK, FKs to `resources` & `users`)
13. `reservation_approval_history` (index `(reservation_id, action_at)`, FKs to `reservations` `ON DELETE CASCADE` & `users` `ON DELETE SET NULL`)

Seed data includes 4 faculties, 7 departments, 4 resource categories, 5 system settings, 4 demo accounts (`student@uni.edu`, `faculty@uni.edu`, `labadmin@uni.edu`, `admin@uni.edu` with valid PBKDF2-SHA256 hashes for `Password123!`), 6 sample resources spanning all 4 concrete types (including Faculty-only `SEM-500` with `student_accessible = 0`), 2 maintenance windows, 4 sample reservations, and 6 approval history entries.

### `pom.xml`
Maven WAR project (`com.campus:event-system:1.0-SNAPSHOT`), Java 8 (`1.8`), `javax.servlet-api:4.0.1` (`provided`), `mysql-connector-j:8.3.0`, `junit-jupiter-api` & `junit-jupiter-engine` `5.10.2` (`test`), with `maven-compiler-plugin:3.11.0`, `maven-surefire-plugin:3.2.5`, and `maven-war-plugin:3.3.2`.

---

## 9. `src/test/java/com/campus/labreservation/` (7 test files)

| Test File | What It Verifies (Exact Test Methods) |
| :--- | :--- |
| `testutil/InMemoryLabJdbcDriver.java` | Zero-dependency transactional in-memory JDBC Driver (`jdbc:inmem-lab:`) with `ReentrantLock`, snapshot rollback, unique/FK/cascade enforcement, and `injectNextFailure(dbName, sqlSubstring)` for fault-injection rollback testing. |
| `FactoryMethodTest.java` | `getFactoryResolvesAllFourConcreteFactories`, `getFactoryRejectsNullBlankOrUnsupportedType`, `laboratoryFactoryCreatesLaboratoryResourceWithAllFields`, `computerWorkstationFactoryCreatesWorkstationResourceWithAllFields`, `scientificEquipmentFactoryCreatesEquipmentResourceWithAllFields`, `meetingRoomFactoryCreatesMeetingRoomResourceWithAllFields`. |
| `SearchStrategyTest.java` | Individual tests for all 8 required strategies + Category (`searchByNameStrategyMatchesCaseInsensitively`, `searchByTypeStrategyFiltersExactType`, `searchByFacultyAndDepartmentStrategyFiltersBothOrEither`, `searchByLocationStrategyMatchesSubstring`, `searchByAvailabilityStrategyFiltersByStatus`, `searchByDateTimeStrategyRespectsOperatingHoursStatusAndConflicts`, `searchByDateTimeStrategyReturnsEmptyWhenEndNotAfterStart`, `searchByCapacityStrategyChecksBaseAndSubtypeCapacities`, `searchByEquipmentSpecsStrategySearchesSubtypeSpecsAndDescription`, `searchByCategoryStrategyFiltersByCategory`), plus `combinedMultiCriteriaSearchAppliesAllRelevantStrategies` and `studentRoleAuthorizationHidesRestrictedAndInactiveResources`. |
| `SecurityAndValidationTest.java` | `passwordHashingUsesUniqueSaltsAndVerifiesCorrectly`, `seededDemoAccountHashesMatchPassword123Bang`, `validationUtilChecksEmailsUniversityIdsRolesTimesAndEscapesHtml`, `imageUploadRejectsOversizedFilesOver5MB`, `imageUploadRejectsInvalidExtensionContentTypeAndSpoofedMagicBytes`, `imageUploadSavesValidPartWithUuidAndPreventsPathTraversal`. |
| `UserAndAdminConfigDAOTest.java` | `registrationLoginDuplicateChecksAndPasswordVerification`, `profileUpdateBlockUnblockRoleChangeAndDelete`, `adminConfigManagesFacultiesDepartmentsCategoriesAndSettings`. |
| `ReservationWorkflowAndConcurrencyTest.java` | `resourceDaoPersistsAndReconstructsAllFourSubtypesViaFactory`, `fullReservationLifecycleApprovalCompletionRejectionAndCancellation`, `preventsOverlappingReservationsMaintenanceConflictsAndOutOfHoursBookings`, `preventsApprovingOverlappingReservation`, `simultaneousConcurrentReservationRequestsAllowExactlyOneWinner` (12 threads via `ExecutorService` + `CountDownLatch`, asserting 1 winner & 11 conflicts), `databaseTransactionIntegrityRollsBackAtomicallyOnFailure` (3 mid-transaction SQL failure rollback scenarios). |
| `RoleBasedAccessControlTest.java` | `publicRoutesBypassAuthenticationWhileProtectedRoutesRedirectToLogin`, `roleRouteMatrixEnforcedStrictlyAcrossAllFourRoles`, `blockedUserSessionIsInvalidatedImmediatelyOnNextRequest`, `studentAuthorizationAndLabAdminScopeHelpersEnforceBoundaries`, `allDaoSourceFilesUsePreparedStatementExclusively`. |
