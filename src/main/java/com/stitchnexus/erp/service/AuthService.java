package com.stitchnexus.erp.service;

import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthService {

    public record UserAccount(String username, String password, String displayName, String role, String department, String employeeId, Set<String> permissions) {}

    private final Map<String, UserAccount> accounts = new LinkedHashMap<>();
    private final Map<String, UserAccount> activeSessions = new ConcurrentHashMap<>();
    private final AuditLogService auditLogService;

    public AuthService(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
        register("admin", "admin123", "Rajesh Verma (Super Admin)", "Super Administrator", "Administration", "EMP-095", Set.of("ALL"));
        register("factory", "factory123", "Vikram Malhotra (Factory Mgr)", "Factory Manager", "Production Management", "EMP-091",
                Set.of("DASHBOARD", "PRODUCTION", "STITCHING", "QUALITY", "MACHINES", "FINANCE", "REPORTS", "AI", "EXPORT"));
        register("prod", "prod123", "Suresh Nair (Production Mgr)", "Production Manager", "Production Management", "EMP-092",
                Set.of("DASHBOARD", "PRODUCTION", "PLANNING", "CUTTING", "STITCHING", "FINISHING", "PACKING", "DISPATCH", "MACHINES", "REPORTS"));
        register("supervisor", "sup123", "Meena Kumari (Stitching Sup)", "Department Supervisor", "Stitching Department", "EMP-093",
                Set.of("DASHBOARD", "ATTENDANCE", "PRODUCTION", "STITCHING", "EXCESS_STITCHING", "FINISHING", "QUALITY"));
        register("qc", "qc123", "Ananya Sharma (QC Inspector)", "Quality Inspector", "Quality Control", "EMP-061",
                Set.of("DASHBOARD", "QUALITY", "REWORK", "EXCESS_STITCHING", "REPORTS"));
        register("hr", "hr123", "Priya Nair (HR Manager)", "HR Manager", "Administration", "EMP-096",
                Set.of("DASHBOARD", "EMPLOYEES", "ATTENDANCE", "SHIFTS", "PAYROLL", "REPORTS"));
        register("accounts", "acc123", "Arjun Mehta (Accountant)", "Accountant", "Administration", "EMP-097",
                Set.of("DASHBOARD", "PAYROLL", "FINANCE", "CUSTOMERS", "SUPPLIERS", "EXPORT", "REPORTS"));
        register("inventory", "inv123", "Deepak Joshi (Inventory Mgr)", "Inventory Manager", "Warehouse", "EMP-085",
                Set.of("DASHBOARD", "FABRIC", "BOM", "SUPPLIERS", "PACKING", "DISPATCH", "REPORTS"));
        register("employee", "emp123", "Ramesh Kumar (Operator)", "Employee", "Stitching Department", "EMP-014",
                Set.of("DASHBOARD", "SELF_PRODUCTION", "SELF_ATTENDANCE"));
    }

    private void register(String u, String p, String name, String role, String dept, String empId, Set<String> perms) {
        accounts.put(u.toLowerCase(), new UserAccount(u, p, name, role, dept, empId, perms));
    }

    public Optional<Map<String, Object>> login(String username, String password) {
        if (username == null || password == null) return Optional.empty();
        UserAccount acc = accounts.get(username.trim().toLowerCase());
        if (acc == null || !acc.password().equals(password)) {
            return Optional.empty();
        }
        String token = UUID.randomUUID().toString();
        activeSessions.put(token, acc);
        auditLogService.log(acc.role(), acc.username(), "AUTH", "LOGIN", acc.employeeId(), "User logged in");
        return Optional.of(toSessionMap(token, acc));
    }

    public void logout(String token) {
        if (token != null) {
            UserAccount acc = activeSessions.remove(token);
            if (acc != null) {
                auditLogService.log(acc.role(), acc.username(), "AUTH", "LOGOUT", acc.employeeId(), "User logged out");
            }
        }
    }

    public Optional<UserAccount> resolveToken(String token) {
        if (token == null || token.isBlank()) return Optional.empty();
        return Optional.ofNullable(activeSessions.get(token));
    }

    public List<Map<String, Object>> listDemoRoles() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (UserAccount acc : accounts.values()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("username", acc.username());
            m.put("displayName", acc.displayName());
            m.put("role", acc.role());
            m.put("department", acc.department());
            m.put("employeeId", acc.employeeId());
            m.put("permissions", acc.permissions());
            out.add(m);
        }
        return out;
    }

    public Map<String, Object> toSessionMap(String token, UserAccount acc) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("token", token);
        m.put("username", acc.username());
        m.put("displayName", acc.displayName());
        m.put("role", acc.role());
        m.put("department", acc.department());
        m.put("employeeId", acc.employeeId());
        m.put("permissions", acc.permissions());
        return m;
    }
}
