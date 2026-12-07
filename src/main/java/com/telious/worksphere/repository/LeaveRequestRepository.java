package com.telious.worksphere.repository;

import com.telious.worksphere.domain.LeaveRequest;
import com.telious.worksphere.domain.LeaveStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    List<LeaveRequest> findByEmployeeIdOrderByAppliedOnDesc(Long employeeId);

    long countByStatus(LeaveStatus status);

    /**
     * All requests of a status, with the employee (and department) eagerly fetched.
     * The JOIN FETCH is required because open-in-view is disabled: the view renders
     * {@code request.employee...} after the transaction has closed, so the data must
     * be loaded up front.
     */
    @Query("""
            SELECT lr FROM LeaveRequest lr
            JOIN FETCH lr.employee e
            LEFT JOIN FETCH e.department
            WHERE lr.status = :status
            ORDER BY lr.appliedOn DESC
            """)
    List<LeaveRequest> findByStatusWithEmployee(@Param("status") LeaveStatus status);

    /** Pending requests for employees in a given department (manager view). */
    @Query("""
            SELECT lr FROM LeaveRequest lr
            JOIN FETCH lr.employee e
            LEFT JOIN FETCH e.department d
            WHERE lr.status = :status
              AND d.id = :departmentId
            ORDER BY lr.appliedOn DESC
            """)
    List<LeaveRequest> findByStatusAndDepartment(@Param("status") LeaveStatus status,
                                                 @Param("departmentId") Long departmentId);
}
