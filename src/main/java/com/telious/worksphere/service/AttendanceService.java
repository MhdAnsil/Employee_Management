package com.telious.worksphere.service;

import com.telious.worksphere.domain.Attendance;
import com.telious.worksphere.domain.AttendanceStatus;
import com.telious.worksphere.domain.Employee;
import com.telious.worksphere.exception.ResourceNotFoundException;
import com.telious.worksphere.repository.AttendanceRepository;
import com.telious.worksphere.repository.EmployeeRepository;
import com.telious.worksphere.security.CurrentUser;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
@Transactional
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final EmployeeRepository employeeRepository;
    private final CurrentUser currentUser;

    public AttendanceService(AttendanceRepository attendanceRepository,
                             EmployeeRepository employeeRepository,
                             CurrentUser currentUser) {
        this.attendanceRepository = attendanceRepository;
        this.employeeRepository = employeeRepository;
        this.currentUser = currentUser;
    }

    /**
     * Mark (or update) attendance for an employee on a date.
     *
     * <p>OWNERSHIP (IDOR defence): a non-admin may only mark their OWN attendance.
     * The check uses the authenticated principal's employee id, never a value from
     * the request body, so changing the id in a request cannot bypass it.
     */
    public Attendance mark(Long employeeId, LocalDate date, AttendanceStatus status,
                           LocalTime checkIn, LocalTime checkOut) {
        assertCanActFor(employeeId);
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> ResourceNotFoundException.of("Employee", employeeId));

        Attendance attendance = attendanceRepository
                .findByEmployeeIdAndDate(employeeId, date)
                .orElseGet(() -> new Attendance(employee, date, status, checkIn, checkOut));

        // If it already existed, update it rather than violating the unique key.
        attendance.setStatus(status);
        attendance.setCheckIn(checkIn);
        attendance.setCheckOut(checkOut);
        return attendanceRepository.save(attendance);
    }

    @Transactional(readOnly = true)
    public List<Attendance> historyFor(Long employeeId) {
        assertCanActFor(employeeId);
        return attendanceRepository.findByEmployeeIdOrderByDateDesc(employeeId);
    }

    @Transactional(readOnly = true)
    public long countPresentToday() {
        return attendanceRepository.countByDateAndStatus(LocalDate.now(), AttendanceStatus.PRESENT);
    }

    /** Admins may act for anyone; everyone else only for themselves. */
    private void assertCanActFor(Long employeeId) {
        if (currentUser.isAdmin()) {
            return;
        }
        Long ownId = currentUser.employeeId();
        if (ownId == null || !ownId.equals(employeeId)) {
            throw new AccessDeniedException("You can only access your own attendance.");
        }
    }
}
