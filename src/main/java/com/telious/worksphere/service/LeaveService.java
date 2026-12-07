package com.telious.worksphere.service;

import com.telious.worksphere.domain.Employee;
import com.telious.worksphere.domain.LeaveBalance;
import com.telious.worksphere.domain.LeaveRequest;
import com.telious.worksphere.domain.LeaveStatus;
import com.telious.worksphere.dto.LeaveApplyForm;
import com.telious.worksphere.exception.BusinessException;
import com.telious.worksphere.exception.ResourceNotFoundException;
import com.telious.worksphere.repository.EmployeeRepository;
import com.telious.worksphere.repository.LeaveBalanceRepository;
import com.telious.worksphere.repository.LeaveRequestRepository;
import com.telious.worksphere.security.AuditService;
import com.telious.worksphere.security.CurrentUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.Year;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@Transactional
public class LeaveService {

    private final LeaveRequestRepository leaveRequestRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final EmployeeRepository employeeRepository;
    private final PlsqlService plsqlService;
    private final AuditService auditService;
    private final CurrentUser currentUser;

    /**
     * When true (the default, real Oracle profiles) approval runs through the
     * PL/SQL procedure PRC_APPROVE_LEAVE. When false (the "demo" profile on H2,
     * which has no PL/SQL) the same rules are applied in Java by {@link #approveInJava}.
     */
    private final boolean plsqlEnabled;

    public LeaveService(LeaveRequestRepository leaveRequestRepository,
                        LeaveBalanceRepository leaveBalanceRepository,
                        EmployeeRepository employeeRepository,
                        PlsqlService plsqlService,
                        AuditService auditService,
                        CurrentUser currentUser,
                        @Value("${worksphere.plsql.enabled:true}") boolean plsqlEnabled) {
        this.leaveRequestRepository = leaveRequestRepository;
        this.leaveBalanceRepository = leaveBalanceRepository;
        this.employeeRepository = employeeRepository;
        this.plsqlService = plsqlService;
        this.auditService = auditService;
        this.currentUser = currentUser;
        this.plsqlEnabled = plsqlEnabled;
    }

    /** Apply for leave as the currently logged-in employee. */
    public LeaveRequest applyForCurrentUser(LeaveApplyForm form) {
        Long employeeId = currentUser.employeeId();
        if (employeeId == null) {
            throw new BusinessException("Your account is not linked to an employee record.");
        }
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> ResourceNotFoundException.of("Employee", employeeId));

        if (form.getEndDate().isBefore(form.getStartDate())) {
            throw new BusinessException("End date cannot be before start date.");
        }
        int days = (int) (ChronoUnit.DAYS.between(form.getStartDate(), form.getEndDate()) + 1);

