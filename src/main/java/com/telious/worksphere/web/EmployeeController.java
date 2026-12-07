package com.telious.worksphere.web;

import com.telious.worksphere.domain.Employee;
import com.telious.worksphere.domain.EmployeeStatus;
import com.telious.worksphere.dto.EmployeeForm;
import com.telious.worksphere.service.DashboardService;
import com.telious.worksphere.service.EmployeeService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ModelAttribute;

@Controller
public class EmployeeController {

    private final EmployeeService employeeService;
    private final DashboardService dashboardService;

    public EmployeeController(EmployeeService employeeService, DashboardService dashboardService) {
        this.employeeService = employeeService;
        this.dashboardService = dashboardService;
    }

    /** The main Employees screen: KPI cards + searchable, sortable, paged table. */
    @GetMapping("/employees")
    public String list(@RequestParam(required = false) String keyword,
                       @RequestParam(required = false) String status,
                       @RequestParam(required = false) String designation,
                       @PageableDefault(size = 10, sort = "firstName") Pageable pageable,
                       Model model) {

        EmployeeStatus statusFilter = parseStatus(status);
        Page<?> page = employeeService.search(keyword, statusFilter, designation, pageable);

        model.addAttribute("active", "employees");
        model.addAttribute("stats", dashboardService.build());
        model.addAttribute("page", page);
        model.addAttribute("keyword", keyword);
        model.addAttribute("statusFilter", status);
        model.addAttribute("designationFilter", designation);
        model.addAttribute("designations", employeeService.distinctDesignations());
        model.addAttribute("statuses", EmployeeStatus.values());
        return "employees/list";
    }

    @GetMapping("/employees/new")
    public String newForm(Model model) {
        model.addAttribute("active", "employees");
        model.addAttribute("employeeForm", new EmployeeForm());
        model.addAttribute("departments", employeeService.allDepartments());
        model.addAttribute("statuses", EmployeeStatus.values());
        model.addAttribute("formMode", "new");
        return "employees/form";
    }

    @PostMapping("/employees")
    public String create(@Valid @ModelAttribute("employeeForm") EmployeeForm form,
                         BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            return repopulateForm(model, "new");
        }
        employeeService.create(form);
        return "redirect:/employees";
    }

    @GetMapping("/employees/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Employee e = employeeService.getEntity(id);
        EmployeeForm form = new EmployeeForm();
        form.setFirstName(e.getFirstName());
        form.setLastName(e.getLastName());
        form.setEmail(e.getEmail());
        form.setPhone(e.getPhone());
        form.setDesignation(e.getDesignation());
        form.setDateOfJoining(e.getDateOfJoining());
        form.setStatus(e.getStatus());
        form.setDepartmentId(e.getDepartment() != null ? e.getDepartment().getId() : null);

        model.addAttribute("active", "employees");
        model.addAttribute("employeeForm", form);
        model.addAttribute("employeeId", id);
        model.addAttribute("departments", employeeService.allDepartments());
        model.addAttribute("statuses", EmployeeStatus.values());
        model.addAttribute("formMode", "edit");
        return "employees/form";
    }

    @PostMapping("/employees/{id}")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("employeeForm") EmployeeForm form,
                         BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            model.addAttribute("employeeId", id);
            return repopulateForm(model, "edit");
        }
        employeeService.update(id, form);
        return "redirect:/employees";
    }

    @PostMapping("/employees/{id}/delete")
    public String delete(@PathVariable Long id) {
        employeeService.delete(id);
        return "redirect:/employees";
    }

    private String repopulateForm(Model model, String mode) {
        model.addAttribute("active", "employees");
        model.addAttribute("departments", employeeService.allDepartments());
        model.addAttribute("statuses", EmployeeStatus.values());
        model.addAttribute("formMode", mode);
        return "employees/form";
    }

    private EmployeeStatus parseStatus(String status) {
        if (status == null || status.isBlank() || status.equalsIgnoreCase("ALL")) {
            return null;
        }
        try {
            return EmployeeStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
