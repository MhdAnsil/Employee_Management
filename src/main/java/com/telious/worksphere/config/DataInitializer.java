package com.telious.worksphere.config;

import com.telious.worksphere.domain.AppUser;
import com.telious.worksphere.domain.Employee;
import com.telious.worksphere.domain.Role;
import com.telious.worksphere.repository.AppUserRepository;
import com.telious.worksphere.repository.EmployeeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Seeds the three demo login accounts (ADMIN / MANAGER / EMPLOYEE) linked to
 * employees created by Flyway migration V3.
 *
 * <p>Why not seed users in SQL? BCrypt hashes must be produced by the encoder, so
 * generating them at startup guarantees they are valid and keeps real hashes out
 * of source control. This runner is idempotent (skips if users already exist) and
 * is disabled under the "test" profile.
 *
 * <p>SECURITY: these are well-known demo passwords for a hypothetical dataset.
 * In any real deployment they would be rotated / force-changed on first login.
 *
 * <p>Runs for the real (Oracle) profiles only. Under the "demo" profile the
 * schema is built by Hibernate and the data is seeded by {@link DemoDataInitializer}
 * (which also seeds the departments/employees this class relies on Flyway for),
 * so this runner is excluded there as well as under "test".
 */
@Component
@Profile("!test & !demo")
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final AppUserRepository appUserRepository;
    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(AppUserRepository appUserRepository,
                           EmployeeRepository employeeRepository,
                           PasswordEncoder passwordEncoder) {
        this.appUserRepository = appUserRepository;
        this.employeeRepository = employeeRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (appUserRepository.count() > 0) {
            return; // already seeded
        }
        // Emails here must match those inserted by V3__seed_data.sql.
        createUser("admin", "Admin@12345", Role.ADMIN, "adrian.halim@worksphere.local");
        createUser("manager", "Manager@12345", Role.MANAGER, "bella.nguyen@worksphere.local");
        createUser("employee", "Employee@12345", Role.EMPLOYEE, "james.smith@worksphere.local");
        log.info("Seeded demo users: admin / manager / employee");
    }

    private void createUser(String username, String rawPassword, Role role, String employeeEmail) {
        if (appUserRepository.existsByUsername(username)) {
            return;
        }
        Optional<Employee> employee = employeeRepository.findByEmail(employeeEmail);
        if (employee.isEmpty()) {
            log.warn("Seed employee {} not found - skipping user {}", employeeEmail, username);
            return;
        }
        AppUser user = new AppUser(username, passwordEncoder.encode(rawPassword), role, employee.get());
        appUserRepository.save(user);
    }
}
