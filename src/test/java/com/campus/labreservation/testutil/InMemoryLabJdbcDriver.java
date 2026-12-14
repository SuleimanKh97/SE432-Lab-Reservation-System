package com.campus.labreservation.testutil;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.Date;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.DriverPropertyInfo;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;
import java.util.logging.Logger;

/**
 * Pure-Java, zero-dependency, transactional and thread-safe in-memory JDBC Driver
 * implementing the {@code campus_lab_db} relational schema semantics for automated JUnit 5 tests.
 * Supports {@code setAutoCommit(false)}, {@code commit()}, {@code rollback()} with full snapshot
 * restoration, {@code FOR UPDATE} locking, unique/FK/cascade constraints, and one-shot SQL fault injection.
 */
public class InMemoryLabJdbcDriver implements Driver {

    public static final String URL_PREFIX = "jdbc:inmem-lab:";

    private static final InMemoryLabJdbcDriver INSTANCE = new InMemoryLabJdbcDriver();
    private static final ConcurrentHashMap<String, InMemoryDatabase> DATABASES = new ConcurrentHashMap<>();

    static {
        try {
            DriverManager.registerDriver(INSTANCE);
        } catch (SQLException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    public static void resetDatabase(String dbName) {
        DATABASES.put(dbName, new InMemoryDatabase());
    }

    public static InMemoryDatabase getDatabase(String dbName) {
        return DATABASES.computeIfAbsent(dbName, k -> new InMemoryDatabase());
    }

    public static void injectNextFailure(String dbName, String sqlSubstring) {
        getDatabase(dbName).injectNextFailure(sqlSubstring);
    }

    @Override
    public Connection connect(String url, Properties info) throws SQLException {
        if (!acceptsURL(url)) {
            return null;
        }
        String dbName = url.substring(URL_PREFIX.length());
        InMemoryDatabase db = getDatabase(dbName);
        return db.openConnection();
    }

    @Override
    public boolean acceptsURL(String url) {
        return url != null && url.startsWith(URL_PREFIX);
    }

    @Override
    public DriverPropertyInfo[] getPropertyInfo(String url, Properties info) {
        return new DriverPropertyInfo[0];
    }

    @Override
    public int getMajorVersion() {
        return 1;
    }

    @Override
    public int getMinorVersion() {
        return 0;
    }

    @Override
    public boolean jdbcCompliant() {
        return false;
    }

    @Override
    public Logger getParentLogger() throws SQLFeatureNotSupportedException {
        throw new SQLFeatureNotSupportedException();
    }

    // =========================================================================
    // In-memory relational database engine with full rollback snapshots
    // =========================================================================

    public static final class InMemoryDatabase {

        private final ReentrantLock lock = new ReentrantLock(true);
        private volatile String injectedFailureSubstring;

        private final AtomicInteger userSeq = new AtomicInteger(0);
        private final AtomicInteger resourceSeq = new AtomicInteger(0);
        private final AtomicInteger reservationSeq = new AtomicInteger(0);
        private final AtomicInteger maintenanceSeq = new AtomicInteger(0);
        private final AtomicInteger historySeq = new AtomicInteger(0);
        private final AtomicInteger facultySeq = new AtomicInteger(0);
        private final AtomicInteger deptSeq = new AtomicInteger(0);
        private final AtomicInteger categorySeq = new AtomicInteger(0);

        private Map<Integer, Map<String, Object>> users = new LinkedHashMap<>();
        private Map<Integer, Map<String, Object>> resources = new LinkedHashMap<>();
        private Map<Integer, Map<String, Object>> laboratories = new LinkedHashMap<>();
        private Map<Integer, Map<String, Object>> computerWorkstations = new LinkedHashMap<>();
        private Map<Integer, Map<String, Object>> scientificEquipment = new LinkedHashMap<>();
        private Map<Integer, Map<String, Object>> meetingRooms = new LinkedHashMap<>();
        private Map<Integer, Map<String, Object>> reservations = new LinkedHashMap<>();
        private Map<Integer, Map<String, Object>> maintenanceSchedules = new LinkedHashMap<>();
        private Map<Integer, Map<String, Object>> approvalHistory = new LinkedHashMap<>();
        private Map<Integer, Map<String, Object>> faculties = new LinkedHashMap<>();
        private Map<Integer, Map<String, Object>> departments = new LinkedHashMap<>();
        private Map<Integer, Map<String, Object>> categories = new LinkedHashMap<>();
        private Map<String, Map<String, Object>> settings = new LinkedHashMap<>();

        public void injectNextFailure(String sqlSubstring) {
            this.injectedFailureSubstring = sqlSubstring;
        }

        Connection openConnection() {
            return new ConnectionState().asProxy();
        }

        private Snapshot takeSnapshot() {
            Snapshot s = new Snapshot();
            s.users = deepCopyIntMap(users);
            s.resources = deepCopyIntMap(resources);
            s.laboratories = deepCopyIntMap(laboratories);
            s.computerWorkstations = deepCopyIntMap(computerWorkstations);
            s.scientificEquipment = deepCopyIntMap(scientificEquipment);
            s.meetingRooms = deepCopyIntMap(meetingRooms);
            s.reservations = deepCopyIntMap(reservations);
            s.maintenanceSchedules = deepCopyIntMap(maintenanceSchedules);
            s.approvalHistory = deepCopyIntMap(approvalHistory);
            s.faculties = deepCopyIntMap(faculties);
            s.departments = deepCopyIntMap(departments);
            s.categories = deepCopyIntMap(categories);
            s.settings = deepCopyStrMap(settings);
            return s;
        }

        private void restoreSnapshot(Snapshot s) {
            users = s.users;
            resources = s.resources;
            laboratories = s.laboratories;
            computerWorkstations = s.computerWorkstations;
            scientificEquipment = s.scientificEquipment;
            meetingRooms = s.meetingRooms;
            reservations = s.reservations;
            maintenanceSchedules = s.maintenanceSchedules;
            approvalHistory = s.approvalHistory;
            faculties = s.faculties;
            departments = s.departments;
            categories = s.categories;
            settings = s.settings;
        }

        private static Map<Integer, Map<String, Object>> deepCopyIntMap(Map<Integer, Map<String, Object>> src) {
            Map<Integer, Map<String, Object>> copy = new LinkedHashMap<>();
            for (Map.Entry<Integer, Map<String, Object>> e : src.entrySet()) {
                copy.put(e.getKey(), new LinkedHashMap<>(e.getValue()));
            }
            return copy;
        }

        private static Map<String, Map<String, Object>> deepCopyStrMap(Map<String, Map<String, Object>> src) {
            Map<String, Map<String, Object>> copy = new LinkedHashMap<>();
            for (Map.Entry<String, Map<String, Object>> e : src.entrySet()) {
                copy.put(e.getKey(), new LinkedHashMap<>(e.getValue()));
            }
            return copy;
        }

        private static final class Snapshot {
            Map<Integer, Map<String, Object>> users;
            Map<Integer, Map<String, Object>> resources;
            Map<Integer, Map<String, Object>> laboratories;
            Map<Integer, Map<String, Object>> computerWorkstations;
            Map<Integer, Map<String, Object>> scientificEquipment;
            Map<Integer, Map<String, Object>> meetingRooms;
            Map<Integer, Map<String, Object>> reservations;
            Map<Integer, Map<String, Object>> maintenanceSchedules;
            Map<Integer, Map<String, Object>> approvalHistory;
            Map<Integer, Map<String, Object>> faculties;
            Map<Integer, Map<String, Object>> departments;
            Map<Integer, Map<String, Object>> categories;
            Map<String, Map<String, Object>> settings;
        }

        private final class ConnectionState {
            private boolean autoCommit = true;
            private boolean closed = false;
            private boolean holdsLock = false;
            private Snapshot txBackup = null;

            Connection asProxy() {
                return (Connection) Proxy.newProxyInstance(
                        Connection.class.getClassLoader(),
                        new Class<?>[]{Connection.class},
                        (proxy, method, args) -> {
                            switch (method.getName()) {
                                case "prepareStatement":
                                    return createPreparedStatement((String) args[0]);
                                case "setAutoCommit":
                                    boolean ac = (Boolean) args[0];
                                    if (!ac && autoCommit) {
                                        autoCommit = false;
                                    } else if (ac && !autoCommit) {
                                        commitTx();
                                        autoCommit = true;
                                    }
                                    return null;
                                case "getAutoCommit":
                                    return autoCommit;
                                case "commit":
                                    commitTx();
                                    return null;
                                case "rollback":
                                    rollbackTx();
                                    return null;
                                case "close":
                                    if (!closed) {
                                        if (holdsLock && txBackup != null) {
                                            rollbackTx();
                                        } else {
                                            releaseLockIfHeld();
                                        }
                                        closed = true;
                                    }
                                    return null;
                                case "isClosed":
                                    return closed;
                                case "toString":
                                    return "InMemoryConnection";
                                default:
                                    return defaultReturnValue(method.getReturnType());
                            }
                        }
                );
            }

            private void ensureLockForTx() {
                if (!holdsLock) {
                    lock.lock();
                    holdsLock = true;
                    if (!autoCommit && txBackup == null) {
                        txBackup = takeSnapshot();
                    }
                }
            }

            private void commitTx() {
                if (holdsLock) {
                    txBackup = null;
                    releaseLockIfHeld();
                }
            }

            private void rollbackTx() {
                if (holdsLock) {
                    if (txBackup != null) {
                        restoreSnapshot(txBackup);
                        txBackup = null;
                    }
                    releaseLockIfHeld();
                }
            }

            private void releaseLockIfHeld() {
                if (holdsLock) {
                    holdsLock = false;
                    lock.unlock();
                }
            }

            private PreparedStatement createPreparedStatement(final String rawSql) {
                final String sql = rawSql.replaceAll("\\s+", " ").trim();
                final Map<Integer, Object> params = new HashMap<>();
                final Integer[] generatedKey = new Integer[1];

                return (PreparedStatement) Proxy.newProxyInstance(
                        PreparedStatement.class.getClassLoader(),
                        new Class<?>[]{PreparedStatement.class},
                        (proxy, method, args) -> {
                            String name = method.getName();
                            if (name.startsWith("set") && args != null && args.length >= 2 && args[0] instanceof Integer) {
                                int idx = (Integer) args[0];
                                if ("setNull".equals(name)) {
                                    params.put(idx, null);
                                } else {
                                    params.put(idx, args[1]);
                                }
                                return null;
                            }
                            switch (name) {
                                case "executeQuery":
                                    return runLocked(() -> executeQuery(sql, params));
                                case "executeUpdate":
                                    return runLocked(() -> executeUpdate(sql, params, generatedKey));
                                case "getGeneratedKeys":
                                    List<Map<String, Object>> keyRows = new ArrayList<>();
                                    if (generatedKey[0] != null) {
                                        Map<String, Object> kr = new LinkedHashMap<>();
                                        kr.put("GENERATED_KEY", generatedKey[0]);
                                        keyRows.add(kr);
                                    }
                                    return buildResultSet(keyRows);
                                case "close":
                                    return null;
                                case "toString":
                                    return "InMemoryPreparedStatement[" + sql + "]";
                                default:
                                    return defaultReturnValue(method.getReturnType());
                            }
                        }
                );
            }

            private <T> T runLocked(SqlCallable<T> action) throws SQLException {
                if (autoCommit) {
                    lock.lock();
                    try {
                        return action.call();
                    } finally {
                        lock.unlock();
                    }
                } else {
                    ensureLockForTx();
                    return action.call();
                }
            }
        }

        @FunctionalInterface
        private interface SqlCallable<T> {
            T call() throws SQLException;
        }

        private void maybeFail(String sql) throws SQLException {
            String target = injectedFailureSubstring;
            if (target != null && sql.toLowerCase(Locale.ROOT).contains(target.toLowerCase(Locale.ROOT))) {
                injectedFailureSubstring = null;
                throw new SQLException("Injected database failure for SQL matching: " + target);
            }
        }

        // =====================================================================
        // Query execution
        // =====================================================================

        private ResultSet executeQuery(String sql, Map<Integer, Object> p) throws SQLException {
            maybeFail(sql);
            String u = sql.toUpperCase(Locale.ROOT);

            // --- USERS ---
            if (u.startsWith("SELECT 1 FROM USERS WHERE LOWER(EMAIL) = LOWER(?) AND ID <> ?")) {
                String email = str(p.get(1));
                int excludeId = num(p.get(2));
                for (Map<String, Object> row : users.values()) {
                    if (eqIgnoreCase(str(row.get("email")), email) && num(row.get("id")) != excludeId) {
                        return singleIntResult("1", 1);
                    }
                }
                return buildResultSet(Collections.emptyList());
            }
            if (u.startsWith("SELECT 1 FROM USERS WHERE LOWER(EMAIL) = LOWER(?)")) {
                String email = str(p.get(1));
                for (Map<String, Object> row : users.values()) {
                    if (eqIgnoreCase(str(row.get("email")), email)) {
                        return singleIntResult("1", 1);
                    }
                }
                return buildResultSet(Collections.emptyList());
            }
            if (u.startsWith("SELECT 1 FROM USERS WHERE LOWER(UNIVERSITY_ID) = LOWER(?) AND ID <> ?")) {
                String uid = str(p.get(1));
                int excludeId = num(p.get(2));
                for (Map<String, Object> row : users.values()) {
                    if (eqIgnoreCase(str(row.get("university_id")), uid) && num(row.get("id")) != excludeId) {
                        return singleIntResult("1", 1);
                    }
                }
                return buildResultSet(Collections.emptyList());
            }
            if (u.startsWith("SELECT 1 FROM USERS WHERE LOWER(UNIVERSITY_ID) = LOWER(?)")) {
                String uid = str(p.get(1));
                for (Map<String, Object> row : users.values()) {
                    if (eqIgnoreCase(str(row.get("university_id")), uid)) {
                        return singleIntResult("1", 1);
                    }
                }
                return buildResultSet(Collections.emptyList());
            }
            if (u.equals("SELECT COUNT(*) FROM USERS")) {
                return singleIntResult("cnt", users.size());
            }
            if (u.equals("SELECT COUNT(*) FROM USERS WHERE BLOCKED = 1")) {
                int c = 0;
                for (Map<String, Object> r : users.values()) {
                    if (Boolean.TRUE.equals(r.get("blocked"))) c++;
                }
                return singleIntResult("cnt", c);
            }
            if (u.contains(" FROM USERS WHERE ID = ?")) {
                Map<String, Object> row = users.get(num(p.get(1)));
                return buildResultSet(row != null ? Collections.singletonList(row) : Collections.emptyList());
            }
            if (u.contains(" FROM USERS WHERE LOWER(EMAIL) = LOWER(?)")) {
                String email = str(p.get(1));
                for (Map<String, Object> row : users.values()) {
                    if (eqIgnoreCase(str(row.get("email")), email)) {
                        return buildResultSet(Collections.singletonList(row));
                    }
                }
                return buildResultSet(Collections.emptyList());
            }
            if (u.contains(" FROM USERS WHERE ROLE = ?")) {
                String role = str(p.get(1));
                List<Map<String, Object>> out = new ArrayList<>();
                for (Map<String, Object> row : users.values()) {
                    if (eqIgnoreCase(str(row.get("role")), role)) out.add(row);
                }
                out.sort((a, b) -> compareStrings(str(a.get("full_name")), str(b.get("full_name"))));
                return buildResultSet(out);
            }
            if (u.contains(" FROM USERS ORDER BY")) {
                List<Map<String, Object>> out = new ArrayList<>(users.values());
                out.sort((a, b) -> Integer.compare(num(b.get("id")), num(a.get("id"))));
                return buildResultSet(out);
            }

            // --- RESOURCES ---
            if (u.equals("SELECT COUNT(*) FROM RESOURCES")) {
                return singleIntResult("cnt", resources.size());
            }
            if (u.equals("SELECT ID FROM RESOURCES ORDER BY ID ASC")) {
                List<Map<String, Object>> out = new ArrayList<>();
                for (Integer id : resources.keySet()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", id);
                    out.add(row);
                }
                out.sort((a, b) -> Integer.compare(num(a.get("id")), num(b.get("id"))));
                return buildResultSet(out);
            }
            if (u.startsWith("SELECT RESOURCE_TYPE FROM RESOURCES WHERE ID = ?")
                    || u.startsWith("SELECT ID, AVAILABILITY_STATUS, OPERATING_HOURS FROM RESOURCES WHERE ID = ?")
                    || u.startsWith("SELECT ID FROM RESOURCES WHERE ID = ?")) {
                Map<String, Object> row = resources.get(num(p.get(1)));
                return buildResultSet(row != null ? Collections.singletonList(row) : Collections.emptyList());
            }
            if (u.contains("FROM RESOURCES R LEFT JOIN LABORATORIES L")) {
                List<Map<String, Object>> out = new ArrayList<>();
                if (u.contains("WHERE R.ID = ?")) {
                    Map<String, Object> base = resources.get(num(p.get(1)));
                    if (base != null) out.add(joinResourceRow(base));
                } else if (u.contains("WHERE R.MANAGED_BY_LAB_ADMIN_ID = ? OR LOWER(R.DEPARTMENT) = LOWER(?)")) {
                    int adminId = num(p.get(1));
                    String dept = str(p.get(2));
                    for (Map<String, Object> base : resources.values()) {
                        Integer mgr = (Integer) base.get("managed_by_lab_admin_id");
                        if ((mgr != null && mgr == adminId) || eqIgnoreCase(str(base.get("department")), dept)) {
                            out.add(joinResourceRow(base));
                        }
                    }
                } else if (u.contains("WHERE R.MANAGED_BY_LAB_ADMIN_ID = ?")) {
                    int adminId = num(p.get(1));
                    for (Map<String, Object> base : resources.values()) {
                        Integer mgr = (Integer) base.get("managed_by_lab_admin_id");
                        if (mgr != null && mgr == adminId) {
                            out.add(joinResourceRow(base));
                        }
                    }
                } else {
                    for (Map<String, Object> base : resources.values()) {
                        out.add(joinResourceRow(base));
                    }
                }
                out.sort((a, b) -> {
                    int cmp = compareStrings(str(a.get("name")), str(b.get("name")));
                    return cmp != 0 ? cmp : Integer.compare(num(a.get("id")), num(b.get("id")));
                });
                return buildResultSet(out);
            }

            // --- MAINTENANCE OVERLAP & QUERIES ---
            if (u.startsWith("SELECT COUNT(*) FROM MAINTENANCE_SCHEDULES WHERE RESOURCE_ID = ?")) {
                int rid = num(p.get(1));
                LocalDate date = toLocalDate(p.get(2));
                LocalTime reqEnd = toLocalTime(p.get(3));
                LocalTime reqStart = toLocalTime(p.get(4));
                int cnt = 0;
                for (Map<String, Object> m : maintenanceSchedules.values()) {
                    if (num(m.get("resource_id")) == rid
                            && date.equals(toLocalDate(m.get("maintenance_date")))
                            && isActiveMaintenance(str(m.get("status")))
                            && overlaps(toLocalTime(m.get("start_time")), toLocalTime(m.get("end_time")), reqStart, reqEnd)) {
                        cnt++;
                    }
                }
                return singleIntResult("cnt", cnt);
            }
            if (u.startsWith("SELECT DISTINCT RESOURCE_ID FROM MAINTENANCE_SCHEDULES WHERE MAINTENANCE_DATE = ?")) {
                LocalDate date = toLocalDate(p.get(1));
                LocalTime reqEnd = toLocalTime(p.get(2));
                LocalTime reqStart = toLocalTime(p.get(3));
                Set<Integer> ids = new LinkedHashSet<>();
                for (Map<String, Object> m : maintenanceSchedules.values()) {
                    if (date.equals(toLocalDate(m.get("maintenance_date")))
                            && isActiveMaintenance(str(m.get("status")))
                            && overlaps(toLocalTime(m.get("start_time")), toLocalTime(m.get("end_time")), reqStart, reqEnd)) {
                        ids.add(num(m.get("resource_id")));
                    }
                }
                List<Map<String, Object>> out = new ArrayList<>();
                for (Integer rid : ids) {
                    Map<String, Object> r = new LinkedHashMap<>();
                    r.put("resource_id", rid);
                    out.add(r);
                }
                return buildResultSet(out);
            }
            if (u.contains("FROM MAINTENANCE_SCHEDULES M INNER JOIN RESOURCES R")) {
                List<Map<String, Object>> out = new ArrayList<>();
                for (Map<String, Object> m : maintenanceSchedules.values()) {
                    Map<String, Object> res = resources.get(num(m.get("resource_id")));
                    if (res == null) continue;
                    boolean match = true;
                    if (u.contains("WHERE M.ID = ?")) {
                        match = num(m.get("id")) == num(p.get(1));
                    } else if (u.contains("WHERE M.RESOURCE_ID = ?")) {
                        match = num(m.get("resource_id")) == num(p.get(1));
                    } else if (u.contains("WHERE R.MANAGED_BY_LAB_ADMIN_ID = ? OR LOWER(R.DEPARTMENT) = LOWER(?)")) {
                        Integer mgr = (Integer) res.get("managed_by_lab_admin_id");
                        match = (mgr != null && mgr == num(p.get(1))) || eqIgnoreCase(str(res.get("department")), str(p.get(2)));
                    } else if (u.contains("WHERE R.MANAGED_BY_LAB_ADMIN_ID = ?")) {
                        Integer mgr = (Integer) res.get("managed_by_lab_admin_id");
                        match = (mgr != null && mgr == num(p.get(1)));
                    }
                    if (match) {
                        Map<String, Object> joined = new LinkedHashMap<>(m);
                        joined.put("resource_name", res.get("name"));
                        Integer sb = (Integer) m.get("scheduled_by");
                        Map<String, Object> uRow = sb != null ? users.get(sb) : null;
                        joined.put("scheduled_by_name", uRow != null ? uRow.get("full_name") : null);
                        out.add(joined);
                    }
                }
                return buildResultSet(out);
            }

            // --- RESERVATIONS ---
            if (u.startsWith("SELECT COUNT(*) FROM RESERVATIONS WHERE RESOURCE_ID = ? AND RESERVATION_DATE = ?")) {
                int rid = num(p.get(1));
                LocalDate date = toLocalDate(p.get(2));
                LocalTime reqEnd = toLocalTime(p.get(3));
                LocalTime reqStart = toLocalTime(p.get(4));
                int cnt = 0;
                for (Map<String, Object> r : reservations.values()) {
                    if (num(r.get("resource_id")) == rid
                            && date.equals(toLocalDate(r.get("reservation_date")))
                            && isActiveReservation(str(r.get("status")))
                            && overlaps(toLocalTime(r.get("start_time")), toLocalTime(r.get("end_time")), reqStart, reqEnd)) {
                        cnt++;
                    }
                }
                return singleIntResult("cnt", cnt);
            }
            if (u.startsWith("SELECT COUNT(*) FROM RESERVATIONS WHERE ID <> ? AND RESOURCE_ID = ?")) {
                int excludeId = num(p.get(1));
                int rid = num(p.get(2));
                LocalDate date = toLocalDate(p.get(3));
                LocalTime reqEnd = toLocalTime(p.get(4));
                LocalTime reqStart = toLocalTime(p.get(5));
                int cnt = 0;
                for (Map<String, Object> r : reservations.values()) {
                    if (num(r.get("id")) != excludeId
                            && num(r.get("resource_id")) == rid
                            && date.equals(toLocalDate(r.get("reservation_date")))
                            && "APPROVED".equalsIgnoreCase(str(r.get("status")))
                            && overlaps(toLocalTime(r.get("start_time")), toLocalTime(r.get("end_time")), reqStart, reqEnd)) {
                        cnt++;
                    }
                }
                return singleIntResult("cnt", cnt);
            }
            if (u.startsWith("SELECT DISTINCT RESOURCE_ID FROM RESERVATIONS WHERE RESERVATION_DATE = ?")) {
                LocalDate date = toLocalDate(p.get(1));
                LocalTime reqEnd = toLocalTime(p.get(2));
                LocalTime reqStart = toLocalTime(p.get(3));
                Set<Integer> ids = new LinkedHashSet<>();
                for (Map<String, Object> r : reservations.values()) {
                    if (date.equals(toLocalDate(r.get("reservation_date")))
                            && isActiveReservation(str(r.get("status")))
                            && overlaps(toLocalTime(r.get("start_time")), toLocalTime(r.get("end_time")), reqStart, reqEnd)) {
                        ids.add(num(r.get("resource_id")));
                    }
                }
                List<Map<String, Object>> out = new ArrayList<>();
                for (Integer rid : ids) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("resource_id", rid);
                    out.add(row);
                }
                return buildResultSet(out);
            }
            if (u.startsWith("SELECT RESOURCE_ID FROM RESERVATIONS WHERE ID = ?")
                    || u.startsWith("SELECT RESOURCE_ID, RESERVATION_DATE, START_TIME, END_TIME, STATUS FROM RESERVATIONS WHERE ID = ?")
                    || u.startsWith("SELECT STATUS FROM RESERVATIONS WHERE ID = ?")
                    || u.startsWith("SELECT USER_ID, RESERVATION_DATE, START_TIME, STATUS FROM RESERVATIONS WHERE ID = ?")) {
                Map<String, Object> row = reservations.get(num(p.get(1)));
                return buildResultSet(row != null ? Collections.singletonList(row) : Collections.emptyList());
            }
            if (u.equals("SELECT STATUS, START_TIME, END_TIME FROM RESERVATIONS WHERE RESOURCE_ID = ?")) {
                int rid = num(p.get(1));
                List<Map<String, Object>> out = new ArrayList<>();
                for (Map<String, Object> r : reservations.values()) {
                    if (num(r.get("resource_id")) == rid) out.add(r);
                }
                return buildResultSet(out);
            }
            if (u.equals("SELECT RESOURCE_ID, STATUS, START_TIME, END_TIME FROM RESERVATIONS")) {
                return buildResultSet(new ArrayList<>(reservations.values()));
            }
            if (u.contains("COUNT(*) AS CNT FROM RESERVATIONS")) {
                Map<String, Integer> counts = new LinkedHashMap<>();
                for (Map<String, Object> r : reservations.values()) {
                    Map<String, Object> res = resources.get(num(r.get("resource_id")));
                    boolean match = true;
                    if (u.contains("WHERE R.MANAGED_BY_LAB_ADMIN_ID = ? OR LOWER(R.DEPARTMENT) = LOWER(?)")) {
                        Integer mgr = res != null ? (Integer) res.get("managed_by_lab_admin_id") : null;
                        match = res != null && ((mgr != null && mgr == num(p.get(1))) || eqIgnoreCase(str(res.get("department")), str(p.get(2))));
                    } else if (u.contains("WHERE R.MANAGED_BY_LAB_ADMIN_ID = ?")) {
                        Integer mgr = res != null ? (Integer) res.get("managed_by_lab_admin_id") : null;
                        match = res != null && mgr != null && mgr == num(p.get(1));
                    } else if (u.contains("WHERE LOWER(R.DEPARTMENT) = LOWER(?)")) {
                        match = res != null && eqIgnoreCase(str(res.get("department")), str(p.get(1)));
                    }
                    if (match) {
                        String st = str(r.get("status"));
                        counts.put(st, counts.getOrDefault(st, 0) + 1);
                    }
                }
                List<Map<String, Object>> out = new ArrayList<>();
                for (Map.Entry<String, Integer> e : counts.entrySet()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("status", e.getKey());
                    row.put("cnt", e.getValue());
                    out.add(row);
                }
                return buildResultSet(out);
            }
            if (u.contains("FROM RESERVATIONS RES INNER JOIN USERS U")) {
                List<Map<String, Object>> out = new ArrayList<>();
                for (Map<String, Object> r : reservations.values()) {
                    Map<String, Object> usr = users.get(num(r.get("user_id")));
                    Map<String, Object> res = resources.get(num(r.get("resource_id")));
                    if (usr == null || res == null) continue;
                    boolean match = true;
                    if (u.contains("WHERE RES.ID = ?")) {
                        match = num(r.get("id")) == num(p.get(1));
                    } else if (u.contains("WHERE RES.USER_ID = ?")) {
                        match = num(r.get("user_id")) == num(p.get(1));
                    } else if (u.contains("WHERE RES.RESOURCE_ID = ?")) {
                        match = num(r.get("resource_id")) == num(p.get(1));
                    } else if (u.contains("WHERE R.MANAGED_BY_LAB_ADMIN_ID = ? OR LOWER(R.DEPARTMENT) = LOWER(?)")) {
                        Integer mgr = (Integer) res.get("managed_by_lab_admin_id");
                        match = (mgr != null && mgr == num(p.get(1))) || eqIgnoreCase(str(res.get("department")), str(p.get(2)));
                    } else if (u.contains("WHERE R.MANAGED_BY_LAB_ADMIN_ID = ?")) {
                        Integer mgr = (Integer) res.get("managed_by_lab_admin_id");
                        match = mgr != null && mgr == num(p.get(1));
                    }
                    if (match) {
                        Map<String, Object> j = new LinkedHashMap<>(r);
                        j.put("user_name", usr.get("full_name"));
                        j.put("user_email", usr.get("email"));
                        j.put("user_role", usr.get("role"));
                        j.put("resource_name", res.get("name"));
                        j.put("resource_type", res.get("resource_type"));
                        j.put("resource_location", res.get("location"));
                        j.put("faculty", res.get("faculty"));
                        j.put("department", res.get("department"));
                        out.add(j);
                    }
                }
                out.sort((a, b) -> Integer.compare(num(b.get("id")), num(a.get("id"))));
                return buildResultSet(out);
            }

            // --- APPROVAL HISTORY ---
            if (u.contains("FROM RESERVATION_APPROVAL_HISTORY H LEFT JOIN USERS U")) {
                int resId = num(p.get(1));
                List<Map<String, Object>> out = new ArrayList<>();
                for (Map<String, Object> h : approvalHistory.values()) {
                    if (num(h.get("reservation_id")) == resId) {
                        Map<String, Object> j = new LinkedHashMap<>(h);
                        Integer actor = (Integer) h.get("action_by");
                        Map<String, Object> uRow = actor != null ? users.get(actor) : null;
                        j.put("action_by_name", uRow != null ? uRow.get("full_name") : null);
                        out.add(j);
                    }
                }
                out.sort((a, b) -> Integer.compare(num(a.get("id")), num(b.get("id"))));
                return buildResultSet(out);
            }

            // --- ADMIN CONFIG ---
            if (u.startsWith("SELECT ID, NAME FROM FACULTIES")) {
                List<Map<String, Object>> out = new ArrayList<>(faculties.values());
                out.sort((a, b) -> compareStrings(str(a.get("name")), str(b.get("name"))));
                return buildResultSet(out);
            }
            if (u.contains("FROM DEPARTMENTS D INNER JOIN FACULTIES F")) {
                List<Map<String, Object>> out = new ArrayList<>();
                for (Map<String, Object> d : departments.values()) {
                    Map<String, Object> f = faculties.get(num(d.get("faculty_id")));
                    if (f == null) continue;
                    if (u.contains("WHERE D.FACULTY_ID = ?") && num(d.get("faculty_id")) != num(p.get(1))) {
                        continue;
                    }
                    Map<String, Object> j = new LinkedHashMap<>(d);
                    j.put("faculty_name", f.get("name"));
                    out.add(j);
                }
                return buildResultSet(out);
            }
            if (u.startsWith("SELECT ID, NAME, DESCRIPTION FROM RESOURCE_CATEGORIES")) {
                return buildResultSet(new ArrayList<>(categories.values()));
            }
            if (u.startsWith("SELECT SETTING_KEY, SETTING_VALUE, DESCRIPTION FROM SYSTEM_SETTINGS")) {
                return buildResultSet(new ArrayList<>(settings.values()));
            }
            if (u.startsWith("SELECT SETTING_VALUE FROM SYSTEM_SETTINGS WHERE SETTING_KEY = ?")) {
                Map<String, Object> s = settings.get(str(p.get(1)));
                return buildResultSet(s != null ? Collections.singletonList(s) : Collections.emptyList());
            }

            throw new SQLException("Unsupported SELECT SQL in InMemoryLabJdbcDriver: " + sql);
        }

        // =====================================================================
        // Update / Insert / Delete execution
        // =====================================================================

        private int executeUpdate(String sql, Map<Integer, Object> p, Integer[] generatedKey) throws SQLException {
            maybeFail(sql);
            String u = sql.toUpperCase(Locale.ROOT);

            // --- USERS ---
            if (u.startsWith("INSERT INTO USERS ")) {
                String email = str(p.get(2));
                String uniId = str(p.get(7));
                for (Map<String, Object> existing : users.values()) {
                    if (eqIgnoreCase(str(existing.get("email")), email)) {
                        throw new SQLException("Duplicate entry for unique key uq_users_email: " + email, "23000", 1062);
                    }
                    if (eqIgnoreCase(str(existing.get("university_id")), uniId)) {
                        throw new SQLException("Duplicate entry for unique key uq_users_university_id: " + uniId, "23000", 1062);
                    }
                }
                int id = userSeq.incrementAndGet();
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", id);
                row.put("full_name", p.get(1));
                row.put("email", email);
                row.put("password_hash", p.get(3));
                row.put("role", p.get(4));
                row.put("faculty", p.get(5));
                row.put("department", p.get(6));
                row.put("university_id", uniId);
                row.put("blocked", Boolean.TRUE.equals(p.get(8)));
                row.put("created_at", new Timestamp(System.currentTimeMillis()));
                users.put(id, row);
                generatedKey[0] = id;
                return 1;
            }
            if (u.startsWith("UPDATE USERS SET FULL_NAME = ?, FACULTY = ?, DEPARTMENT = ?, UNIVERSITY_ID = ?, PASSWORD_HASH = ? WHERE ID = ?")) {
                int id = num(p.get(6));
                Map<String, Object> row = users.get(id);
                if (row == null) return 0;
                checkUniqueUniversityId(str(p.get(4)), id);
                row.put("full_name", p.get(1));
                row.put("faculty", p.get(2));
                row.put("department", p.get(3));
                row.put("university_id", p.get(4));
                row.put("password_hash", p.get(5));
                return 1;
            }
            if (u.startsWith("UPDATE USERS SET FULL_NAME = ?, FACULTY = ?, DEPARTMENT = ?, UNIVERSITY_ID = ? WHERE ID = ?")) {
                int id = num(p.get(5));
                Map<String, Object> row = users.get(id);
                if (row == null) return 0;
                checkUniqueUniversityId(str(p.get(4)), id);
                row.put("full_name", p.get(1));
                row.put("faculty", p.get(2));
                row.put("department", p.get(3));
                row.put("university_id", p.get(4));
                return 1;
            }
            if (u.startsWith("UPDATE USERS SET FULL_NAME = ?, EMAIL = ?, ROLE = ?, FACULTY = ?, DEPARTMENT = ?, UNIVERSITY_ID = ?, BLOCKED = ? WHERE ID = ?")) {
                int id = num(p.get(8));
                Map<String, Object> row = users.get(id);
                if (row == null) return 0;
                checkUniqueEmail(str(p.get(2)), id);
                checkUniqueUniversityId(str(p.get(6)), id);
                row.put("full_name", p.get(1));
                row.put("email", p.get(2));
                row.put("role", p.get(3));
                row.put("faculty", p.get(4));
                row.put("department", p.get(5));
                row.put("university_id", p.get(6));
                row.put("blocked", Boolean.TRUE.equals(p.get(7)));
                return 1;
            }
            if (u.startsWith("UPDATE USERS SET PASSWORD_HASH = ? WHERE ID = ?")) {
                Map<String, Object> row = users.get(num(p.get(2)));
                if (row == null) return 0;
                row.put("password_hash", p.get(1));
                return 1;
            }
            if (u.startsWith("UPDATE USERS SET BLOCKED = ? WHERE ID = ?")) {
                Map<String, Object> row = users.get(num(p.get(2)));
                if (row == null) return 0;
                row.put("blocked", Boolean.TRUE.equals(p.get(1)));
                return 1;
            }
            if (u.startsWith("UPDATE USERS SET ROLE = ? WHERE ID = ?")) {
                Map<String, Object> row = users.get(num(p.get(2)));
                if (row == null) return 0;
                row.put("role", p.get(1));
                return 1;
            }
            if (u.startsWith("DELETE FROM USERS WHERE ID = ?")) {
                int uid = num(p.get(1));
                if (users.remove(uid) == null) return 0;
                reservations.values().removeIf(r -> num(r.get("user_id")) == uid);
                return 1;
            }

            // --- RESOURCES & SUBTYPES ---
            if (u.startsWith("INSERT INTO RESOURCES ")) {
                int id = resourceSeq.incrementAndGet();
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", id);
                row.put("name", p.get(1));
                row.put("description", p.get(2));
                row.put("resource_type", p.get(3));
                row.put("category", p.get(4));
                row.put("faculty", p.get(5));
                row.put("department", p.get(6));
                row.put("location", p.get(7));
                row.put("capacity", p.get(8));
                row.put("availability_status", p.get(9));
                row.put("operating_hours", p.get(10));
                row.put("image_path", p.get(11));
                row.put("student_accessible", Boolean.TRUE.equals(p.get(12)));
                row.put("managed_by_lab_admin_id", p.get(13));
                row.put("created_at", new Timestamp(System.currentTimeMillis()));
                resources.put(id, row);
                generatedKey[0] = id;
                return 1;
            }
            if (u.startsWith("UPDATE RESOURCES SET NAME = ?")) {
                int id = num(p.get(14));
                Map<String, Object> row = resources.get(id);
                if (row == null) return 0;
                row.put("name", p.get(1));
                row.put("description", p.get(2));
                row.put("resource_type", p.get(3));
                row.put("category", p.get(4));
                row.put("faculty", p.get(5));
                row.put("department", p.get(6));
                row.put("location", p.get(7));
                row.put("capacity", p.get(8));
                row.put("availability_status", p.get(9));
                row.put("operating_hours", p.get(10));
                row.put("image_path", p.get(11));
                row.put("student_accessible", Boolean.TRUE.equals(p.get(12)));
                row.put("managed_by_lab_admin_id", p.get(13));
                return 1;
            }
            if (u.startsWith("UPDATE RESOURCES SET AVAILABILITY_STATUS = ? WHERE ID = ?")) {
                Map<String, Object> row = resources.get(num(p.get(2)));
                if (row == null) return 0;
                row.put("availability_status", p.get(1));
                return 1;
            }
            if (u.startsWith("DELETE FROM RESOURCES WHERE ID = ?")) {
                int rid = num(p.get(1));
                if (resources.remove(rid) == null) return 0;
                laboratories.remove(rid);
                computerWorkstations.remove(rid);
                scientificEquipment.remove(rid);
                meetingRooms.remove(rid);
                maintenanceSchedules.values().removeIf(m -> num(m.get("resource_id")) == rid);
                Set<Integer> removedResIds = new LinkedHashSet<>();
                reservations.values().removeIf(r -> {
                    if (num(r.get("resource_id")) == rid) {
                        removedResIds.add(num(r.get("id")));
                        return true;
                    }
                    return false;
                });
                approvalHistory.values().removeIf(h -> removedResIds.contains(num(h.get("reservation_id"))));
                return 1;
            }
            if (u.startsWith("INSERT INTO LABORATORIES ")) {
                int rid = num(p.get(1));
                Map<String, Object> r = new LinkedHashMap<>();
                r.put("resource_id", rid);
                r.put("lab_number", p.get(2));
                r.put("lab_supervisor", p.get(3));
                r.put("available_workstations", p.get(4));
                r.put("supported_activities", p.get(5));
                laboratories.put(rid, r);
                return 1;
            }
            if (u.startsWith("UPDATE LABORATORIES ")) {
                Map<String, Object> r = laboratories.get(num(p.get(5)));
                if (r == null) return 0;
                r.put("lab_number", p.get(1));
                r.put("lab_supervisor", p.get(2));
                r.put("available_workstations", p.get(3));
                r.put("supported_activities", p.get(4));
                return 1;
            }
            if (u.startsWith("DELETE FROM LABORATORIES ")) {
                return laboratories.remove(num(p.get(1))) != null ? 1 : 0;
            }
            if (u.startsWith("INSERT INTO COMPUTER_WORKSTATIONS ")) {
                int rid = num(p.get(1));
                Map<String, Object> r = new LinkedHashMap<>();
                r.put("resource_id", rid);
                r.put("computer_specs", p.get(2));
                r.put("installed_software", p.get(3));
                r.put("operating_system", p.get(4));
                computerWorkstations.put(rid, r);
                return 1;
            }
            if (u.startsWith("UPDATE COMPUTER_WORKSTATIONS ")) {
                Map<String, Object> r = computerWorkstations.get(num(p.get(4)));
                if (r == null) return 0;
                r.put("computer_specs", p.get(1));
                r.put("installed_software", p.get(2));
                r.put("operating_system", p.get(3));
                return 1;
            }
            if (u.startsWith("DELETE FROM COMPUTER_WORKSTATIONS ")) {
                return computerWorkstations.remove(num(p.get(1))) != null ? 1 : 0;
            }
            if (u.startsWith("INSERT INTO SCIENTIFIC_EQUIPMENT ")) {
                int rid = num(p.get(1));
                Map<String, Object> r = new LinkedHashMap<>();
                r.put("resource_id", rid);
                r.put("equipment_model", p.get(2));
                r.put("serial_number", p.get(3));
                r.put("usage_instructions", p.get(4));
                r.put("required_training", p.get(5));
                scientificEquipment.put(rid, r);
                return 1;
            }
            if (u.startsWith("UPDATE SCIENTIFIC_EQUIPMENT ")) {
                Map<String, Object> r = scientificEquipment.get(num(p.get(5)));
                if (r == null) return 0;
                r.put("equipment_model", p.get(1));
                r.put("serial_number", p.get(2));
                r.put("usage_instructions", p.get(3));
                r.put("required_training", p.get(4));
                return 1;
            }
            if (u.startsWith("DELETE FROM SCIENTIFIC_EQUIPMENT ")) {
                return scientificEquipment.remove(num(p.get(1))) != null ? 1 : 0;
            }
            if (u.startsWith("INSERT INTO MEETING_ROOMS ")) {
                int rid = num(p.get(1));
                Map<String, Object> r = new LinkedHashMap<>();
                r.put("resource_id", rid);
                r.put("room_number", p.get(2));
                r.put("seating_capacity", p.get(3));
                r.put("available_facilities", p.get(4));
                meetingRooms.put(rid, r);
                return 1;
            }
            if (u.startsWith("UPDATE MEETING_ROOMS ")) {
                Map<String, Object> r = meetingRooms.get(num(p.get(4)));
                if (r == null) return 0;
                r.put("room_number", p.get(1));
                r.put("seating_capacity", p.get(2));
                r.put("available_facilities", p.get(3));
                return 1;
            }
            if (u.startsWith("DELETE FROM MEETING_ROOMS ")) {
                return meetingRooms.remove(num(p.get(1))) != null ? 1 : 0;
            }

            // --- RESERVATIONS & HISTORY ---
            if (u.startsWith("INSERT INTO RESERVATIONS ")) {
                int id = reservationSeq.incrementAndGet();
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", id);
                row.put("user_id", p.get(1));
                row.put("resource_id", p.get(2));
                row.put("reservation_date", p.get(3));
                row.put("start_time", p.get(4));
                row.put("end_time", p.get(5));
                row.put("purpose", p.get(6));
                row.put("status", p.get(7));
                row.put("rejection_reason", null);
                row.put("approved_by", null);
                Timestamp now = new Timestamp(System.currentTimeMillis());
                row.put("created_at", now);
                row.put("updated_at", now);
                reservations.put(id, row);
                generatedKey[0] = id;
                return 1;
            }
            if (u.startsWith("UPDATE RESERVATIONS SET STATUS = ?, APPROVED_BY = ?, REJECTION_REASON = NULL WHERE ID = ?")) {
                Map<String, Object> row = reservations.get(num(p.get(3)));
                if (row == null) return 0;
                row.put("status", p.get(1));
                row.put("approved_by", p.get(2));
                row.put("rejection_reason", null);
                row.put("updated_at", new Timestamp(System.currentTimeMillis()));
                return 1;
            }
            if (u.startsWith("UPDATE RESERVATIONS SET STATUS = ?, REJECTION_REASON = ?, APPROVED_BY = ? WHERE ID = ?")) {
                Map<String, Object> row = reservations.get(num(p.get(4)));
                if (row == null) return 0;
                row.put("status", p.get(1));
                row.put("rejection_reason", p.get(2));
                row.put("approved_by", p.get(3));
                row.put("updated_at", new Timestamp(System.currentTimeMillis()));
                return 1;
            }
            if (u.startsWith("UPDATE RESERVATIONS SET STATUS = ? WHERE ID = ?")) {
                Map<String, Object> row = reservations.get(num(p.get(2)));
                if (row == null) return 0;
                row.put("status", p.get(1));
                row.put("updated_at", new Timestamp(System.currentTimeMillis()));
                return 1;
            }
            if (u.startsWith("INSERT INTO RESERVATION_APPROVAL_HISTORY ")) {
                int id = historySeq.incrementAndGet();
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", id);
                row.put("reservation_id", p.get(1));
                row.put("action_by", p.get(2));
                row.put("previous_status", p.get(3));
                row.put("new_status", p.get(4));
                row.put("notes", p.get(5));
                row.put("action_at", new Timestamp(System.currentTimeMillis()));
                approvalHistory.put(id, row);
                generatedKey[0] = id;
                return 1;
            }

            // --- MAINTENANCE ---
            if (u.startsWith("INSERT INTO MAINTENANCE_SCHEDULES ")) {
                int id = maintenanceSeq.incrementAndGet();
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", id);
                row.put("resource_id", p.get(1));
                row.put("scheduled_by", p.get(2));
                row.put("maintenance_date", p.get(3));
                row.put("start_time", p.get(4));
                row.put("end_time", p.get(5));
                row.put("reason", p.get(6));
                row.put("status", p.get(7));
                row.put("created_at", new Timestamp(System.currentTimeMillis()));
                maintenanceSchedules.put(id, row);
                generatedKey[0] = id;
                return 1;
            }
            if (u.startsWith("UPDATE MAINTENANCE_SCHEDULES SET STATUS = ? WHERE ID = ?")) {
                Map<String, Object> row = maintenanceSchedules.get(num(p.get(2)));
                if (row == null) return 0;
                row.put("status", p.get(1));
                return 1;
            }
            if (u.startsWith("DELETE FROM MAINTENANCE_SCHEDULES WHERE ID = ?")) {
                return maintenanceSchedules.remove(num(p.get(1))) != null ? 1 : 0;
            }

            // --- ADMIN CONFIG ---
            if (u.startsWith("INSERT INTO FACULTIES ")) {
                int id = facultySeq.incrementAndGet();
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", id);
                row.put("name", p.get(1));
                faculties.put(id, row);
                generatedKey[0] = id;
                return 1;
            }
            if (u.startsWith("DELETE FROM FACULTIES WHERE ID = ?")) {
                int fid = num(p.get(1));
                if (faculties.remove(fid) == null) return 0;
                departments.values().removeIf(d -> num(d.get("faculty_id")) == fid);
                return 1;
            }
            if (u.startsWith("INSERT INTO DEPARTMENTS ")) {
                int id = deptSeq.incrementAndGet();
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", id);
                row.put("faculty_id", p.get(1));
                row.put("name", p.get(2));
                departments.put(id, row);
                generatedKey[0] = id;
                return 1;
            }
            if (u.startsWith("DELETE FROM DEPARTMENTS WHERE ID = ?")) {
                return departments.remove(num(p.get(1))) != null ? 1 : 0;
            }
            if (u.startsWith("INSERT INTO RESOURCE_CATEGORIES ")) {
                int id = categorySeq.incrementAndGet();
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", id);
                row.put("name", p.get(1));
                row.put("description", p.get(2));
                categories.put(id, row);
                generatedKey[0] = id;
                return 1;
            }
            if (u.startsWith("DELETE FROM RESOURCE_CATEGORIES WHERE ID = ?")) {
                return categories.remove(num(p.get(1))) != null ? 1 : 0;
            }
            if (u.startsWith("UPDATE SYSTEM_SETTINGS SET SETTING_VALUE = ?, DESCRIPTION = ? WHERE SETTING_KEY = ?")) {
                Map<String, Object> row = settings.get(str(p.get(3)));
                if (row == null) return 0;
                row.put("setting_value", p.get(1));
                row.put("description", p.get(2));
                return 1;
            }
            if (u.startsWith("UPDATE SYSTEM_SETTINGS SET SETTING_VALUE = ? WHERE SETTING_KEY = ?")) {
                Map<String, Object> row = settings.get(str(p.get(2)));
                if (row == null) return 0;
                row.put("setting_value", p.get(1));
                return 1;
            }
            if (u.startsWith("INSERT INTO SYSTEM_SETTINGS ")) {
                String k = str(p.get(1));
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("setting_key", k);
                row.put("setting_value", p.get(2));
                row.put("description", p.get(3));
                settings.put(k, row);
                return 1;
            }

            throw new SQLException("Unsupported UPDATE SQL in InMemoryLabJdbcDriver: " + sql);
        }

        private void checkUniqueEmail(String email, int excludeId) throws SQLException {
            for (Map<String, Object> u : users.values()) {
                if (num(u.get("id")) != excludeId && eqIgnoreCase(str(u.get("email")), email)) {
                    throw new SQLException("Duplicate email: " + email, "23000", 1062);
                }
            }
        }

        private void checkUniqueUniversityId(String uniId, int excludeId) throws SQLException {
            for (Map<String, Object> u : users.values()) {
                if (num(u.get("id")) != excludeId && eqIgnoreCase(str(u.get("university_id")), uniId)) {
                    throw new SQLException("Duplicate university_id: " + uniId, "23000", 1062);
                }
            }
        }

        private Map<String, Object> joinResourceRow(Map<String, Object> base) {
            int rid = num(base.get("id"));
            Map<String, Object> row = new LinkedHashMap<>(base);
            Map<String, Object> lab = laboratories.get(rid);
            row.put("lab_number", lab != null ? lab.get("lab_number") : null);
            row.put("lab_supervisor", lab != null ? lab.get("lab_supervisor") : null);
            row.put("available_workstations", lab != null ? lab.get("available_workstations") : null);
            row.put("supported_activities", lab != null ? lab.get("supported_activities") : null);

            Map<String, Object> cw = computerWorkstations.get(rid);
            row.put("computer_specs", cw != null ? cw.get("computer_specs") : null);
            row.put("installed_software", cw != null ? cw.get("installed_software") : null);
            row.put("operating_system", cw != null ? cw.get("operating_system") : null);

            Map<String, Object> se = scientificEquipment.get(rid);
            row.put("equipment_model", se != null ? se.get("equipment_model") : null);
            row.put("serial_number", se != null ? se.get("serial_number") : null);
            row.put("usage_instructions", se != null ? se.get("usage_instructions") : null);
            row.put("required_training", se != null ? se.get("required_training") : null);

            Map<String, Object> mr = meetingRooms.get(rid);
            row.put("room_number", mr != null ? mr.get("room_number") : null);
            row.put("seating_capacity", mr != null ? mr.get("seating_capacity") : null);
            row.put("available_facilities", mr != null ? mr.get("available_facilities") : null);
            return row;
        }

        private static boolean isActiveReservation(String status) {
            return "PENDING_APPROVAL".equalsIgnoreCase(status) || "APPROVED".equalsIgnoreCase(status);
        }

        private static boolean isActiveMaintenance(String status) {
            return "SCHEDULED".equalsIgnoreCase(status) || "IN_PROGRESS".equalsIgnoreCase(status);
        }

        private static boolean overlaps(LocalTime existStart, LocalTime existEnd, LocalTime reqStart, LocalTime reqEnd) {
            return existStart.isBefore(reqEnd) && existEnd.isAfter(reqStart);
        }

        private static LocalDate toLocalDate(Object o) {
            if (o instanceof Date) return ((Date) o).toLocalDate();
            if (o instanceof LocalDate) return (LocalDate) o;
            return LocalDate.parse(String.valueOf(o));
        }

        private static LocalTime toLocalTime(Object o) {
            if (o instanceof Time) return ((Time) o).toLocalTime();
            if (o instanceof LocalTime) return (LocalTime) o;
            return LocalTime.parse(String.valueOf(o));
        }

        private static String str(Object o) {
            return o == null ? null : String.valueOf(o);
        }

        private static int num(Object o) {
            return o == null ? 0 : ((Number) o).intValue();
        }

        private static int compareStrings(String a, String b) {
            if (a == null && b == null) return 0;
            if (a == null) return -1;
            if (b == null) return 1;
            return a.compareToIgnoreCase(b);
        }

        private static boolean eqIgnoreCase(String a, String b) {
            if (a == null && b == null) return true;
            if (a == null || b == null) return false;
            return a.equalsIgnoreCase(b);
        }

        private static ResultSet singleIntResult(String col, int val) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put(col, val);
            return buildResultSet(Collections.singletonList(row));
        }
    }

