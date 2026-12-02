package com.autodetailflow;

import com.autodetailflow.model.Employee;
import com.autodetailflow.repository.EmployeeRepository;
import com.autodetailflow.service.EmployeeAuthService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:employee_security_test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class EmployeeSecurityTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @Autowired
    private EmployeeAuthService employeeAuthService;

    @Autowired
    private EmployeeRepository employeeRepository;

    private final String testEmail =
            "securitytest@example.com";

    private final String testPassword =
            "SecurityTest123!";

    @BeforeEach
    void setUp() {

        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        employeeRepository.deleteAll();

        employeeAuthService.createEmployee(
                "Security Test Employee",
                testEmail,
                testPassword
        );
    }

    // Public customer pages and endpoints.

    @Test
    void customerBookingPageIsPublic() throws Exception {

        mockMvc.perform(get("/availability.html"))
                .andExpect(status().isOk());
    }

    @Test
    void loginPageIsPublic() throws Exception {

        mockMvc.perform(get("/login.html"))
                .andExpect(status().isOk());
    }

    @Test
    void detailingPackagesArePublic() throws Exception {

        mockMvc.perform(get("/api/appointments/packages"))
                .andExpect(status().isOk());
    }

    @Test
    void availableTimesArePublic() throws Exception {

        mockMvc.perform(get("/api/availability")
                        .param("date", "2030-01-15")
                        .param("duration", "120"))
                .andExpect(status().isOk());
    }

    @Test
    void csrfTokenIsPublic() throws Exception {

        mockMvc.perform(get("/api/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.headerName").isNotEmpty())
                .andExpect(jsonPath("$.parameterName").isNotEmpty());
    }

    // Unauthorized employee access.

   @Test
void employeeDashboardRequiresLogin() throws Exception {

    mockMvc.perform(get("/employee.html")
                    .accept(MediaType.TEXT_HTML))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/login.html"));
}

    @Test
    void appointmentInformationRequiresLogin() throws Exception {

        mockMvc.perform(get("/api/appointments"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void blockedAvailabilityRequiresLogin() throws Exception {

        mockMvc.perform(get("/api/availability/blocked")
                        .param("date", "2030-01-15")
                        .param("duration", "120"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void anonymousUserCannotConfirmAppointment() throws Exception {

        mockMvc.perform(patch("/api/appointments/1/confirm")
                        .with(csrf()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void anonymousUserCannotDeclineAppointment() throws Exception {

        mockMvc.perform(patch("/api/appointments/1/decline")
                        .with(csrf()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void anonymousUserCannotCancelAppointment() throws Exception {

        mockMvc.perform(patch("/api/appointments/1/cancel")
                        .with(csrf()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void anonymousUserCannotCompleteAppointment() throws Exception {

        mockMvc.perform(patch("/api/appointments/1/complete")
                        .with(csrf()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void anonymousUserCannotEditAppointment() throws Exception {

        mockMvc.perform(put("/api/appointments/1")
                        .with(csrf())
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void anonymousUserCannotBlockAvailability() throws Exception {

        mockMvc.perform(post("/api/availability/blocked")
                        .with(csrf())
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void anonymousUserCannotUnblockAvailability() throws Exception {

        mockMvc.perform(delete("/api/availability/blocked")
                        .with(csrf())
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    // Employee role and authorization.

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void employeeCanAccessDashboard() throws Exception {

        mockMvc.perform(get("/employee.html"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void employeeCanViewAppointments() throws Exception {

        mockMvc.perform(get("/api/appointments"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void employeeCanViewBlockedAvailability() throws Exception {

        mockMvc.perform(get("/api/availability/blocked")
                        .param("date", "2030-01-15")
                        .param("duration", "120"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void customerCannotAccessEmployeeDashboard() throws Exception {

        mockMvc.perform(get("/employee.html"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void customerCannotViewAppointmentInformation() throws Exception {

        mockMvc.perform(get("/api/appointments"))
                .andExpect(status().isForbidden());
    }

    // Actual employee login authentication.

    @Test
    void validEmployeeLoginSucceeds() throws Exception {

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", testEmail)
                        .param("password", testPassword))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/employee.html"))
                .andExpect(authenticated()
                        .withUsername(testEmail));
    }

    @Test
    void incorrectPasswordIsRejected() throws Exception {

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", testEmail)
                        .param("password", "WrongPassword123!"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login.html?error"))
                .andExpect(unauthenticated());
    }

    @Test
    void unknownEmployeeLoginIsRejected() throws Exception {

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", "unknown@example.com")
                        .param("password", testPassword))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login.html?error"))
                .andExpect(unauthenticated());
    }

    @Test
    void disabledEmployeeCannotLogin() throws Exception {

        Employee employee = employeeRepository
                .findByEmailIgnoreCase(testEmail)
                .orElseThrow();

        employee.setActive(false);

        employeeRepository.save(employee);

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", testEmail)
                        .param("password", testPassword))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login.html?error"))
                .andExpect(unauthenticated());
    }

    // CSRF protection.

    @Test
    void loginWithoutCsrfIsRejected() throws Exception {

        mockMvc.perform(post("/login")
                        .param("email", testEmail)
                        .param("password", testPassword))
                .andExpect(status().isForbidden());
    }

    @Test
    void customerBookingWithoutCsrfIsRejected() throws Exception {

        mockMvc.perform(post("/api/appointments")
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void customerBookingWithCsrfReachesValidation() throws Exception {

        mockMvc.perform(post("/api/appointments")
                        .with(csrf())
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void invalidCsrfTokenIsRejected() throws Exception {

        mockMvc.perform(post("/api/appointments")
                        .with(csrf().useInvalidToken())
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void appointmentUpdateWithoutCsrfIsRejected() throws Exception {

        mockMvc.perform(patch("/api/appointments/1/confirm"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void appointmentEditWithoutCsrfIsRejected() throws Exception {

        mockMvc.perform(put("/api/appointments/1")
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void blockingWithoutCsrfIsRejected() throws Exception {

        mockMvc.perform(post("/api/availability/blocked")
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void unblockingWithoutCsrfIsRejected() throws Exception {

        mockMvc.perform(delete("/api/availability/blocked")
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void employeeWithCsrfCanReachAppointmentController()
            throws Exception {

        mockMvc.perform(patch("/api/appointments/999999/confirm")
                        .with(csrf()))
                .andExpect(status().isNotFound());
    }

    // Logout and session invalidation.

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void logoutWithoutCsrfIsRejected() throws Exception {

        mockMvc.perform(post("/logout"))
                .andExpect(status().isForbidden());
    }

    @Test
    void logoutInvalidatesEmployeeSession() throws Exception {

        MvcResult loginResult = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", testEmail)
                        .param("password", testPassword))
                .andExpect(authenticated())
                .andReturn();

        MockHttpSession session = (MockHttpSession)
                loginResult.getRequest().getSession(false);

        assertNotNull(session);

        mockMvc.perform(get("/api/appointments")
                        .session(session))
                .andExpect(status().isOk());

        mockMvc.perform(post("/logout")
                        .session(session)
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login.html?logout"))
                .andExpect(unauthenticated());

        assertTrue(session.isInvalid());

        mockMvc.perform(get("/api/appointments"))
                .andExpect(status().isUnauthorized());
    }
}