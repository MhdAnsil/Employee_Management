package com.telious.worksphere.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Security/activity audit trail. Two sources write here:
 * <ol>
 *   <li>the application ({@code AuditService}) for auth events and sensitive
 *       actions (login success/failure, lockout, employee delete, leave
 *       approval), and</li>
 *   <li>the database itself, via PL/SQL audit triggers on sensitive tables.</li>
 * </ol>
 * Audit rows are append-only in practice (the app never updates/deletes them).
 */
@Entity
@Table(name = "AUDIT_LOG")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "AUDIT_ID")
    private Long id;

    /** Who performed the action (username, or "SYSTEM"/"ANONYMOUS"). */
    @Column(name = "USERNAME", length = 60)
    private String username;

    /** What happened, e.g. LOGIN_SUCCESS, LOGIN_FAILURE, LEAVE_APPROVED. */
    @Column(name = "ACTION", nullable = false, length = 60)
    private String action;

    /** The affected entity type, e.g. EMPLOYEE, LEAVE_REQUEST (nullable). */
    @Column(name = "ENTITY", length = 60)
    private String entity;

    /** The affected entity's id (nullable). */
    @Column(name = "ENTITY_ID", length = 60)
    private String entityId;

    /** Free-text details (kept short; never store secrets here). */
    @Column(name = "DETAILS", length = 500)
    private String details;

    /** Source IP address of the request, when available. */
    @Column(name = "IP_ADDRESS", length = 45)
    private String ipAddress;

    @Column(name = "CREATED_AT", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    protected AuditLog() {
    }

    public AuditLog(String username, String action, String entity, String entityId,
                    String details, String ipAddress) {
        this.username = username;
        this.action = action;
        this.entity = entity;
        this.entityId = entityId;
        this.details = details;
        this.ipAddress = ipAddress;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getAction() {
        return action;
    }

    public String getEntity() {
        return entity;
    }

    public String getEntityId() {
        return entityId;
    }

    public String getDetails() {
        return details;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
