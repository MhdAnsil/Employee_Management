package com.telious.worksphere.service;

import com.telious.worksphere.domain.Department;
import com.telious.worksphere.domain.Employee;
import com.telious.worksphere.domain.EmployeeStatus;
import com.telious.worksphere.dto.EmployeeForm;
import com.telious.worksphere.dto.EmployeeResponse;
import com.telious.worksphere.exception.BusinessException;
import com.telious.worksphere.exception.ResourceNotFoundException;
import com.telious.worksphere.repository.DepartmentRepository;
import com.telious.worksphere.repository.EmployeeRepository;
import com.telious.worksphere.security.AuditService;
import com.telious.worksphere.security.CurrentUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Business operations for employees. The service layer is where authorization
 * (beyond URL rules), validation of business rules, and transactions live.
 */
@Service
@Transactional
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final AuditService auditService;
    private final CurrentUser currentUser;

    public EmployeeService(EmployeeRepository employeeRepository,
                           DepartmentRepository departmentRepository,
                           AuditService auditService,
                           CurrentUser currentUser) {
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.auditService = auditService;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public Page<EmployeeResponse> search(String keyword, EmployeeStatus status,
                                         String designation, Pageable pageable) {
        String kw = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
        String desig = (designation == null || designation.isBlank()) ? null : designation;
        return employeeRepository.search(kw, status, desig, pageable)
                .map(EmployeeResponse::from);
    }

    @Transactional(readOnly = true)
    public Employee getEntity(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Employee", id));
    }

    @Transactional(readOnly = true)
    public EmployeeResponse get(Long id) {
        return EmployeeResponse.from(getEntity(id));
    }

    @Transactional(readOnly = true)
    public List<String> distinctDesignations() {
        return employeeRepository.findDistinctDesignations();
    }

    @Transactional(readOnly = true)
    public List<Department> allDepartments() {
        return departmentRepository.findAll();
    }

    /** Create an employee. Restricted to ADMIN (defence in depth with URL rules). */
    @PreAuthorize("hasRole('ADMIN')")
    public EmployeeResponse create(EmployeeForm form) {
        employeeRepository.findByEmail(form.getEmail()).ifPresent(e -> {
            throw new BusinessException("An employee with this email already exists.");
        });
        Department dept = resolveDepartment(form.getDepartmentId());
        Employee employee = new Employee(
                form.getFirstName().trim(),
                form.getLastName().trim(),
                form.getEmail().trim().toLowerCase(),
                form.getPhone(),
                form.getDesignation(),
                form.getDateOfJoining(),
                form.getStatus(),
                dept);
        Employee saved = employeeRepository.save(employee);
        auditService.record(currentUser.username(), "EMPLOYEE_CREATED", "EMPLOYEE",
                String.valueOf(saved.getId()), "Created " + saved.getEmail());
        return EmployeeResponse.from(saved);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public EmployeeResponse update(Long id, EmployeeForm form) {
        Employee employee = getEntity(id);
        // Guard against changing to an email already used by someone else.
        employeeRepository.findByEmail(form.getEmail().trim().toLowerCase())
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new BusinessException("Another employee already uses this email.");
                });
        employee.setFirstName(form.getFirstName().trim());
        employee.setLastName(form.getLastName().trim());
        employee.setEmail(form.getEmail().trim().toLowerCase());
        employee.setPhone(form.getPhone());
        employee.setDesignation(form.getDesignation());
        employee.setDateOfJoining(form.getDateOfJoining());
        employee.setStatus(form.getStatus());
        employee.setDepartment(resolveDepartment(form.getDepartmentId()));
        auditService.record(currentUser.username(), "EMPLOYEE_UPDATED", "EMPLOYEE",
                String.valueOf(id), "Updated " + employee.getEmail());
        return EmployeeResponse.from(employee);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public void delete(Long id) {
        Employee employee = getEntity(id);
        employeeRepository.delete(employee);
        auditService.record(currentUser.username(), "EMPLOYEE_DELETED", "EMPLOYEE",
                String.valueOf(id), "Deleted " + employee.getEmail());
    }

    private Department resolveDepartment(Long departmentId) {
        return departmentRepository.findById(departmentId)
                .orElseThrow(() -> ResourceNotFoundException.of("Department", departmentId));
    }
}
