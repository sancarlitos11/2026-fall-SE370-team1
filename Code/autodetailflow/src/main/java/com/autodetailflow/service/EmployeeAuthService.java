package com.autodetailflow.service;

import com.autodetailflow.model.Employee;
import com.autodetailflow.repository.EmployeeRepository;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.nio.charset.StandardCharsets;

@Service
public class EmployeeAuthService implements UserDetailsService {

    private final EmployeeRepository employeeRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    public EmployeeAuthService(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
        this.passwordEncoder = new BCryptPasswordEncoder();
    }

    @Override
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        Employee employee = employeeRepository
                .findByEmailIgnoreCase(email.trim())
                .orElseThrow(() ->
                        new UsernameNotFoundException("Employee not found"));

        return User.withUsername(employee.getEmail())
                .password(employee.getPasswordHash())
                .roles(employee.getRole())
                .disabled(!employee.isActive())
                .build();
    }

    @Transactional
    public Employee createEmployee(String name, String email, String password) {

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Employee name is required");
        }

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Employee email is required");
        }

        if (password == null || password.length() < 12) {
            throw new IllegalArgumentException(
                    "Password must contain at least 12 characters");
        }

        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException(
                    "Password exceeds the BCrypt length limit");
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        if (employeeRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new IllegalArgumentException(
                    "An employee with this email already exists");
        }

        String passwordHash = passwordEncoder.encode(password);

        Employee employee = new Employee(
                name.trim(),
                normalizedEmail,
                passwordHash
        );

        return employeeRepository.save(employee);
    }
}