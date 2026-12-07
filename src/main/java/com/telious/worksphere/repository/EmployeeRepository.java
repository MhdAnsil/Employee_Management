package com.telious.worksphere.repository;

import com.telious.worksphere.domain.Employee;
import com.telious.worksphere.domain.EmployeeStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    Optional<Employee> findByEmail(String email);

    /**
     * Search + filter + paginate the employee table in one query.
     *
     * <p>Every value is a bind parameter (":keyword", ":status", ":designation"),
     * so this is immune to SQL injection even though the user controls the search
     * box. A null filter means "no filter on this field".
     */
    @Query("""
            SELECT e FROM Employee e
            WHERE (:status IS NULL OR e.status = :status)
              AND (:designation IS NULL OR e.designation = :designation)
              AND (:keyword IS NULL
                   OR LOWER(e.firstName) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(e.lastName)  LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(e.email)     LIKE LOWER(CONCAT('%', :keyword, '%')))
            """)
    Page<Employee> search(@Param("keyword") String keyword,
                          @Param("status") EmployeeStatus status,
                          @Param("designation") String designation,
                          Pageable pageable);

    /** Distinct job titles, to populate the "All Job Title" filter dropdown. */
    @Query("SELECT DISTINCT e.designation FROM Employee e WHERE e.designation IS NOT NULL ORDER BY e.designation")
    List<String> findDistinctDesignations();

    long countByStatus(EmployeeStatus status);

    long countByDateOfJoiningAfter(LocalDate date);

    /** Department-wise headcount for the dashboard: [departmentName, count]. */
    @Query("""
            SELECT e.department.name, COUNT(e)
            FROM Employee e
            WHERE e.department IS NOT NULL
            GROUP BY e.department.name
            ORDER BY COUNT(e) DESC
            """)
    List<Object[]> countByDepartment();
}
