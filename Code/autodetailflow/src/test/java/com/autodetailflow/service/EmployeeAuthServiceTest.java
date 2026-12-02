package com.autodetailflow.service;

import com.autodetailflow.model.Employee;
import com.autodetailflow.repository.EmployeeRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EmployeeAuthServiceTest {

    private EmployeeRepository employeeRepository;
    private EmployeeAuthService employeeAuthService;
    private BCryptPasswordEncoder passwordEncoder;

    private final String testPassword = "TestPassword123!";

    @BeforeEach
    void setUp() {

        employeeRepository = mock(EmployeeRepository.class);

        employeeAuthService =
                new EmployeeAuthService(employeeRepository);

        passwordEncoder = new BCryptPasswordEncoder();

        when(employeeRepository.save(any(Employee.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    // Verify that a valid employee account can be created.

    @Test
    void createEmployeeSuccessfully() {

        Employee employee = employeeAuthService.createEmployee(
                "Test Employee",
                "employee@example.com",
                testPassword
        );

        assertEquals("Test Employee", employee.getName());
        assertEquals("employee@example.com", employee.getEmail());
        assertEquals("EMPLOYEE", employee.getRole());
        assertTrue(employee.isActive());

        verify(employeeRepository).save(any(Employee.class));
    }

    // Verify that passwords are hashed before being saved.

    @Test
    void passwordIsStoredAsHash() {

        Employee employee = employeeAuthService.createEmployee(
                "Test Employee",
                "employee@example.com",
                testPassword
        );

        assertNotEquals(
                testPassword,
                employee.getPasswordHash()
        );

        assertEquals(60, employee.getPasswordHash().length());

        assertTrue(passwordEncoder.matches(
                testPassword,
                employee.getPasswordHash()
        ));
    }

    // Verify that an incorrect password does not match.

    @Test
    void incorrectPasswordDoesNotMatch() {

        Employee employee = employeeAuthService.createEmployee(
                "Test Employee",
                "employee@example.com",
                testPassword
        );

        assertFalse(passwordEncoder.matches(
                "IncorrectPassword123!",
                employee.getPasswordHash()
        ));
    }

    // Verify that the employee name is trimmed.

    @Test
    void employeeNameIsTrimmed() {

        Employee employee = employeeAuthService.createEmployee(
                "  Test Employee  ",
                "employee@example.com",
                testPassword
        );

        assertEquals("Test Employee", employee.getName());
    }

    // Verify that emails are normalized.

    @Test
    void employeeEmailIsNormalized() {

        Employee employee = employeeAuthService.createEmployee(
                "Test Employee",
                "  EMPLOYEE@EXAMPLE.COM  ",
                testPassword
        );

        assertEquals(
                "employee@example.com",
                employee.getEmail()
        );

        verify(employeeRepository)
                .existsByEmailIgnoreCase("employee@example.com");
    }

    // Verify that duplicate email addresses are rejected.

    @Test
    void duplicateEmailIsRejected() {

        when(employeeRepository.existsByEmailIgnoreCase(
                "employee@example.com"
        )).thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> employeeAuthService.createEmployee(
                        "Another Employee",
                        "EMPLOYEE@EXAMPLE.COM",
                        testPassword
                )
        );

        verify(employeeRepository, never())
                .save(any(Employee.class));
    }

    // Verify that a missing name is rejected.

    @Test
    void nullNameIsRejected() {

        assertThrows(
                IllegalArgumentException.class,
                () -> employeeAuthService.createEmployee(
                        null,
                        "employee@example.com",
                        testPassword
                )
        );
    }

    // Verify that a blank name is rejected.

    @Test
    void blankNameIsRejected() {

        assertThrows(
                IllegalArgumentException.class,
                () -> employeeAuthService.createEmployee(
                        "   ",
                        "employee@example.com",
                        testPassword
                )
        );
    }

    // Verify that a missing email is rejected.

    @Test
    void nullEmailIsRejected() {

        assertThrows(
                IllegalArgumentException.class,
                () -> employeeAuthService.createEmployee(
                        "Test Employee",
                        null,
                        testPassword
                )
        );
    }

    // Verify that a blank email is rejected.

    @Test
    void blankEmailIsRejected() {

        assertThrows(
                IllegalArgumentException.class,
                () -> employeeAuthService.createEmployee(
                        "Test Employee",
                        "   ",
                        testPassword
                )
        );
    }

    // Verify that a missing password is rejected.

    @Test
    void nullPasswordIsRejected() {

        assertThrows(
                IllegalArgumentException.class,
                () -> employeeAuthService.createEmployee(
                        "Test Employee",
                        "employee@example.com",
                        null
                )
        );
    }

    // Verify the minimum password length.

    @Test
    void shortPasswordIsRejected() {

        assertThrows(
                IllegalArgumentException.class,
                () -> employeeAuthService.createEmployee(
                        "Test Employee",
                        "employee@example.com",
                        "12345678901"
                )
        );
    }

    // Verify that a 12-character password is accepted.

    @Test
    void minimumLengthPasswordIsAccepted() {

        Employee employee = employeeAuthService.createEmployee(
                "Test Employee",
                "employee@example.com",
                "123456789012"
        );

        assertTrue(passwordEncoder.matches(
                "123456789012",
                employee.getPasswordHash()
        ));
    }

    // Verify the BCrypt maximum password length.

    @Test
    void passwordOver72BytesIsRejected() {

        assertThrows(
                IllegalArgumentException.class,
                () -> employeeAuthService.createEmployee(
                        "Test Employee",
                        "employee@example.com",
                        "a".repeat(73)
                )
        );
    }

    // Verify that a 72-byte password is accepted.

    @Test
    void passwordOf72BytesIsAccepted() {

        String password = "a".repeat(72);

        Employee employee = employeeAuthService.createEmployee(
                "Test Employee",
                "employee@example.com",
                password
        );

        assertTrue(passwordEncoder.matches(
                password,
                employee.getPasswordHash()
        ));
    }

    // Verify that multibyte characters count toward the limit.

    @Test
    void multibytePasswordOver72BytesIsRejected() {

        String password = "é".repeat(37);

        assertThrows(
                IllegalArgumentException.class,
                () -> employeeAuthService.createEmployee(
                        "Test Employee",
                        "employee@example.com",
                        password
                )
        );
    }

    // Verify that an existing employee can be loaded.

    @Test
    void loadExistingEmployee() {

        Employee employee = new Employee(
                "Test Employee",
                "employee@example.com",
                passwordEncoder.encode(testPassword)
        );

        when(employeeRepository.findByEmailIgnoreCase(
                "employee@example.com"
        )).thenReturn(Optional.of(employee));

        UserDetails userDetails =
                employeeAuthService.loadUserByUsername(
                        "employee@example.com"
                );

        assertEquals(
                "employee@example.com",
                userDetails.getUsername()
        );

        assertEquals(
                employee.getPasswordHash(),
                userDetails.getPassword()
        );

        assertTrue(userDetails.isEnabled());
    }

    // Verify that employees receive the correct authority.

    @Test
    void employeeHasCorrectRole() {

        Employee employee = new Employee(
                "Test Employee",
                "employee@example.com",
                passwordEncoder.encode(testPassword)
        );

        when(employeeRepository.findByEmailIgnoreCase(
                "employee@example.com"
        )).thenReturn(Optional.of(employee));

        UserDetails userDetails =
                employeeAuthService.loadUserByUsername(
                        "employee@example.com"
                );

        assertTrue(userDetails.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority()
                                .equals("ROLE_EMPLOYEE")));
    }

    // Verify that an unknown employee cannot be loaded.

    @Test
    void unknownEmployeeIsRejected() {

        when(employeeRepository.findByEmailIgnoreCase(
                "unknown@example.com"
        )).thenReturn(Optional.empty());

        assertThrows(
                UsernameNotFoundException.class,
                () -> employeeAuthService.loadUserByUsername(
                        "unknown@example.com"
                )
        );
    }

    // Verify that spaces are removed from login emails.

    @Test
    void loginEmailIsTrimmed() {

        Employee employee = new Employee(
                "Test Employee",
                "employee@example.com",
                passwordEncoder.encode(testPassword)
        );

        when(employeeRepository.findByEmailIgnoreCase(
                "employee@example.com"
        )).thenReturn(Optional.of(employee));

        UserDetails userDetails =
                employeeAuthService.loadUserByUsername(
                        "  employee@example.com  "
                );

        assertEquals(
                "employee@example.com",
                userDetails.getUsername()
        );

        verify(employeeRepository)
                .findByEmailIgnoreCase("employee@example.com");
    }

    // Verify that disabled employees are not enabled for login.

    @Test
    void disabledEmployeeIsNotEnabled() {

        Employee employee = new Employee(
                "Test Employee",
                "employee@example.com",
                passwordEncoder.encode(testPassword)
        );

        employee.setActive(false);

        when(employeeRepository.findByEmailIgnoreCase(
                "employee@example.com"
        )).thenReturn(Optional.of(employee));

        UserDetails userDetails =
                employeeAuthService.loadUserByUsername(
                        "employee@example.com"
                );

        assertFalse(userDetails.isEnabled());
    }
}