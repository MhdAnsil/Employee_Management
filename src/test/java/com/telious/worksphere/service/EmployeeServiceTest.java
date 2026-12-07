package com.telious.worksphere.service;

import com.telious.worksphere.domain.Department;
import com.telious.worksphere.domain.EmployeeStatus;
import com.telious.worksphere.dto.EmployeeForm;
import com.telious.worksphere.dto.EmployeeResponse;
import com.telious.worksphere.exception.BusinessException;
import com.telious.worksphere.repository.DepartmentRepository;
import com.telious.worksphere.repository.EmployeeRepository;
import com.telious.worksphere.security.AuditService;
import com.telious.worksphere.security.CurrentUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Business-logic unit tests for EmployeeService (mocked dependencies). */
class EmployeeServiceTest {

    private EmployeeRepository employeeRepository;
    private DepartmentRepository departmentRepository;
    private AuditService auditService;
    private CurrentUser currentUser;
    private EmployeeService service;

    @BeforeEach
    void setUp() {
        employeeRepository = mock(EmployeeRepository.class);
        departmentRepository = mock(DepartmentRepository.class);
        auditService = mock(AuditService.class);
        currentUser = mock(CurrentUser.class);
        service = new EmployeeService(employeeRepository, departmentRepository, auditService, currentUser);
        when(currentUser.username()).thenReturn("admin");
    }

    private EmployeeForm sampleForm() {
        EmployeeForm form = new EmployeeForm();
        form.setFirstName("Jane");
        form.setLastName("Doe");
        form.setEmail("Jane.Doe@worksphere.local");
        form.setDesignation("Engineer");
        form.setDateOfJoining(LocalDate.of(2024, 1, 1));
        form.setStatus(EmployeeStatus.ACTIVE);
        form.setDepartmentId(5L);
        return form;
    }

    @Test
    void createPersistsAndAuditsAndNormalisesEmail() {
        when(employeeRepository.findByEmail(anyString())).thenReturn(Optional.empty());
        when(departmentRepository.findById(5L)).thenReturn(Optional.of(new Department("Product", "Kochi")));
        when(employeeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        EmployeeResponse response = service.create(sampleForm());

        assertThat(response.email()).isEqualTo("jane.doe@worksphere.local"); // lower-cased
        assertThat(response.fullName()).isEqualTo("Jane Doe");
        verify(auditService).record(eqAdmin(), any(), any(), any(), any());
    }

    @Test
    void createRejectsDuplicateEmail() {
        when(employeeRepository.findByEmail(anyString()))
                .thenReturn(Optional.of(mock(com.telious.worksphere.domain.Employee.class)));

        assertThatThrownBy(() -> service.create(sampleForm()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already exists");
    }

    private String eqAdmin() {
        return org.mockito.ArgumentMatchers.eq("admin");
    }
}
