package com.telious.worksphere.domain;

/**
 * The three access levels in the system.
 *
 * <p>Spring Security expects authorities prefixed with {@code ROLE_} when you use
 * {@code hasRole(...)}. We store the bare name (e.g. "ADMIN") in the database and
 * add the prefix when building the {@code GrantedAuthority} (see
 * {@code CustomUserDetailsService}).
 */
public enum Role {
    /** Full access: manage employees, departments, users; see everything. */
    ADMIN,
    /** Approves/rejects leave for employees in their own department. */
    MANAGER,
    /** Marks own attendance, applies for leave, views own records only. */
    EMPLOYEE
}
