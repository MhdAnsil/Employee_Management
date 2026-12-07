package com.telious.worksphere.api;

import com.telious.worksphere.domain.EmployeeStatus;
import com.telious.worksphere.dto.EmployeeForm;
import com.telious.worksphere.dto.EmployeeResponse;
import com.telious.worksphere.service.EmployeeService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST API for employees (JSON). Secured by JWT (see SecurityConfig: /api/**
 * requires a valid bearer token; this resource is limited to ADMIN/MANAGER).
 *
 * <p>Note it returns {@link EmployeeResponse} DTOs, never entities - the API
 * surface is explicit and leaks no internal fields.
 */
@RestController
@RequestMapping("/api/employees")
public class EmployeeRestController {

    private final EmployeeService employeeService;

    public EmployeeRestController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @GetMapping
    public Page<EmployeeResponse> list(@RequestParam(required = false) String keyword,
                                       @RequestParam(required = false) EmployeeStatus status,
                                       @RequestParam(required = false) String designation,
                                       @PageableDefault(size = 20, sort = "firstName") Pageable pageable) {
        return employeeService.search(keyword, status, designation, pageable);
    }

    @GetMapping("/{id}")
    public EmployeeResponse get(@PathVariable Long id) {
        return employeeService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public EmployeeResponse create(@Valid @RequestBody EmployeeForm form) {
        return employeeService.create(form);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public EmployeeResponse update(@PathVariable Long id, @Valid @RequestBody EmployeeForm form) {
        return employeeService.update(id, form);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        employeeService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
