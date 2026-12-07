package com.telious.worksphere.dto;

import java.util.List;

/**
 * Aggregated numbers for the dashboard KPI cards and the department breakdown.
 *
 * @param totalEmployees   all employees
 * @param activeEmployees  employees with status ACTIVE
 * @param newHires         employees who joined within the recent window
 * @param presentToday     attendance rows marked PRESENT for today
 * @param pendingLeaves    leave requests still awaiting a decision
 * @param departmentCounts [departmentName, headcount] pairs
 */
public record DashboardStats(
        long totalEmployees,
        long activeEmployees,
        long newHires,
        long presentToday,
        long pendingLeaves,
        List<DepartmentCount> departmentCounts
) {
    public record DepartmentCount(String department, long count) {
    }
}
