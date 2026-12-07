package com.telious.worksphere.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * A department within the organisation (Engineering, Marketing, ...).
 *
 * <p>JPA entity = a plain Java class mapped to a database table. Hibernate reads
 * these annotations to generate SQL at runtime, so we rarely write SQL by hand
 * for ordinary CRUD. Getters/setters are written out (no Lombok) so every line
 * is visible and explainable in an interview.
 */
@Entity
@Table(name = "DEPARTMENT")
public class Department {

    /**
     * Primary key. IDENTITY = the database generates the value (Oracle 12c+
     * IDENTITY column). Hibernate reads the generated id back after insert.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "DEPT_ID")
    private Long id;

    @Column(name = "NAME", nullable = false, unique = true, length = 100)
    private String name;

    @Column(name = "LOCATION", length = 100)
    private String location;

    protected Department() {
        // JPA requires a no-arg constructor.
    }

    public Department(String name, String location) {
        this.name = name;
        this.location = location;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }
}