    private static ResultSet buildResultSet(final List<Map<String, Object>> rows) {
        final int[] cursor = new int[]{-1};
        final boolean[] lastWasNull = new boolean[]{false};

        return (ResultSet) Proxy.newProxyInstance(
                ResultSet.class.getClassLoader(),
                new Class<?>[]{ResultSet.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    switch (name) {
                        case "next":
                            cursor[0]++;
                            return cursor[0] < rows.size();
                        case "wasNull":
                            return lastWasNull[0];
                        case "close":
                            return null;
                        case "getInt": {
                            Object v = getColumnValue(rows.get(cursor[0]), args[0], lastWasNull);
                            return v == null ? 0 : ((Number) v).intValue();
                        }
                        case "getString": {
                            Object v = getColumnValue(rows.get(cursor[0]), args[0], lastWasNull);
                            return v == null ? null : String.valueOf(v);
                        }
                        case "getBoolean": {
                            Object v = getColumnValue(rows.get(cursor[0]), args[0], lastWasNull);
                            if (v == null) return false;
                            if (v instanceof Boolean) return v;
                            if (v instanceof Number) return ((Number) v).intValue() != 0;
                            return Boolean.parseBoolean(String.valueOf(v));
                        }
                        case "getDate": {
                            Object v = getColumnValue(rows.get(cursor[0]), args[0], lastWasNull);
                            return (Date) v;
                        }
                        case "getTime": {
                            Object v = getColumnValue(rows.get(cursor[0]), args[0], lastWasNull);
                            return (Time) v;
                        }
                        case "getTimestamp": {
                            Object v = getColumnValue(rows.get(cursor[0]), args[0], lastWasNull);
                            return (Timestamp) v;
                        }
                        case "getObject":
                            return getColumnValue(rows.get(cursor[0]), args[0], lastWasNull);
                        default:
                            return defaultReturnValue(method.getReturnType());
                    }
                }
        );
    }

