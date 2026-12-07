package com.telious.worksphere.config;

import com.telious.worksphere.domain.AppUser;
import com.telious.worksphere.domain.Attendance;
import com.telious.worksphere.domain.AttendanceStatus;
import com.telious.worksphere.domain.Department;
import com.telious.worksphere.domain.Employee;
import com.telious.worksphere.domain.EmployeeStatus;
import com.telious.worksphere.domain.LeaveBalance;
import com.telious.worksphere.domain.LeaveRequest;
import com.telious.worksphere.domain.LeaveType;
import com.telious.worksphere.domain.Role;
import com.telious.worksphere.repository.AppUserRepository;
import com.telious.worksphere.repository.AttendanceRepository;
import com.telious.worksphere.repository.DepartmentRepository;
import com.telious.worksphere.repository.EmployeeRepository;
import com.telious.worksphere.repository.LeaveBalanceRepository;
import com.telious.worksphere.repository.LeaveRequestRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Year;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Seeds the in-memory H2 database for the <b>demo</b> profile only.
 *
 * <p>On the real Oracle profiles this data comes from Flyway: departments,
 * employees and sample rows from {@code V3__seed_data.sql}, and leave-balance
 * rows from the trigger {@code TRG_INIT_LEAVE_BALANCE}. H2 cannot run those
 * Oracle migrations, so this runner reproduces the <i>same hypothetical data</i>
 * in Java so the UI looks and behaves identically for a demo.
 *
 * <p>All names, emails and phone numbers are invented for a fictional company.
 * Login accounts (admin/manager/employee) use the same well-known demo passwords
 * as the Oracle seed; they are BCrypt-hashed here by the encoder.
 */
