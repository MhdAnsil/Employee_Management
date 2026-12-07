package com.telious.worksphere.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * An employee's leave allowance for a given year.
 *
 * <p>{@code remainingDays} is maintained by the PL/SQL trigger
 * {@code TRG_UPDATE_LEAVE_BALANCE} whenever a leave request is approved, and a
 * fresh row is created for every new employee by {@code TRG_INIT_LEAVE_BALANCE}.
 */
@Entity
@Table(name = "LEAVE_BALANCE",
        uniqueConstraints = @UniqueConstraint(name = "UQ_LEAVE_BALANCE_EMP_YEAR",
                columnNames = {"EMP_ID", "BAL_YEAR"}))
public class LeaveBalance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "BALANCE_ID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "EMP_ID", nullable = false)
    private Employee employee;

    /** Column is BAL_YEAR because YEAR can be reserved/awkward in SQL. */
    @Column(name = "BAL_YEAR", nullable = false)
    private int year;

    @Column(name = "TOTAL_DAYS", nullable = false)
    private int totalDays;

    @Column(name = "USED_DAYS", nullable = false)
    private int usedDays;

    @Column(name = "REMAINING_DAYS", nullable = false)
    private int remainingDays;

    protected LeaveBalance() {
    }

    public LeaveBalance(Employee employee, int year, int totalDays) {
        this.employee = employee;
        this.year = year;
        this.totalDays = totalDays;
        this.usedDays = 0;
        this.remainingDays = totalDays;
    }

    public Long getId() {
        return id;
    }

    public Employee getEmployee() {
        return employee;
    }

    public int getYear() {
        return year;
    }

    public void setYear(int year) {
        this.year = year;
    }

    public int getTotalDays() {
        return totalDays;
    }

    public void setTotalDays(int totalDays) {
        this.totalDays = totalDays;
    }

    public int getUsedDays() {
        return usedDays;
    }

    public void setUsedDays(int usedDays) {
        this.usedDays = usedDays;
    }

    public int getRemainingDays() {
        return remainingDays;
    }

    public void setRemainingDays(int remainingDays) {
        this.remainingDays = remainingDays;
    }
}
