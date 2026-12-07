package com.telious.worksphere.security;

import com.telious.worksphere.domain.AuditLog;
import com.telious.worksphere.repository.AuditLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Writes security/activity events to the AUDIT_LOG table (OWASP A09 - Security
 * Logging & Monitoring).
 *
 * <p>Each write runs in its own transaction ({@code REQUIRES_NEW}) so that an
 * audit record for a failed/rolled-back action still persists - you want the
 * trail of the <em>attempt</em>, not just successes.
 */
@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String username, String action, String entity, String entityId, String details) {
        AuditLog entry = new AuditLog(
                username != null ? username : "ANONYMOUS",
                action,
                entity,
                entityId,
                details,
                currentIp());
        auditLogRepository.save(entry);
    }

    /** Convenience for auth events with no specific entity. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordAuth(String username, String action, String details) {
        record(username, action, null, null, details);
    }

    /** Best-effort extraction of the client IP from the current request, if any. */
    private String currentIp() {
        try {
            ServletRequestAttributes attrs =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs == null) {
                return null;
            }
            HttpServletRequest request = attrs.getRequest();
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                // First hop is the original client; take it, trim the rest.
                return forwarded.split(",")[0].trim();
            }
            return request.getRemoteAddr();
        } catch (Exception e) {
            return null;
        }
    }
}