        LeaveRequest request = new LeaveRequest(employee, form.getLeaveType(),
                form.getStartDate(), form.getEndDate(), days, form.getReason());
        LeaveRequest saved = leaveRequestRepository.save(request);
        auditService.record(currentUser.username(), "LEAVE_APPLIED", "LEAVE_REQUEST",
                String.valueOf(saved.getId()), days + " day(s)");
        return saved;
    }

    @Transactional(readOnly = true)
    public List<LeaveRequest> myRequests() {
        Long employeeId = currentUser.employeeId();
        if (employeeId == null) {
            return List.of();
        }
        return leaveRequestRepository.findByEmployeeIdOrderByAppliedOnDesc(employeeId);
    }

    /** Pending requests the current user is entitled to decide on. */
    @Transactional(readOnly = true)
    public List<LeaveRequest> pendingForApprover() {
        if (currentUser.isAdmin()) {
            return leaveRequestRepository.findByStatusWithEmployee(LeaveStatus.PENDING);
        }
        if (currentUser.isManager()) {
            Long deptId = managerDepartmentId();
            if (deptId == null) {
                return List.of();
            }
            return leaveRequestRepository.findByStatusAndDepartment(LeaveStatus.PENDING, deptId);
        }
        return List.of();
    }

    /**
     * Approve a leave request.
     *
     * <p>On Oracle the state change + balance decrement are done by the PL/SQL
     * procedure {@code PRC_APPROVE_LEAVE} and its trigger, so the balance can
     * never drift out of sync with approvals. On the H2 "demo" profile (no PL/SQL)
     * {@link #approveInJava} applies the identical rule in the service transaction.
     */
    public void approve(Long leaveId) {
        LeaveRequest request = loadDecidable(leaveId);
        Long approverEmployeeId = currentUser.employeeId();
        if (approverEmployeeId != null && approverEmployeeId.equals(request.getEmployee().getId())) {
            throw new BusinessException("You cannot approve your own leave request.");
        }
        if (plsqlEnabled) {
            plsqlService.approveLeave(leaveId, approverEmployeeId);
            auditService.record(currentUser.username(), "LEAVE_APPROVED", "LEAVE_REQUEST",
                    String.valueOf(leaveId), "Approved via PL/SQL");
        } else {
            approveInJava(request, approverEmployeeId);
            auditService.record(currentUser.username(), "LEAVE_APPROVED", "LEAVE_REQUEST",
                    String.valueOf(leaveId), "Approved in Java (demo profile - no Oracle PL/SQL)");
        }
    }

    /**
     * Pure-Java equivalent of {@code PRC_APPROVE_LEAVE} + {@code TRG_UPDATE_LEAVE_BALANCE}
     * for the demo profile: verify the remaining balance (mirroring ORA-20001),
     * then mark the request approved and decrement the balance in the same
     * transaction. Entities are managed, so the changes flush on commit.
     */
    private void approveInJava(LeaveRequest request, Long approverEmployeeId) {
        int year = request.getStartDate().getYear();
        LeaveBalance balance = leaveBalanceRepository
                .findByEmployeeIdAndYear(request.getEmployee().getId(), year)
                .orElseThrow(() -> new BusinessException(
                        "No leave balance on record for " + year + "."));
        if (balance.getRemainingDays() < request.getDays()) {
            throw new BusinessException("Insufficient leave balance.");
        }
        balance.setUsedDays(balance.getUsedDays() + request.getDays());
        balance.setRemainingDays(balance.getRemainingDays() - request.getDays());

        request.setStatus(LeaveStatus.APPROVED);
        request.setApprovedBy(approverEmployeeId);
        request.setDecidedOn(LocalDateTime.now());
    }

    /** Reject a leave request (handled in Java; no balance change needed). */
    public void reject(Long leaveId) {
        LeaveRequest request = loadDecidable(leaveId);
        request.setStatus(LeaveStatus.REJECTED);
        request.setApprovedBy(currentUser.employeeId());
        request.setDecidedOn(LocalDateTime.now());
        auditService.record(currentUser.username(), "LEAVE_REJECTED", "LEAVE_REQUEST",
                String.valueOf(leaveId), "Rejected");
    }

    @Transactional(readOnly = true)
    public LeaveBalance currentUserBalance() {
        Long employeeId = currentUser.employeeId();
        if (employeeId == null) {
            return null;
        }
        return leaveBalanceRepository
                .findByEmployeeIdAndYear(employeeId, Year.now().getValue())
                .orElse(null);
    }

    // ---------------------------------------------------------------- helpers

    /** Loads a PENDING request and verifies the current user may decide it. */
    private LeaveRequest loadDecidable(Long leaveId) {
        LeaveRequest request = leaveRequestRepository.findById(leaveId)
                .orElseThrow(() -> ResourceNotFoundException.of("Leave request", leaveId));
        if (request.getStatus() != LeaveStatus.PENDING) {
            throw new BusinessException("This request has already been decided.");
        }
        assertCanDecide(request);
        return request;
    }

    private void assertCanDecide(LeaveRequest request) {
        if (currentUser.isAdmin()) {
            return;
        }
        if (currentUser.isManager()) {
            Long managerDept = managerDepartmentId();
            Employee subject = request.getEmployee();
            Long subjectDept = subject.getDepartment() != null ? subject.getDepartment().getId() : null;
            if (managerDept != null && managerDept.equals(subjectDept)) {
                return;
            }
        }
        throw new AccessDeniedException("You are not allowed to decide this leave request.");
    }

    private Long managerDepartmentId() {
        Long employeeId = currentUser.employeeId();
        if (employeeId == null) {
            return null;
        }
        return employeeRepository.findById(employeeId)
                .map(Employee::getDepartment)
                .map(d -> d.getId())
                .orElse(null);
    }
}
