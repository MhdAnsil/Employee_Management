package com.telious.worksphere.dto;

import com.telious.worksphere.domain.EmployeeStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Backing object for the "Add / Edit Employee" form AND the REST create/update
 * body.
 *
 * <p>SECURITY - why a DTO instead of binding the {@code Employee} entity directly:
 * <ul>
 *   <li><b>Mass-assignment defence:</b> the form can only set the fields declared
 *       here. A malicious request cannot sneak in, say, an {@code id} or a
 *       relationship it should not touch.</li>
 *   <li><b>Validation:</b> the annotations below are checked server-side (with
 *       {@code @Valid}) before any business logic runs. Client-side checks are
 *       never trusted.</li>
 * </ul>
 */
public class EmployeeForm {

    @NotBlank
    @Size(max = 60)
    private String firstName;

    @NotBlank
    @Size(max = 60)
    private String lastName;

    @NotBlank
    @Email
    @Size(max = 120)
    private String email;

    /** Optional, but if present must look like a phone number. */
    @Pattern(regexp = "^$|^[+0-9][0-9\\- ]{6,19}$", message = "Invalid phone number")
    private String phone;

    @Size(max = 80)
    private String designation;

    @NotNull
    @PastOrPresent
    private LocalDate dateOfJoining;

    @NotNull
    private EmployeeStatus status = EmployeeStatus.ACTIVE;

    @NotNull
    private Long departmentId;

    // ---- getters / setters (needed for Thymeleaf form binding & Jackson) ----

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getDesignation() {
        return designation;
    }

    public void setDesignation(String designation) {
        this.designation = designation;
    }

    public LocalDate getDateOfJoining() {
        return dateOfJoining;
    }

    public void setDateOfJoining(LocalDate dateOfJoining) {
        this.dateOfJoining = dateOfJoining;
    }

    public EmployeeStatus getStatus() {
        return status;
    }

    public void setStatus(EmployeeStatus status) {
        this.status = status;
    }

    public Long getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(Long departmentId) {
        this.departmentId = departmentId;
    }
}
