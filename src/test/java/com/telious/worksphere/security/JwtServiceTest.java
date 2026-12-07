package com.telious.worksphere.security;

import com.telious.worksphere.domain.AppUser;
import com.telious.worksphere.domain.Employee;
import com.telious.worksphere.domain.EmployeeStatus;
import com.telious.worksphere.domain.Role;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

/** Unit tests for the JWT service - no Spring context, no database. */
class JwtServiceTest {

    private static final String SECRET =
            Base64.getEncoder().encodeToString("0123456789-0123456789-0123456789".getBytes()); // 32 bytes

    private final JwtService jwtService = new JwtService(SECRET, 30, "worksphere");

    private SecurityUser sampleUser() {
        Employee employee = new Employee("Test", "User", "test.user@worksphere.local",
                null, "Engineer", LocalDate.now(), EmployeeStatus.ACTIVE, null);
        AppUser user = new AppUser("tester", "hash", Role.ADMIN, employee);
        return new SecurityUser(user);
    }

    @Test
    void generatesAndParsesToken() {
        String token = jwtService.generateToken(sampleUser());
        Claims claims = jwtService.parse(token);

        assertThat(claims).isNotNull();
        assertThat(claims.getSubject()).isEqualTo("tester");
        assertThat(claims.get("role", String.class)).isEqualTo("ROLE_ADMIN");
        assertThat(claims.getIssuer()).isEqualTo("worksphere");
    }

    @Test
    void rejectsTamperedToken() {
        String token = jwtService.generateToken(sampleUser());
        String tampered = token.substring(0, token.length() - 2) + "xx";
        assertThat(jwtService.parse(tampered)).isNull();
    }

    @Test
    void rejectsGarbage() {
        assertThat(jwtService.parse("not-a-jwt")).isNull();
    }
}
