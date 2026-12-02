package com.autodetailflow.config;

import com.autodetailflow.repository.EmployeeRepository;
import com.autodetailflow.service.EmployeeAuthService;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class EmployeeAccountInitializer implements CommandLineRunner {

    private final EmployeeRepository employeeRepository;
    private final EmployeeAuthService employeeAuthService;

    public EmployeeAccountInitializer(
            EmployeeRepository employeeRepository,
            EmployeeAuthService employeeAuthService) {

        this.employeeRepository = employeeRepository;
        this.employeeAuthService = employeeAuthService;
    }

    @Override
    public void run(String... args) {

        String name = System.getenv("EMPLOYEE_NAME");
        String email = System.getenv("EMPLOYEE_EMAIL");
        String password = System.getenv("EMPLOYEE_PASSWORD");

        // Skip initialization when credentials are not provided.
        if (name == null || name.isBlank()
                || email == null || email.isBlank()
                || password == null || password.isBlank()) {

            return;
        }

        // Do not create duplicate employee accounts.
        if (employeeRepository.existsByEmailIgnoreCase(email.trim())) {

            return;
        }

        // Create the employee with a securely hashed password.
        employeeAuthService.createEmployee(name, email, password);

        System.out.println("Employee account created successfully.");
    }
}