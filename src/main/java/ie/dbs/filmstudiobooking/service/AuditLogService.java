package ie.dbs.filmstudiobooking.service;

import ie.dbs.filmstudiobooking.model.AuditLog;
import ie.dbs.filmstudiobooking.model.Customer;
import ie.dbs.filmstudiobooking.repository.AuditLogRepository;
import ie.dbs.filmstudiobooking.repository.CustomerRepository;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.Principal;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final CustomerRepository customerRepository;

    public AuditLogService(
            AuditLogRepository auditLogRepository,
            CustomerRepository customerRepository) {

        this.auditLogRepository = auditLogRepository;
        this.customerRepository = customerRepository;
    }

    // ==========================================
    // RECORD AUTHENTICATED USER ACTIVITY
    // ==========================================

    @Transactional
    public void log(
            Principal principal,
            String action,
            String entityName,
            Long entityId,
            String oldValue,
            String newValue,
            String description,
            HttpServletRequest request) {

        if (principal == null) {
            throw new IllegalArgumentException(
                    "Authenticated user required");
        }

        Customer customer = customerRepository
                .findByEmailIgnoreCase(principal.getName())
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Audit user not found"));

        AuditLog auditLog = new AuditLog(
                customer.getCustomerId(),
                customer.getRole(),
                action,
                entityName,
                entityId,
                limit(oldValue, 4000),
                limit(newValue, 4000),
                limit(description, 1000)
        );

        if (request != null) {
            auditLog.setIpAddress(
                    limit(request.getRemoteAddr(), 45));
        }

        auditLogRepository.save(auditLog);
    }

    // ==========================================
    // RECORD SYSTEM ACTIVITY
    // ==========================================

    @Transactional
    public void logSystem(
            String action,
            String entityName,
            Long entityId,
            String description) {

        AuditLog auditLog = new AuditLog(
                null,
                "SYSTEM",
                action,
                entityName,
                entityId,
                null,
                null,
                limit(description, 1000)
        );

        auditLogRepository.save(auditLog);
    }

    // ==========================================
    // PROTECT DATABASE COLUMN LENGTHS
    // ==========================================

    private String limit(String value, int maxLength) {

        if (value == null) {
            return null;
        }

        return value.length() > maxLength
                ? value.substring(0, maxLength)
                : value;
    }
}