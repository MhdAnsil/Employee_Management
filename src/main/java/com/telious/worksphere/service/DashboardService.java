package com.telious.worksphere.service;

import com.telious.worksphere.domain.EmployeeStatus;
import com.telious.worksphere.domain.LeaveStatus;
import com.telious.worksphere.dto.DashboardStats;
import com.telious.worksphere.repository.EmployeeRepository;
import com.telious.worksphere.repository.LeaveRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/** Produces the aggregated numbers shown on the dashboard KPI cards. */
@Service
public class DashboardService {

    /** An employee who joined within this many days counts as a "new hire". */
    private static final int NEW_HIRE_WINDOW_DAYS = 90;

    private final EmployeeRepository employeeRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final AttendanceService attendanceService;

    public DashboardService(EmployeeRepository employeeRepository,
                            LeaveRequestRepository leaveRequestRepository,
                            AttendanceService attendanceService) {
        this.employeeRepository = employeeRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.attendanceService = attendanceService;
    }

    @Transactional(readOnly = true)
    public DashboardStats build() {
        long total = employeeRepository.count();
        long active = employeeRepository.countByStatus(EmployeeStatus.ACTIVE);
        long newHires = employeeRepository.countByDateOfJoiningAfter(
                LocalDate.now().minusDays(NEW_HIRE_WINDOW_DAYS));
        long presentToday = attendanceService.countPresentToday();
        long pendingLeaves = leaveRequestRepository.countByStatus(LeaveStatus.PENDING);

        List<DashboardStats.DepartmentCount> deptCounts = employeeRepository.countByDepartment().stream()
                .map(row -> new DashboardStats.DepartmentCount(
                        (String) row[0],
                        ((Number) row[1]).longValue()))
                .toList();

        return new DashboardStats(total, active, newHires, presentToday, pendingLeaves, deptCounts);
    }
}