    private static Object getColumnValue(Map<String, Object> row, Object key, boolean[] lastWasNull) throws SQLException {
        Object val;
        if (key instanceof Integer) {
            int idx = (Integer) key - 1;
            List<Object> values = new ArrayList<>(row.values());
            if (idx < 0 || idx >= values.size()) {
                throw new SQLException("Column index out of bounds: " + key);
            }
            val = values.get(idx);
        } else {
            String colName = String.valueOf(key);
            if (row.containsKey(colName)) {
                val = row.get(colName);
            } else {
                val = null;
                boolean found = false;
                for (Map.Entry<String, Object> e : row.entrySet()) {
                    if (e.getKey().equalsIgnoreCase(colName)) {
                        val = e.getValue();
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    throw new SQLException("Column not found in ResultSet: " + colName);
                }
            }
        }
        lastWasNull[0] = (val == null);
        return val;
    }

    private static Object defaultReturnValue(Class<?> returnType) {
        if (!returnType.isPrimitive()) return null;
        if (returnType == boolean.class) return false;
        if (returnType == int.class) return 0;
        if (returnType == long.class) return 0L;
        if (returnType == double.class) return 0.0;
        if (returnType == float.class) return 0.0f;
        if (returnType == short.class) return (short) 0;
        if (returnType == byte.class) return (byte) 0;
        if (returnType == char.class) return '\0';
        return null;
    }
}
