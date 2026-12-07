package com.telious.worksphere.repository;

import com.telious.worksphere.domain.Department;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Spring Data JPA repository. By extending {@link JpaRepository} we get CRUD
 * methods (save, findById, findAll, delete...) for free - Spring generates the
 * implementation at runtime. All queries are parameterized, so there is no SQL
 * injection surface here.
 */
public interface DepartmentRepository extends JpaRepository<Department, Long> {

    Optional<Department> findByName(String name);
}