@Component
@Profile("demo")
public class DemoDataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataInitializer.class);

    /** Annual leave allowance given to every seeded employee (matches the DB default). */
    private static final int ANNUAL_LEAVE_DAYS = 24;

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final AttendanceRepository attendanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;

    public DemoDataInitializer(DepartmentRepository departmentRepository,
                               EmployeeRepository employeeRepository,
                               LeaveBalanceRepository leaveBalanceRepository,
                               AttendanceRepository attendanceRepository,
                               LeaveRequestRepository leaveRequestRepository,
                               AppUserRepository appUserRepository,
                               PasswordEncoder passwordEncoder) {
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
        this.leaveBalanceRepository = leaveBalanceRepository;
        this.attendanceRepository = attendanceRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (employeeRepository.count() > 0) {
            return; // already seeded
        }
        int year = Year.now().getValue();

        // ---------------------------------------------------------- Departments
        Map<String, Department> dept = new LinkedHashMap<>();
        for (String name : new String[]{"Engineering", "Development", "Marketing",
                "Design", "Product", "Analytics", "Human Resources"}) {
            dept.put(name, departmentRepository.save(new Department(name, "Infopark Kochi")));
        }

        // ------------------------------------------------------------- Employees
        // The first three are linked to login accounts further down.
        Employee adrian = emp("Adrian", "Halim", "adrian.halim@worksphere.local", "+91 90000 00001",
                "HR Administrator", LocalDate.of(2021, 1, 15), EmployeeStatus.ACTIVE, dept.get("Human Resources"), year);
        Employee bella = emp("Bella", "Nguyen", "bella.nguyen@worksphere.local", "+91 90000 00002",
                "Project Manager", LocalDate.of(2021, 3, 15), EmployeeStatus.ACTIVE, dept.get("Marketing"), year);
        Employee james = emp("James", "Smith", "james.smith@worksphere.local", "+91 90000 00003",
                "Frontend Developer", LocalDate.of(2023, 9, 15), EmployeeStatus.ACTIVE, dept.get("Development"), year);
        emp("Kylie", "Jenkins", "kylie.jenkins@worksphere.local", "+91 90000 00004",
                "Senior Engineer", LocalDate.of(2022, 2, 1), EmployeeStatus.ACTIVE, dept.get("Engineering"), year);
        emp("Carlos", "Rivera", "carlos.rivera@worksphere.local", "+91 90000 00005",
                "UI/UX Designer", LocalDate.of(2023, 9, 10), EmployeeStatus.INACTIVE, dept.get("Design"), year);
        emp("Maria", "Gomez", "maria.gomez@worksphere.local", "+91 90000 00006",
                "Product Manager", LocalDate.now().minusDays(20), EmployeeStatus.ACTIVE, dept.get("Product"), year);
        emp("Linda", "Johnson", "linda.johnson@worksphere.local", "+91 90000 00007",
                "Backend Developer", LocalDate.now().minusDays(15), EmployeeStatus.ACTIVE, dept.get("Development"), year);
        emp("Robert", "Brown", "robert.brown@worksphere.local", "+91 90000 00008",
                "Data Analyst", LocalDate.now().minusDays(18), EmployeeStatus.ACTIVE, dept.get("Analytics"), year);
        Employee emily = emp("Emily", "Davis", "emily.davis@worksphere.local", "+91 90000 00009",
                "Marketing Specialist", LocalDate.now().minusDays(40), EmployeeStatus.ACTIVE, dept.get("Marketing"), year);
        emp("Michael", "Wilson", "michael.wilson@worksphere.local", "+91 90000 00010",
                "Software Engineer", LocalDate.now().minusDays(60), EmployeeStatus.INACTIVE, dept.get("Development"), year);
        emp("Sarah", "Taylor", "sarah.taylor@worksphere.local", "+91 90000 00011",
                "Content Writer", LocalDate.now().minusDays(55), EmployeeStatus.ACTIVE, dept.get("Marketing"), year);
        emp("Aisha", "Rahman", "aisha.rahman@worksphere.local", "+91 90000 00012",
                "QA Engineer", LocalDate.of(2022, 7, 5), EmployeeStatus.ACTIVE, dept.get("Engineering"), year);

        // ----------------------------------------------- Attendance for today
        LocalDate today = LocalDate.now();
        attendanceRepository.save(new Attendance(james, today, AttendanceStatus.PRESENT, null, null));
        attendanceRepository.save(new Attendance(emily, today, AttendanceStatus.PRESENT, null, null));
        attendanceRepository.save(new Attendance(adrian, today, AttendanceStatus.PRESENT, null, null));
        attendanceRepository.save(new Attendance(bella, today, AttendanceStatus.ABSENT, null, null));

        // ------------------------------------------- Pending leave requests
        // Emily is in Marketing (same department as the 'manager' user Bella),
        // so the manager can approve hers; James is in Development, so only an
        // admin can decide his - this demonstrates the department ownership rule.
        leaveRequestRepository.save(new LeaveRequest(emily, LeaveType.CASUAL,
                today.plusDays(15), today.plusDays(16), 2, "Family function"));
        leaveRequestRepository.save(new LeaveRequest(james, LeaveType.SICK,
                today.plusDays(11), today.plusDays(11), 1, "Medical appointment"));

        // ------------------------------------------------------- Login accounts
        appUserRepository.save(new AppUser("admin",
                passwordEncoder.encode("Admin@12345"), Role.ADMIN, adrian));
        appUserRepository.save(new AppUser("manager",
                passwordEncoder.encode("Manager@12345"), Role.MANAGER, bella));
        appUserRepository.save(new AppUser("employee",
                passwordEncoder.encode("Employee@12345"), Role.EMPLOYEE, james));

        log.info("DEMO seed complete: {} departments, {} employees, 3 users (admin/manager/employee)",
                dept.size(), employeeRepository.count());
    }

    /** Create + persist an employee and its current-year leave balance. */
    private Employee emp(String first, String last, String email, String phone, String designation,
                         LocalDate joined, EmployeeStatus status, Department department, int year) {
        Employee e = employeeRepository.save(
                new Employee(first, last, email, phone, designation, joined, status, department));
        leaveBalanceRepository.save(new LeaveBalance(e, year, ANNUAL_LEAVE_DAYS));
        return e;
    }
}
