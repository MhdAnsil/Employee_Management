package com.telious.worksphere.dto;

import com.telious.worksphere.domain.Employee;
import com.telious.worksphere.domain.EmployeeStatus;

import java.time.LocalDate;

/**
 * Read-only view of an employee returned by the REST API and used by the UI.
 *
 * <p>A Java {@code record} is a concise immutable carrier. Returning a response
 * DTO (rather than the entity) means we control exactly which fields leave the
 * application - no accidental exposure of relationships or internal state.
 */
public record EmployeeResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        String designation,
        String department,
        EmployeeStatus status,
        LocalDate dateOfJoining
) {
    /** Maps an entity to its safe response representation. */
    public static EmployeeResponse from(Employee e) {
        return new EmployeeResponse(
                e.getId(),
                e.getFullName(),
                e.getEmail(),
                e.getPhone(),
                e.getDesignation(),
                e.getDepartment() != null ? e.getDepartment().getName() : null,
                e.getStatus(),
                e.getDateOfJoining()
        );
    }
}
