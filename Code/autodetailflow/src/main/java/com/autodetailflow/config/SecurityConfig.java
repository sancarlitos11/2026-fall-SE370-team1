package com.autodetailflow.config;

import com.autodetailflow.service.EmployeeAuthService;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            EmployeeAuthService employeeAuthService) throws Exception {

        http
                .userDetailsService(employeeAuthService)

                .authorizeHttpRequests(auth -> auth

                        // Public pages
                        .requestMatchers(
                                HttpMethod.GET,
                                "/",
                                "/availability.html",
                                "/login.html",
                                "/favicon.ico"
                        ).permitAll()

                        // Public customer endpoints
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/availability",
                                "/api/appointments/packages",
                                "/api/csrf"
                        ).permitAll()

                        // Customer booking and payment verification
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/appointments",
                                "/api/appointments/payment/verify"
                        ).permitAll()

                        // Employee dashboard
                        .requestMatchers(
                                "/employee.html"
                        ).hasRole("EMPLOYEE")

                        // Employee appointment management
                        .requestMatchers(
                                "/api/appointments",
                                "/api/appointments/**"
                        ).hasRole("EMPLOYEE")

                        // Employee availability management
                        .requestMatchers(
                                "/api/availability/**"
                        ).hasRole("EMPLOYEE")

                        // Protect any unlisted endpoints
                        .anyRequest().denyAll()
                )

                // Employee login
                .formLogin(form -> form
                        .loginPage("/login.html")
                        .loginProcessingUrl("/login")
                        .usernameParameter("email")
                        .passwordParameter("password")
                        .defaultSuccessUrl("/employee.html", true)
                        .failureUrl("/login.html?error")
                        .permitAll()
                )

                // Employee logout
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login.html?logout")
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll()
                )

                // Return HTTP 401 for unauthenticated API requests
                .exceptionHandling(exceptions -> exceptions
                        .defaultAuthenticationEntryPointFor(
                                new HttpStatusEntryPoint(
                                        HttpStatus.UNAUTHORIZED
                                ),
                                PathPatternRequestMatcher
                                        .withDefaults()
                                        .matcher("/api/**")
                        )
                );

        return http.build();
    }
}